import sbt.Keys._
import sbtcrossproject.CrossPlugin.autoImport.{crossProject, CrossType}

name := "Wheel of Fun"

version := "0.1"

ThisBuild / scalaVersion := "3.9.0"

val scalaCompilerOptions = List(
  "-deprecation",
  "-feature",
  "-Werror",
  "-Wunused:linted",
  "-unchecked",
  "-language:higherKinds",
  "-language:implicitConversions"
)

ThisBuild / scalacOptions := scalaCompilerOptions

inThisBuild(
  List(
    semanticdbEnabled := true // enable SemanticDB
  )
)

/** Code that does not depend on LÖVE (compiled for the JVM too, e.g. to test it there). */
lazy val `shared` = crossProject(JSPlatform, JVMPlatform)
  .crossType(CrossType.Pure)
  .settings(
    SharedSettings()
  )

/** The Scala.js IR -> Lua linker, which links `love-client` (a plain JVM project, run by sbt). */
lazy val `lua-linker` = project
  .in(file("./lua-linker"))
  .settings(
    libraryDependencies += "org.scala-js" %% "scalajs-linker" % scalaJSVersion
  )

/** The app, with LÖVE: Scala.js code linked to Lua by `lua-linker` (`love-client/luaLink` writes
  * the program in love-client/target/lua, `love-client/luaRun` runs it, and
  * `love-client/luaPackage` packages it with LÖVE for Windows, macOS and Linux, in
  * love-client/target/dist, linked in prod mode).
  */
lazy val `love-client` = project
  .in(file("./love-client"))
  .enablePlugins(ScalaJSPlugin)
  .settings(
    LuaSettings(`lua-linker`),
    LuaSettings.luaPackageTitle := "Wheel of Fun",
    Compile / mainClass := Some("wheeloffun.Main"),
    scalaJSUseMainModuleInitializer := true
  )
  .dependsOn(`shared`.js)
