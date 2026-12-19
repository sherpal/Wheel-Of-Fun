package wheeloffun

import scala.concurrent.ExecutionContext
import scala.util.{Failure, Success}

import services.i18n.I18n
import wheeloffun.google.{GoogleAuth, GoogleClient, GoogleSheets}
import wheeloffun.gui.*
import wheeloffun.love.DroppedFile
import wheeloffun.lua.FilesModule
import wheeloffun.ui.{ButtonStyle, Theme}

/** The connection to Google, under the title: what is missing (the OAuth client's file, which the
  * user chooses with the system's dialog, or drops on the window), or a button to sign in, or that
  * we are signed in. Gives the [[GoogleSheets]] to `onSignedIn` once signed in.
  */
final class GoogleConnection(parent: Frame, onSignedIn: GoogleSheets => Unit)(using
    ExecutionContext
) {
  private val i18n = I18n.current

  /** Once we have the client's file. */
  private var auth = Option.empty[GoogleAuth]

  /** Where the buttons are, from the top: they stay there whatever the status' length (up to 3
    * lines), not to move under the mouse.
    */
  private val buttonsTop = 230

  private val status = parent
    .createFontString(colour = Theme.muted)
    .setWordWrap(true)
    .setJustifyH(JustifyH.Center)
    .setPoint(Point.TopLeft, parent, Point.TopLeft, 60, 140)
    .setPoint(Point.TopRight, parent, Point.TopRight, -60, 140)

  private val signInButton = Button(parent, i18n.signInWithGoogle, ButtonStyle.Primary)
    .setSize(260, 38)
    .setPoint(Point.Top, parent, Point.Top, 0, buttonsTop)
    .hide()
  signInButton.setScript(Script.OnClick)(_ => auth.foreach(signIn))

  /** Under the sign in button, or in its place. */
  private val importButton = Button(parent, i18n.chooseGoogleClientFile)
    .setSize(260, 38)
    .hide()
  importButton.setScript(Script.OnClick)(_ => chooseFile())

  GoogleClient.load() match {
    case None => noClient(i18n.googleClientMissing)
    case Some(Left(error)) => noClient(i18n.googleClientInvalid(error))
    case Some(Right(client)) => useClient(client)
  }

  /** A file dropped on the window: the client's file, while we are not signed in. */
  def fileDropped(file: DroppedFile): Unit = if importButton.isShown then {
    val read = FilesModule.readDropped(file)
    if read.contents == null then status.setText(i18n.cannotReadFile(read.error))
    else imported(read.contents)
  }

  private def chooseFile(): Unit =
    FilesModule.choose(
      i18n.chooseGoogleClientFile,
      "JSON",
      "json",
      (path, contents, error) =>
        if error.nonEmpty then status.setText(i18n.cannotReadFile(error))
        // (otherwise, the user cancelled)
        else if path.nonEmpty then imported(contents)
    )

  private def imported(contents: String): Unit =
    GoogleClient.importFile(contents) match {
      case Left(error) => status.setText(i18n.googleClientInvalid(error))
      case Right(client) =>
        auth.foreach(_.cancelSignIn())
        val clientAuth = GoogleAuth(client)
        // the refresh token, if any, is another client's
        clientAuth.signOut()
        auth = Some(clientAuth)
        notSignedIn(i18n.notSignedInWithGoogle)
    }

  private def useClient(client: GoogleClient): Unit = {
    val clientAuth = GoogleAuth(client)
    auth = Some(clientAuth)
    if clientAuth.isSignedIn then check(clientAuth) else notSignedIn(i18n.notSignedInWithGoogle)
  }

  /** Whether Google still accepts our refresh token. */
  private def check(auth: GoogleAuth): Unit =
    auth.accessToken().onComplete {
      case Success(_) => signedIn(auth)
      case Failure(error) => notSignedIn(error.getMessage)
    }

  /** (Clicking the button again starts again, e.g. after Google refused the account in the browser,
    * which then never comes back to us.)
    */
  private def signIn(auth: GoogleAuth): Unit = {
    status.setText(i18n.signingInWithGoogle)
    auth.signIn().onComplete {
      case Success(_) => signedIn(auth)
      // another sign-in took its place
      case Failure(_: GoogleAuth.SignInCancelled) => ()
      case Failure(error) => notSignedIn(error.getMessage)
    }
  }

  private def noClient(message: String): Unit = {
    status.setText(message)
    signInButton.hide()
    showImportButton()
  }

  /** (The user may also give another client's file, e.g. when Google does not know this one.) */
  private def notSignedIn(message: String): Unit = {
    status.setText(message)
    signInButton.show()
    showImportButton()
  }

  private def signedIn(auth: GoogleAuth): Unit = {
    status.setText(i18n.signedInWithGoogle)
    signInButton.hide()
    importButton.hide()
    onSignedIn(GoogleSheets(auth))
  }

  private def showImportButton(): Unit = {
    val top = if signInButton.isShown then buttonsTop + 58 else buttonsTop
    importButton.clearAllPoints().setPoint(Point.Top, parent, Point.Top, 0, top).show()
  }
}
