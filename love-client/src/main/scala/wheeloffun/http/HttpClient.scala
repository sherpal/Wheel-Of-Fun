package wheeloffun.http

import scala.collection.mutable
import scala.concurrent.{ExecutionContext, Future, Promise}
import scala.scalajs.js

import urldsl.language.QueryParameters

import wheeloffun.lua.{HttpModule, HttpResponse}
import io.circe.{Decoder, Encoder}
import io.circe.parser.decode

/** A request that failed: `status` is 0 when there was no answer (then `message` says why),
  * otherwise it is the status of the answer (not 2xx), whose body is `body`.
  */
final class HttpError(message: String, val status: Int = 0, val body: String = "")
    extends Exception(message)

/** JSON over HTTP or HTTPS (see `http_worker.lua`), keeping the session cookie that the server
  * sets.
  *
  * A request goes to a [[Url]] after `baseUrl` (made with url-dsl). Its headers are given with it
  * (e.g. [[Header.bearer]]), on top of `defaultHeaders` (a header of the request replaces the
  * default one of the same name); without a `content-type`, its body is sent as application/json.
  * The answers with a 2xx status are successes, the others fail with an [[HttpError]].
  *
  * Requests run on a LÖVE thread; their responses are polled every frame by a timer, which
  * completes the corresponding futures.
  */
final class HttpClient(baseUrl: String, defaultHeaders: Seq[Header] = Nil)(using ExecutionContext) {
  import HttpClient.*

  private var cookie  = ""
  private val pending = mutable.Map.empty[Int, Promise[HttpResponse]]
  // of the downloads
  private val progress                                    = mutable.Map.empty[Int, Double => Unit]
  private var poller: Option[js.timers.SetIntervalHandle] = None

  def sessionCookie: String = cookie

  private def poll(): Unit = {
    var response = HttpModule.poll()
    while response != null do {
      response.received.toOption match {
        case Some(received) => progress.get(response.id).foreach(_(received))
        case None =>
          if response.setCookie != null && response.setCookie.nonEmpty then
            cookie = response.setCookie.takeWhile(_ != ';')
          progress.remove(response.id)
          pending.remove(response.id).foreach(_.success(response))
      }
      response = HttpModule.poll()
    }
    if pending.isEmpty then {
      poller.foreach(js.timers.clearInterval)
      poller = None
    }
  }

  /** The full URL of a request. */
  def fullUrl(url: Url): String =
    if url.encoded.isEmpty || url.encoded.startsWith("?") then baseUrl + url.encoded
    else s"$baseUrl/${url.encoded}"

  /** The body of the answer to this request. */
  def request(
      method: String,
      url: Url,
      body: String = "",
      headers: Seq[Header] = Nil,
      file: String = "",
      onProgress: Double => Unit = _ => ()
  ): Future[String] = {
    val promise    = Promise[HttpResponse]()
    val withCookie = if cookie.nonEmpty then Seq(Header.cookie(cookie)) else Nil
    // (the later ones replace the earlier ones of the same name)
    val allHeaders =
      js.Dictionary((defaultHeaders ++ withCookie ++ headers).map(h => h.name -> h.value)*)
    val id = HttpModule.requestFile(method, fullUrl(url), body, allHeaders, file)
    pending(id) = promise
    if file.nonEmpty then progress(id) = onProgress
    if poller.isEmpty then poller = Some(js.timers.setInterval(1)(poll()))
    promise.future.flatMap { response =>
      if response.status >= 200 && response.status < 300 then Future.successful(response.body)
      else if response.status == 0 then
        Future.failed(HttpError(s"$method $url failed: ${response.error}"))
      else
        Future.failed(
          HttpError(
            s"$method $url: HTTP ${response.status} ${response.body}",
            response.status,
            response.body
          )
        )
    }
  }

  def get[B: Decoder](url: Url, headers: Seq[Header] = Nil): Future[B] =
    request("GET", url, headers = headers).flatMap(decoded[B])

  /** GET of a text that is not JSON. */
  def getText(url: Url, headers: Seq[Header] = Nil): Future[String] =
    request("GET", url, headers = headers)

  /** Writes what is at this URL to `file` (a path of the operating system), telling `onProgress`
    * the bytes received so far, every now and then.
    */
  def download(url: Url, file: String, onProgress: Double => Unit = _ => ()): Future[Unit] =
    request("GET", url, file = file, onProgress = onProgress).map(_ => ())

  /** POST without response body. */
  def post[A: Encoder](url: Url, data: A, headers: Seq[Header] = Nil): Future[Unit] =
    request("POST", url, Encoder[A].apply(data).noSpaces, headers).map(_ => ())

  /** A request with a JSON body (e.g. POST, PUT or PATCH), and a JSON answer. */
  def send[A: Encoder, B: Decoder](
      method: String,
      url: Url,
      data: A,
      headers: Seq[Header] = Nil
  ): Future[B] =
    request(method, url, Encoder[A].apply(data).noSpaces, Header.json +: headers)
      .flatMap(decoded[B])

  /** A POST of an HTML form (e.g. to an OAuth token endpoint): its fields are the parameters of
    * `form` (url-dsl), with their `values`. The answer is JSON.
    */
  def postForm[Q, B: Decoder](
      url: Url,
      form: QueryParameters[Q, ?],
      values: Q,
      headers: Seq[Header] = Nil
  ): Future[B] =
    request("POST", url, form.createParamsString(values, Url.generator), Header.form +: headers)
      .flatMap(decoded[B])
}

object HttpClient {

  private def decoded[B: Decoder](body: String): Future[B] =
    Future.fromTry(
      decode[B](body).left.map(e => HttpError(s"Cannot decode $body: ${e.getMessage}")).toTry
    )
}
