# Wheel of Fun

A wheel of activities to spin, as a [LÖVE](https://love2d.org) app written in Scala (in French). The
activities are kept in a Google spreadsheet, used as a personal database.

## Run locally

Make sure you have sbt installed on your machine, and [LÖVE](https://love2d.org) 12 (in development,
see [the app's README](love-client/README.md): on Linux, sbt gets it for you).

```bash
sbt love-client/luaRun
```

## Google Sheets

The app reads and writes the spreadsheet as you, through the Google Sheets API (free), once you
signed in with Google in the browser. It needs an OAuth client of your own, once:

1. In the [Google Cloud console](https://console.cloud.google.com), create a project, and enable
   the **Google Sheets API** for it.
2. In **Google Auth Platform**, configure the consent screen: the "External" audience, any app name,
   your email, and add yourself as a **test user**. The app stays in "Testing": Google then forgets
   its refresh tokens after 7 days, and the app asks to sign in again.
3. In **Clients**, create a client of type **Desktop app**, and download its JSON file.
4. Run the app, click "Choisir le fichier du client…" and choose that file (or drop it on the
   window). The app keeps it as `google-client.json` in the `dev` directory of LÖVE's save directory
   (`prod` for the packages, see [the app's README](love-client/README.md#saved-files)).
5. Click "Se connecter à Google": Google's consent page opens in the browser (it
   warns that Google has not verified the app: continue), and the app keeps the refresh token in
   `google-token.json`, next to the client's file.

## Sub-projects

* `love-client`: the app, a LÖVE game written in Scala (see [its README](love-client/README.md));
* `lua-linker`: the Scala.js IR → Lua linker that compiles it (see [its README](lua-linker/README.md));
* `shared`: code that does not depend on LÖVE (cross-compiled for the JVM too, e.g. to test it
  there), such as the texts of the UI (`services.i18n`).

The skeleton (the linker, the LÖVE facades, the UI toolkit, and the HTTP client) comes from
Battle for Flatland.
