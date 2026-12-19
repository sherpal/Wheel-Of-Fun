# Wheel of Fun

A wheel of activities to spin, as a [LÖVE](https://love2d.org) app written in Scala (in French). The
activities are kept in a Google spreadsheet, used as a personal database.

## Run locally

Make sure you have sbt installed on your machine, and [LÖVE](https://love2d.org) 12 (in development,
see [the app's README](love-client/README.md): on Linux, sbt gets it for you).

```bash
sbt love-client/luaRun
```

## Sub-projects

* `love-client`: the app, a LÖVE game written in Scala (see [its README](love-client/README.md));
* `lua-linker`: the Scala.js IR → Lua linker that compiles it (see [its README](lua-linker/README.md));
* `shared`: code that does not depend on LÖVE (cross-compiled for the JVM too, e.g. to test it
  there), such as the texts of the UI (`services.i18n`).

The skeleton (the linker, the LÖVE facades, the UI toolkit, and the HTTP client) comes from
Battle for Flatland.
