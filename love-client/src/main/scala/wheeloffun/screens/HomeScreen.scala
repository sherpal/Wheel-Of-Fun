package wheeloffun.screens

import wheeloffun.App
import wheeloffun.gui.*
import wheeloffun.ui.{ButtonStyle, Theme}

/** Where everything starts: spinning the wheel (after the parents chose what it draws from), or
  * managing the activities (the parents' back-office).
  */
final class HomeScreen(app: App) extends Screen(app) {
  private val heading = frame
    .createFontString(i18n.appTitle, Theme.huge)
    .setPoint(Point.Bottom, frame, Point.Center, 0, -170)

  frame
    .createFontString(
      i18n.activityCount(app.catalog.activities.count(_.active)),
      colour = Theme.muted
    )
    .setPoint(Point.Top, heading, Point.Bottom, 0, 14)

  private val spinButton = Button(frame, i18n.spinTheWheel, ButtonStyle.Fun)
    .setSize(440, 110)
    .setPoint(Point.Center, frame, Point.Center, 0, -10)
  spinButton.fontString.setFontSize(Theme.title)
  spinButton.setScript(Script.OnClick)(_ => app.showPreparation())
  Templates.gleam(spinButton, Theme.fun)

  Button(frame, i18n.manageActivities)
    .setSize(300, 46)
    .setPoint(Point.Top, spinButton, Point.Bottom, 0, 60)
    .setScript(Script.OnClick)(_ => app.showAdmin())
}
