package wheeloffun.storage

import scala.collection.mutable
import scala.concurrent.{ExecutionContext, Future}

import wheeloffun.http.{HttpClient, Url}
import wheeloffun.love.{Filesystem, Image, LoveData}
import wheeloffun.lua.Images

/** The images of the activities (see `models.Activity.image`): a URL, whose image is downloaded
  * once into the save directory ("images", named after the URL's hash), or a file of the computer.
  */
object ActivityImages {
  private val directory = "images"

  /** By source, the images loaded (or being loaded) in this session. */
  private val images = mutable.Map.empty[String, Future[Option[Image]]]

  /** The image, or none if it cannot be loaded (the next call tries again). */
  def get(source: String)(using ExecutionContext): Future[Option[Image]] =
    images.getOrElseUpdate(
      source, {
        val image = load(source)
        image.foreach(found => if found.isEmpty then images.remove(source))
        image
      }
    )

  def isUrl(source: String): Boolean =
    source.startsWith("http://") || source.startsWith("https://")

  private def load(source: String)(using ExecutionContext): Future[Option[Image]] =
    if !isUrl(source) then Future.successful(Images.loadFile(source).toOption)
    else {
      val hash  = LoveData.encode("string", "hex", LoveData.hash("string", "sha1", source))
      val name  = s"$directory/$hash"
      def saved = Images.loadFile(SaveFiles.absolutePath(name)).toOption
      if SaveFiles.exists(name) then Future.successful(saved)
      else {
        Filesystem.createDirectory(SaveFiles.path(directory))
        HttpClient(source)
          .download(Url.empty, SaveFiles.absolutePath(name))
          .map(_ => saved)
          .recover { case error =>
            println(s"[images] Cannot download $source: ${error.getMessage}")
            None
          }
      }
    }
}
