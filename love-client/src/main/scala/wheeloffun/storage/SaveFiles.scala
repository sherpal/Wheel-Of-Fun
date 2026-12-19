package wheeloffun.storage

import io.circe.{Decoder, Encoder}
import io.circe.parser.decode

import wheeloffun.love.Filesystem
import wheeloffun.lua.BuildConfig

/** The files kept between sessions, in LÖVE's save directory: in its "dev" or "prod" directory,
  * after the mode the program was linked in (`luaLink` links in dev, `luaPackage` in prod), so
  * that the packages never see what was saved while developing (e.g. the Google tokens).
  */
object SaveFiles {

  /** "dev" or "prod", in the save directory (`client.log` is there too, see console_log.lua). */
  val directory: String = Option(BuildConfig.mode).getOrElse("dev")

  /** The path of a file in LÖVE's file system (relative to the save directory). */
  def path(name: String): String = s"$directory/$name"

  /** The path of a file for the operating system, e.g. to tell the user where to put it. */
  def absolutePath(name: String): String = s"${Filesystem.getSaveDirectory()}/${path(name)}"

  def exists(name: String): Boolean = Filesystem.getInfo(path(name)).isDefined

  def read(name: String): Option[String] =
    if exists(name) then Option(Filesystem.read(path(name)).contents) else None

  /** Writes the file (creating the directory if needed), or fails with the reason why it could not.
    */
  def write(name: String, contents: String): Either[String, Unit] = {
    Filesystem.createDirectory(directory)
    val result = Filesystem.write(path(name), contents)
    Either.cond(result.success, (), s"Cannot write ${path(name)}: ${result.message}")
  }

  def remove(name: String): Boolean = Filesystem.remove(path(name))

  /** The file decoded from JSON: None if it does not exist, an error if it cannot be decoded. */
  def readJson[A: Decoder](name: String): Option[Either[String, A]] =
    read(name).map(contents =>
      decode[A](contents).left.map(error => s"${path(name)}: ${error.getMessage}")
    )

  def writeJson[A: Encoder](name: String, value: A): Either[String, Unit] =
    write(name, Encoder[A].apply(value).spaces2)
}
