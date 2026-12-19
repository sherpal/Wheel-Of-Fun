package wheeloffun.lua

import scala.scalajs.js
import scala.scalajs.js.annotation.*

import wheeloffun.love.{DroppedFile, Image, ImageData}

/** Non-blocking HTTP and HTTPS (src/main/lua/http.lua). */
@js.native @JSImport("http", JSImport.Namespace)
object HttpModule extends js.Object {

  /** Returns the id of the request. Without a content-type in `headers`, the body is sent as
    * application/json.
    */
  def request(
      method: String,
      url: String,
      body: String,
      headers: js.Dictionary[String]
  ): Int = js.native

  /** Writes the body of the response to `file` (a path of the operating system), only if the status
    * is 200 (the response's `body` is then empty). Its progress is polled too.
    */
  @JSName("request")
  def requestFile(
      method: String,
      url: String,
      body: String,
      headers: js.Dictionary[String],
      file: String
  ): Int = js.native

  /** The next response, or null. */
  def poll(): HttpResponse = js.native
}

/** A response, or the progress of a download (when `received` is defined, the other fields then
  * being undefined).
  */
@js.native
trait HttpResponse extends js.Object {
  val id: Int = js.native

  /** The bytes received so far, by a download. */
  val received: js.UndefOr[Double] = js.native

  /** 0 if the request failed (see `error`). */
  val status: Int       = js.native
  val body: String      = js.native
  val setCookie: String = js.native
  val error: String     = js.native
}

/** A module whose inputs are handled one after the other by a LÖVE thread, see `workers.module`
  * (src/main/lua/workers.lua).
  *
  * @tparam I
  *   what the thread is given
  * @tparam R
  *   what it gives back
  */
@js.native
trait WorkerModule[I, R] extends js.Object {

  /** Gives the input to the thread; returns the id of its result. */
  def run(input: I): Int = js.native

  /** The next result, if there is one. */
  def poll(): js.UndefOr[WorkerResult[R]] = js.native
}

@js.native
trait WorkerResult[R] extends js.Object {
  val id: Int = js.native

  /** Meaningless if there is an `error`. */
  val result: R = js.native

  /** Empty when it worked. */
  val error: String = js.native
}

/** A one-shot HTTP server on 127.0.0.1 (src/main/lua/loopback.lua), where the browser comes back
  * after signing in with OAuth.
  */
@js.native @JSImport("loopback", JSImport.Namespace)
object LoopbackModule extends js.Object {

  /** Listens on a port that the system chooses; `listener` is null if it cannot (see `error`). */
  def listen(): (listener: LoopbackListener, error: String) = js.native
}

@js.native
trait LoopbackListener extends js.Object {
  val port: Int = js.native

  /** The target of the next request (e.g. "/?code=..."), answered with `page` (HTML), if there is
    * one. Never blocks.
    */
  def poll(page: String): js.UndefOr[String] = js.native

  def close(): Unit = js.native
}

/** Files that the user gives, from anywhere on the computer (src/main/lua/files.lua). */
@js.native @JSImport("files", JSImport.Namespace)
object FilesModule extends js.Object {

  /** Asks for a file to open with the system's dialog (`extensions` separated by semicolons, e.g.
    * "json"). Once it is chosen and read, calls `callback(path, contents, "")`; with an error,
    * `callback("", "", error)`; when the user cancels, `callback("", "", "")`.
    */
  def choose(
      title: String,
      filterName: String,
      extensions: String,
      callback: js.Function3[String, String, String, Unit]
  ): Unit = js.native

  /** The contents of a file dropped on the window; `contents` is null if it cannot be read (then
    * `error` says why).
    */
  def readDropped(file: DroppedFile): (contents: String, error: String) = js.native
}

/** Helpers of the ScalaLove runtime. */
@js.native @JSGlobal("scalalove")
object ScalaLove extends js.Object {
  def stringToBytes(s: String): Array[Byte]     = js.native
  def bytesToString(bytes: Array[Byte]): String = js.native

  /** A Lua sequence (1-based table, as returned by Lua functions) as a JS array. */
  def fromLuaSequence[A](sequence: LuaSequence[A]): js.Array[A] = js.native
  def toLuaSequence[A](array: js.Array[A]): LuaSequence[A]      = js.native
}

/** A Lua table with elements at indices 1 to n (convert it with `ScalaLove.fromLuaSequence`). */
@js.native
trait LuaSequence[A] extends js.Object

/** LuaJIT's `jit` module. */
@js.native @JSGlobal("jit")
object Jit extends js.Object {

  /** The processor's architecture: "x86", "x64", "arm", "arm64", ... */
  val arch: String = js.native
}

/** The values given by the build (`luaConfig`, see project/LuaSettings.scala), from the Lua module
  * that `luaLink` generates. A value that the build does not give is null.
  *
  * Whether the program was linked in prod mode is `scala.scalajs.LinkingInfo.productionMode`.
  */
@js.native @JSImport("build_config", JSImport.Namespace)
object BuildConfig extends js.Object {

  /** "dev" or "prod" (`LuaSettings.luaMode`), like `LinkingInfo.productionMode`. */
  val mode: String = js.native

  /** The version of the packages (see `LuaSettings.programVersion`). Undefined in dev. */
  val version: js.UndefOr[String] = js.native
}

@js.native @JSGlobal("os")
object Os extends js.Object {
  def getenv(name: String): js.UndefOr[String] = js.native
}

/** Images, from src/main/lua/images.lua. */
@js.native @JSImport("images", JSImport.Namespace)
object Images extends js.Object {

  /** The image at this path of the game directory, or null if there is none. */
  def load(path: String): js.UndefOr[Image] = js.native

  /** The pixels of the image at this path of the game directory, or null if there is none. */
  def loadData(path: String): js.UndefOr[ImageData] = js.native

  /** The image in this file of the operating system, or null if it cannot be read or is not an
    * image.
    */
  def loadFile(path: String): js.UndefOr[Image] = js.native
}
