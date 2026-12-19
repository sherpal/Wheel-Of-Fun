package wheeloffun.google

import io.circe.Decoder
import io.circe.parser.decode

import services.i18n.I18n
import wheeloffun.storage.SaveFiles

/** The app's OAuth client at Google (a "Desktop app" client of a Google Cloud project, see the
  * README), from the JSON file that Google Cloud's console downloads, which the user gives to the
  * app ([[GoogleClient.importFile]]), and which is kept in the save directory
  * ([[GoogleClient.file]]).
  *
  * The secret of a desktop app's client is not a secret (Google says so: anyone can read it in the
  * app), it is the user's consent that gives access to their spreadsheets.
  */
final case class GoogleClient(clientId: String, clientSecret: String)

object GoogleClient {

  /** In the save directory's "dev" or "prod" directory (see [[SaveFiles]]). */
  val file = "google-client.json"

  // { "installed": { "client_id": ..., "client_secret": ..., ... } }
  given Decoder[GoogleClient] = Decoder.instance { cursor =>
    val installed = cursor.downField("installed")
    for
      id     <- installed.get[String]("client_id")
      secret <- installed.get[String]("client_secret")
    yield GoogleClient(id, secret)
  }

  /** None when the file is not there, an error when it cannot be read. */
  def load(): Option[Either[String, GoogleClient]] = SaveFiles.readJson[GoogleClient](file)

  /** Keeps the contents of a file that the user gave, if it is the file of a desktop app's client
    * (otherwise, says why not).
    */
  def importFile(contents: String): Either[String, GoogleClient] =
    for
      client <- decode[GoogleClient](contents).left.map(_ => I18n.current.notAGoogleClientFile)
      _      <- SaveFiles.write(file, contents)
    yield client
}
