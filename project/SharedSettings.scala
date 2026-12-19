import org.portablescala.sbtplatformdeps.PlatformDepsPlugin.autoImport._
import sbt.Def.settings
import sbt._
import sbt.Keys.libraryDependencies

object SharedSettings {

  val circeVersion = "0.14.9"

  def apply(): Seq[Def.Setting[_]] = settings(
    libraryDependencies ++= Seq(
      // paths and query strings of URLs (it uses encodeURIComponent, decodeURIComponent and URL on
      // Scala.js, which lua-linker's runtime emulates)
      "be.doeraene" %%% "url-dsl" % "0.8.0",
      "org.scalameta" %%% "munit" % "1.0.1" % Test
    ) ++ Seq( // circe for json serialisation
      "io.circe" %%% "circe-core",
      "io.circe" %%% "circe-generic",
      "io.circe" %%% "circe-parser"
    ).map(_ % circeVersion)
  )

}
