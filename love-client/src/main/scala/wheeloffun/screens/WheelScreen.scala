package wheeloffun.screens

import scala.concurrent.ExecutionContext

import models.{Activity, Draw}
import wheeloffun.App
import wheeloffun.gui.*
import wheeloffun.love.LoveMath
import wheeloffun.storage.ActivityImages
import wheeloffun.ui.{ButtonStyle, Colour, Theme}
import wheeloffun.wheel.{Confetti, Sounds, WheelView}

/** The children's screen: the wheel of the activities chosen by the parents, and a big button that
  * spins it (so does a click on the wheel, or Space). Once it stops, the activity drawn is shown in
  * large, with its image and description, under confetti. The wheel may be spun again, with or
  * without the activities drawn before.
  */
final class WheelScreen(app: App)(using ExecutionContext) extends Screen(app) {

  /** The activities drawn before, that the wheel no longer has. */
  private var excluded = Set.empty[String]

  topLeftButton(i18n.changeCriteria)(() => app.showPreparation())

  private val wheel = WheelView(frame)
    .setPoint(Point.TopLeft, frame, Point.TopLeft, 40, 70)
    .setPoint(Point.BottomRight, frame, Point.BottomRight, -40, -150)
    .enableMouse(true)
  wheel.setScript(Script.OnClick)(_ => spin())

  private val spinButton = Button(frame, i18n.spin, ButtonStyle.Fun)
    .setSize(340, 96)
    .setPoint(Point.Bottom, frame, Point.Bottom, 0, -32)
  spinButton.fontString.setFontSize(Theme.huge)
  spinButton.setScript(Script.OnClick)(_ => spin())

  private val excludedText = frame
    .createFontString(size = Theme.small, colour = Theme.muted)
    .setWordWrap(true)
    .setPoint(Point.BottomLeft, frame, Point.BottomLeft, 24, -84)
    .setPoint(Point.BottomRight, spinButton, Point.BottomLeft, -30, -52)

  private val restoreButton = Button(frame, i18n.putThemBack)
  restoreButton
    .setSize(restoreButton.fontString.stringWidth + 30, 32)
    .setPoint(Point.BottomLeft, frame, Point.BottomLeft, 24, -38)
    .setScript(Script.OnClick) { _ =>
      excluded = Set.empty
      showActivities()
    }

  private val nothingLeft = frame
    .createFontString(i18n.noActivityLeft, Theme.large)
    .setPoint(Point.Center, wheel, Point.Center)

  frame.enableKeyboard(true).setPropagateKeyboardInput(true)
  frame.setScript(Script.OnKeyDown)(scancode => if scancode == "space" then spin())

  private val confetti = Confetti(frame).setFrameStrata(Strata.FullscreenDialog)

  private var result = Option.empty[Dialog]

  showActivities()

  private def eligible: Vector[Activity] =
    app.criteria.eligible(app.catalog.activities).filterNot(a => excluded.contains(a.id))

  private def showActivities(): Unit = {
    val activities = eligible
    wheel.setActivities(activities).setShown(activities.nonEmpty)
    nothingLeft.setShown(activities.isEmpty)
    spinButton.setEnabled(activities.nonEmpty)
    val names = app.catalog.activities.filter(a => excluded.contains(a.id)).map(_.name)
    excludedText.setText(
      if names.isEmpty then "" else i18n.excludedActivities(names.mkString(", "))
    )
    restoreButton.setShown(names.nonEmpty)
  }

  private def spin(): Unit = if !wheel.isSpinning && result.isEmpty then
    Draw.pick(eligible, LoveMath.random()).foreach { drawn =>
      spinButton.disable()
      wheel.spin(
        drawn,
        () => {
          spinButton.enable()
          showResult(drawn)
        }
      )
    }

  /** The activity drawn, over the wheel. */
  private def showResult(activity: Activity): Unit = {
    Sounds.fanfare()
    confetti.burst()
    val dialog = Dialog(frame, 820, 300)
    dialog.panel.setBackdrop(Backdrop(Theme.panel, Some(Theme.fun), 16))
    dialog.setOnClose(() => result = None)
    result = Some(dialog)
    val panel = dialog.panel

    val heading = panel
      .createFontString(i18n.andTheWinnerIs, Theme.large, Theme.muted)
      .setPoint(Point.Top, panel, Point.Top, 0, 26)
    val name = panel
      .createFontString(activity.name, Theme.giant, Colour.rgb(255, 209, 102))
      .setWordWrap(true)
      .setJustifyH(JustifyH.Center)
      .setPoint(Point.Top, heading, Point.Bottom, 0, 10)
      .setWidth(760)
    val image = panel.createTexture().setPoint(Point.Top, name, Point.Bottom, 0, 16).setSize(0, 0)
    val detailsText =
      (activity.description.toSeq ++ activity.duration.map(i18n.aboutMinutes)).mkString("\n")
    val details = panel
      .createFontString(detailsText, Theme.large, Theme.text)
      .setWordWrap(true)
      .setJustifyH(JustifyH.Center)
      .setPoint(Point.Top, image, Point.Bottom, 0, 16)
      .setWidth(700)
      .setShown(detailsText.nonEmpty)
    val above = if detailsText.nonEmpty then details else image

    val again = Button(panel, i18n.spinAgain, ButtonStyle.Fun)
      .setSize(250, 56)
    again.fontString.setFontSize(Theme.large)
    again.setScript(Script.OnClick) { _ =>
      dialog.close()
      spin()
    }
    val without = Button(panel, i18n.spinAgainWithout)
      .setSize(320, 56)
    without.setScript(Script.OnClick) { _ =>
      excluded += activity.id
      dialog.close()
      showActivities()
      spin()
    }
    // without it, there would be nothing left to draw
    without.setEnabled(eligible.size > 1)
    again.setPoint(Point.TopRight, above, Point.Bottom, -8, 28)
    without.setPoint(Point.TopLeft, above, Point.Bottom, 8, 28)

    // as high as its contents (which grow when the image is loaded)
    panel.setScript(Script.OnUpdate)(_ => panel.setHeight(again.bottom - panel.top + 28))

    for source <- activity.image do
      ActivityImages.get(source).foreach {
        case Some(loaded) if dialog.isOpen =>
          val scale = math.min(
            1.0,
            math.min(maxImageWidth / loaded.getWidth(), maxImageHeight / loaded.getHeight())
          )
          image.setImage(loaded).setSize(loaded.getWidth() * scale, loaded.getHeight() * scale)
        case _ => ()
      }
  }

  private val maxImageWidth  = 520.0
  private val maxImageHeight = 300.0
}
