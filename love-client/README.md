# The LÖVE app

The app is a [LÖVE](https://love2d.org) (12.0, for its HTTPS module) game written in Scala: the code
is compiled by Scala.js, and its IR is linked to Lua by [`lua-linker`](../lua-linker/README.md)
instead of JavaScript. It uses the `shared` code as it is.

```bash
sbt love-client/luaLink   # writes the program in love-client/target/lua
sbt love-client/luaRun    # links it and runs it with LÖVE 12 (see below)
```

LÖVE 12 has no release yet: `luaRun` runs it with `LOVE` if set, on Linux x64 with LÖVE's AppImage
of the builds that the packages are made with (see "Packaging", which tells how to get them),
otherwise with the `love` command (which must be LÖVE 12).

### Dev and prod builds

`luaLink` links in dev mode and `luaPackage` in prod mode (`LuaSettings.luaMode`, like Scala.js'
fastLink and fullLink). In the code, `scala.scalajs.LinkingInfo.productionMode` tells which, and
`LinkingInfo.linkTimeIf(LinkingInfo.productionMode) { ... } { ... }` only links one of the branches.

Values set by the build (`LuaSettings.luaConfig` in `build.sbt`, scoped to `luaPackage` for the
packages) are written to a generated Lua module, `build_config.lua`, and read through the
`wheeloffun.lua.BuildConfig` facade (a value that the build does not set is null):

* `mode`: `dev` or `prod`, the mode it was linked in;
* `version`, in the packages only: the start of the SHA-256 of the linked program
  (`LuaSettings.programVersion`).

### Saved files

What the app keeps between sessions is in LÖVE's save directory (see "Packaging" for where it is),
in its `dev` or `prod` directory after the mode it was linked in (`storage.SaveFiles`): what `luaRun`
saves never reaches the packages, and the other way around. There are `client.log` (see
"Packaging"), and Google's files (see [the main README](../README.md#google-sheets)):
`google-client.json`, which the user gives to the app (chosen with the system's dialog, or dropped
on the window), and `google-token.json`, the refresh token. There are also `spreadsheet.json`, the
id of the spreadsheet of the activities, and `images/`, the images of the activities downloaded
from their URLs (named after the URL's hash).

## Code organisation

The code (`src/main/scala/wheeloffun`) is organised by package:

* `Main` sets up the screen, and `App` goes from a screen to another, with what they share (the
  catalog of the activities, and the criteria of the draw);
* `screens` holds the screens: signing in with Google, choosing the spreadsheet, the home screen,
  the back-office (`AdminScreen`, with its tabs and `ActivityEditor`), the preparation of the draw
  (`PreparationScreen`) and the wheel (`WheelScreen`, of the activities or of their categories);
* `wheel` draws the wheel and spins it (`WheelView`), with confetti and sounds (made of samples:
  the app has no sound files);
* `gui` is a retained UI toolkit in the style of World of Warcraft's frames (with `Dialog`s, and
  `Flow`s of chips), and `ui` holds the theme (`Rect`, `Colour`, `Theme`);
* `http` holds `HttpClient`, JSON over HTTP(S) returning `Future`s;
* `google` signs in with Google (`GoogleAuth`, OAuth 2.0 for desktop apps: the browser comes back
  to a one-shot server on 127.0.0.1, `loopback.lua`) and talks to the Google Sheets API
  (`GoogleSheets`: read, write, append and clear ranges of cells, create spreadsheets and add
  sheets), and `GoogleConnection` shows where the sign-in is, under the title;
* `storage` holds `SaveFiles`, the files kept between sessions (see "Saved files"), the catalog
  kept in the spreadsheet (`CatalogStore`: read once, then each change writes the sheets it
  changed), and the images of the activities (`ActivityImages`);
* `love` holds the facades of LÖVE's API, and `lua` those of our own Lua modules (`src/main/lua`:
  `http.lua`, `loopback.lua`, `files.lua` (the files that the user gives, with the system's dialog
  or dropped on the window), `images.lua`, `workers.lua`, and `conf.lua`, LÖVE's configuration).

The texts of the UI come from an `I18n` (in the shared module's `services.i18n`): the app is in
French only (`FrenchI18n`, which `I18n.current` gives).

HTTP requests run on LÖVE threads (`http.lua`, `http_worker.lua`), so the loop never blocks;
`HttpClient` polls their responses with a timer and completes its `Future`s. A request goes to a
`Url` after the client's base URL: a path and/or a query made with
[url-dsl](https://github.com/sherpal/url-dsl) and their values (e.g.
`Url(root / segment[String] / "values" / segment[String], (id, range))`), encoded like JavaScript's
`encodeURIComponent` but keeping the colons (e.g. Google's `/{id}:batchUpdate`). Each request takes
its `Header`s (e.g. `Header.bearer(token)`; the body is JSON unless they give another
`content-type`), and `postForm` sends a form whose fields are url-dsl query parameters (e.g. to an
OAuth token endpoint). The answers that are not 2xx fail with an `HttpError`, with their status and
body.

## Testing

`tools/screenshot` runs a LÖVE game with scripted inputs (keys, held keys such as `lctrl:30-30`,
clicks, presses and releases to drag, mouse moves, text, wheel, files dropped on the window) and
takes screenshots at given frames (see its `main.lua`).

## Packaging

`sbt love-client/luaPackage` packages the app with LÖVE's own builds, so that its users do not
need to install LÖVE (see [Game Distribution](https://love2d.org/wiki/Game_Distribution)). It links
the app in prod mode (in `love-client/target/lua-package`), zips it into
`love-client/target/dist/WheelOfFun.love`, and writes next to it:

* `WheelOfFun-windows.zip`: `WheelOfFun.exe` (`love.exe` with the app appended, which LÖVE runs)
  and LÖVE's DLLs;
* `WheelOfFun-macos.zip`: `Wheel of Fun.app` (LÖVE's `love.app` with the app in its resources, and
  its own name and identifier);
* `WheelOfFun-linux.tar.gz`: LÖVE's AppImage, the app, and a `WheelOfFun` launcher (which runs the
  AppImage without FUSE, often not installed nowadays).

LÖVE 12 has no release yet: its builds are the artifacts of a run of LÖVE's continuous integration,
pinned in `project/LovePackage.scala` (`Build`). GitHub only gives them with a token: set
`GITHUB_TOKEN` (or `GH_TOKEN`) to a token of your GitHub account (LÖVE's repository is public, so any
token works, e.g. a fine-grained one with no permission), or download them from the page of the run
(`love-windows-x64.zip`, `love-macos.zip`, `love-linux-X64.AppImage.zip`) into `target/love-12.0`.
They are downloaded once, but GitHub keeps them for 90 days only: after that, take a newer run (its
id, and the ids of its artifacts, see `Build`). Their archives are copied entry by entry (with
commons-compress), keeping the Unix modes and the symbolic links of the macOS app.

What the app prints (and its uncaught errors) also goes to `client.log` in LÖVE's save directory
(`src/main/lua/console_log.lua`; in `dev/` or `prod/`, see "Saved files"), started anew at each
launch: on Windows, a LÖVE game has no console.
The save directory is `%APPDATA%\wheel-of-fun` with the Windows package,
`~/Library/Application Support/wheel-of-fun` with the macOS one, and
`~/.local/share/love/wheel-of-fun` with the Linux one (which runs the app with `love`).

The packages are not signed: on Windows, SmartScreen asks to confirm ("More info", then "Run
anyway"); on macOS, the app must be unquarantined and signed again (adding the app to LÖVE's app
breaks its signature), in a terminal, once:

```bash
xattr -cr "Wheel of Fun.app"
codesign --force --deep --sign - "Wheel of Fun.app"
```
