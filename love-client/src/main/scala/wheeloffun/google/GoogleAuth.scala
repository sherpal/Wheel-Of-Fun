package wheeloffun.google

import scala.concurrent.{ExecutionContext, Future, Promise}
import scala.scalajs.js

import io.circe.{Codec, Decoder}
import io.circe.parser.parse

import urldsl.language.dummyErrorImpl.*

import services.i18n.I18n
import wheeloffun.http.{HttpClient, HttpError, Url}
import wheeloffun.love.{LoveData, LoveMath, LoveSystem, Timer}
import wheeloffun.lua.LoopbackModule
import wheeloffun.storage.SaveFiles

/** Signing in with Google, to use the Google Sheets API as the user: OAuth 2.0 for desktop apps
  * (https://developers.google.com/identity/protocols/oauth2/native-app).
  *
  * [[signIn]] opens Google's consent page in the browser, which then comes back to a one-shot HTTP
  * server on 127.0.0.1 ("loopback" redirection, see loopback.lua) with a code, exchanged for an
  * access token (valid an hour) and a refresh token (with PKCE, so that only we can exchange it).
  * The refresh token is kept in the save directory ([[GoogleAuth.tokenFile]]): the next sessions
  * get their access tokens with it, without the browser.
  *
  * While the Google Cloud project's consent screen is in "Testing", Google forgets the refresh
  * tokens after 7 days: [[accessToken]] then fails with [[GoogleAuth.NotSignedIn]], and the user
  * signs in again.
  */
final class GoogleAuth(client: GoogleClient)(using ExecutionContext) {
  import GoogleAuth.*

  private val oauth = HttpClient("https://oauth2.googleapis.com")

  private var refreshToken: Option[String] =
    SaveFiles.readJson[StoredToken](tokenFile).flatMap(_.toOption).map(_.refreshToken)

  private var access: Option[AccessToken] = None

  /** The refresh of the access token in progress, which the requests meanwhile wait for. */
  private var refreshing: Option[Future[String]] = None

  /** Stops the sign-in that waits for the browser, if any (see [[signIn]]). */
  private var cancelPendingSignIn: () => Unit = () => ()

  /** Whether we have a refresh token (Google may still refuse it, see [[accessToken]]). */
  def isSignedIn: Boolean = refreshToken.isDefined

  /** A valid access token (for the `authorization: Bearer` header), refreshed when needed. Fails
    * with [[NotSignedIn]] without a refresh token, or when Google refuses it.
    */
  def accessToken(): Future[String] =
    access.filter(_.validUntil > Timer.getTime()) match {
      case Some(valid) => Future.successful(valid.token)
      case None =>
        refreshing.getOrElse {
          val refresh = refreshed()
          refreshing = Some(refresh)
          refresh.onComplete(_ => refreshing = None)
          refresh
        }
    }

  /** Google refused the access token (revoked, or expired earlier than said): the next
    * [[accessToken]] gets another one.
    */
  def accessTokenRefused(): Unit = access = None

  /** Stops waiting for the browser, if a sign-in does (it fails with
    * [[GoogleAuth.SignInCancelled]]).
    */
  def cancelSignIn(): Unit = cancelPendingSignIn()

  /** Forgets the tokens (here: Google still knows that the user consented). */
  def signOut(): Unit = {
    refreshToken = None
    access = None
    SaveFiles.remove(tokenFile)
  }

  private def refreshed(): Future[String] = refreshToken match {
    case None => Future.failed(NotSignedIn())
    case Some(token) =>
      oauth
        .postForm[RefreshForm, TokenResponse](
          tokenUrl,
          refreshForm,
          ("refresh_token", token, client.clientId, client.clientSecret)
        )
        .map(received)
        .recoverWith {
          // expired (7 days in "Testing"), or revoked by the user
          case error: HttpError if error.body.contains("invalid_grant") =>
            signOut()
            Future.failed(NotSignedIn())
          case error: HttpError => Future.failed(SignInFailed(oauthError(error)))
        }
  }

  /** Keeps the tokens of a response of the token endpoint; returns the access token. */
  private def received(response: TokenResponse): String = {
    // a minute early, not to send a token that expires on its way
    access = Some(AccessToken(response.accessToken, Timer.getTime() + response.expiresIn - 60))
    for token <- response.refreshToken do {
      refreshToken = Some(token)
      SaveFiles
        .writeJson(tokenFile, StoredToken(token))
        .left
        .foreach(error => println(s"[google] $error"))
    }
    response.accessToken
  }

  /** Opens Google's consent page in the browser, and waits (for 5 minutes at most) for the user to
    * consent there. A sign-in that is still waiting (e.g. Google refused the account, and never sent
    * the browser back) is cancelled: it fails with [[GoogleAuth.SignInCancelled]].
    */
  def signIn(): Future[Unit] = {
    cancelSignIn()
    val (listener, error) = LoopbackModule.listen()
    if listener == null then Future.failed(SignInFailed(s"loopback: $error"))
    else {
      val redirectUri = s"http://127.0.0.1:${listener.port}"
      val verifier    = randomString(64)
      val state       = randomString(32)
      val url = consentPage + Url(
        consentQuery,
        (
          client.clientId,
          redirectUri,
          "code",
          scope,
          codeChallenge(verifier),
          "S256",
          state,
          // a refresh token, every time (otherwise, only the first time the user consents)
          "offline",
          "consent"
        )
      )
      println(s"[google] Signing in, in the browser: $url")
      LoveSystem.openURL(url)

      val parameters = Promise[Redirection]()
      val deadline   = Timer.getTime() + 5 * 60
      val page       = signedInPage
      var poller: js.timers.SetIntervalHandle = null
      def stop(): Unit = {
        js.timers.clearInterval(poller)
        listener.close()
        cancelPendingSignIn = () => ()
      }
      poller = js.timers.setInterval(100) {
        // (the browser may ask for other things, e.g. /favicon.ico)
        val redirection = listener
          .poll(page)
          .toOption
          .flatMap(target => redirectionQuery.matchQueryString(target.dropWhile(_ != '?').drop(1)).toOption)
          .filter((code, _, error) => code.isDefined || error.isDefined)
        if redirection.isDefined || Timer.getTime() > deadline then {
          stop()
          redirection match {
            case Some(p) => parameters.success(p)
            case None    => parameters.failure(SignInFailed("no answer from the browser"))
          }
        }
      }
      cancelPendingSignIn = () => {
        stop()
        parameters.failure(SignInCancelled())
      }

      parameters.future.flatMap { (code, returnedState, error) =>
        if returnedState.contains(state) then
          code match {
            case Some(code) =>
              oauth
                .postForm[CodeForm, TokenResponse](
                  tokenUrl,
                  codeForm,
                  (
                    "authorization_code",
                    code,
                    verifier,
                    redirectUri,
                    client.clientId,
                    client.clientSecret
                  )
                )
                .map(received)
                .map(_ => ())
                .recoverWith { case error: HttpError =>
                  Future.failed(SignInFailed(oauthError(error)))
                }
            // e.g. access_denied, when the user refused
            case None => Future.failed(SignInFailed(error.getOrElse("")))
          }
        else Future.failed(SignInFailed("unexpected state"))
      }
    }
  }
}

object GoogleAuth {

  /** In the save directory's "dev" or "prod" directory (see [[SaveFiles]]). */
  val tokenFile = "google-token.json"

  /** Reading and writing the spreadsheets of the user. */
  val scope = "https://www.googleapis.com/auth/spreadsheets"

  /** No refresh token, or Google refused it: the user must [[GoogleAuth.signIn]]. */
  final class NotSignedIn extends Exception(I18n.current.notSignedInWithGoogle)

  final class SignInFailed(reason: String) extends Exception(I18n.current.googleSignInFailed(reason))

  /** Another sign-in started, or [[GoogleAuth.cancelSignIn]] was called, while this one waited for
    * the browser.
    */
  final class SignInCancelled extends Exception("Sign-in cancelled")

  /** An access token, and until when (`Timer.getTime()`) to use it. */
  private final case class AccessToken(token: String, validUntil: Double)

  private final case class StoredToken(refreshToken: String) derives Codec

  private final case class TokenResponse(
      accessToken: String,
      expiresIn: Double,
      refreshToken: Option[String]
  )

  private given Decoder[TokenResponse] =
    Decoder.forProduct3("access_token", "expires_in", "refresh_token")(TokenResponse.apply)

  /** The error that the token endpoint answered (e.g. "invalid_client (The OAuth client was not
    * found.)"), or the whole error.
    */
  private def oauthError(error: HttpError): String =
    parse(error.body).toOption
      .flatMap(_.asObject)
      .flatMap { json =>
        val description = json("error_description").flatMap(_.asString).fold("")(d => s" ($d)")
        json("error").flatMap(_.asString).map(_ + description)
      }
      .getOrElse(error.getMessage)

  /** What the browser shows once it came back to us. */
  private def signedInPage: String =
    s"""<!doctype html><meta charset="utf-8"><title>${I18n.current.appTitle}</title>
       |<p style="font: 18px sans-serif; margin: 40px">${I18n.current.googleSignInPage}</p>
       |""".stripMargin

  private val unreserved = ('A' to 'Z') ++ ('a' to 'z') ++ ('0' to '9') ++ "-._~"

  /** Random characters of the PKCE verifier and of the state, from LÖVE's generator (seeded with
    * the time at launch).
    */
  private def randomString(length: Int): String =
    Seq.fill(length)(unreserved(LoveMath.random(0, unreserved.length - 1))).mkString

  /** BASE64URL(SHA256(verifier)), without padding. */
  private def codeChallenge(verifier: String): String =
    LoveData
      .encode("string", "base64", LoveData.hash("string", "sha256", verifier))
      .replace('+', '-')
      .replace('/', '_')
      .replace("=", "")

  // --- Google's OAuth endpoints (with url-dsl) ---

  private val consentPage = "https://accounts.google.com/o/oauth2/v2/auth"

  private val consentQuery =
    param[String]("client_id") & param[String]("redirect_uri") & param[String]("response_type") &
      param[String]("scope") & param[String]("code_challenge") &
      param[String]("code_challenge_method") & param[String]("state") &
      param[String]("access_type") & param[String]("prompt")

  /** (code, state, error): where the browser comes back, with a code, or an error (e.g.
    * access_denied, when the user refused), and our state.
    */
  private type Redirection = (Option[String], Option[String], Option[String])

  private val redirectionQuery =
    param[String]("code").? & param[String]("state").? & param[String]("error").?

  /** At `oauth`. */
  private val tokenUrl = Url(root / "token")

  /** (grant_type, refresh_token, client_id, client_secret) */
  private type RefreshForm = (String, String, String, String)

  private val refreshForm =
    param[String]("grant_type") & param[String]("refresh_token") & param[String]("client_id") &
      param[String]("client_secret")

  /** (grant_type, code, code_verifier, redirect_uri, client_id, client_secret) */
  private type CodeForm = (String, String, String, String, String, String)

  private val codeForm =
    param[String]("grant_type") & param[String]("code") & param[String]("code_verifier") &
      param[String]("redirect_uri") & param[String]("client_id") & param[String]("client_secret")
}
