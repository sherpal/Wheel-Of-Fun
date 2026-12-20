# Wheel of Fun

A wheel of activities to spin, as a [LÖVE](https://love2d.org) app written in Scala (in French). The
activities are kept in a Google spreadsheet, used as a personal database.

The parents manage the activities in the back-office ("Espace parents"): their category (and
sub-category), tags, image, description, duration, weight (from 1 to 5: an activity's probability
is its weight divided by the sum of the weights of the activities that can be drawn) and status
(the inactive ones are never drawn). Before a draw, they choose what the wheel draws from
(categories, narrowed down to some sub-categories, with OR between them; tags, with AND or OR
between them, and AND with the categories), or a wheel that they saved; then the children spin the
wheel, and the activity drawn is shown in large, with its image and description. When nobody knows
what they want to do, the children can spin the wheel of the categories instead (those with
activities to draw, all with the same chance), then the wheel of the activities of the category
drawn.

## The spreadsheet

The first time, the app creates a spreadsheet ("La roue des activités", with the examples of the
specification), or uses one that the user already has (its URL pasted). Its id is kept in
`spreadsheet.json`, in the save directory (see [the app's README](love-client/README.md#saved-files)).
It has a sheet per list, with a header row, written by the app at each change and readable (and
editable) by hand:

* `Activités`: the activities, one per row (`Id`, `Nom`, `Catégorie`, `Sous-catégorie`, `Tags`
  separated by commas, `Image` (a URL, or a file of the computer), `Description`, `Durée (min)`,
  `Pondération`, `Statut`: `Active` or `Inactive`);
* `Catégories`: the categories, and their sub-categories separated by commas;
* `Tags`: the tags;
* `Roues`: the saved wheels (`Nom`, `Catégories`, as `Catégorie` or `Catégorie > Sous-catégorie`
  separated by commas, `Tags`, and how they combine: `ET` or `OU`).

The names are matched whatever their case and accents, and what an activity uses but its sheet
misses is added (an activity without `Id` is given one): rows added by hand are taken as they are.
The app reads the spreadsheet once when it starts (restart it after editing the spreadsheet).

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
  there): the activities, their classification and the draw (`models`), and the texts of the UI
  (`services.i18n`).

The skeleton (the linker, the LÖVE facades, the UI toolkit, and the HTTP client) comes from
Battle for Flatland.
