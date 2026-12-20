package wheeloffun.screens

import scala.concurrent.ExecutionContext

import models.{Activity, Catalog, CategoryChoice, Draw, DrawCriteria, Drawable}
import wheeloffun.App
import wheeloffun.gui.*
import wheeloffun.love.LoveMath
import wheeloffun.storage.ActivityImages
import wheeloffun.ui.{ButtonStyle, Colour, Theme}
import wheeloffun.wheel.{Confetti, Sounds, WheelView}

/** What a [[WheelScreen]] draws. */
enum WheelKind {

  /** The activities that the criteria accept. */
  case Activities

  /** The categories that have activities that the criteria accept (all with the same chance), for
    * when nobody knows what they want to do: the activities of the category drawn can then be drawn
    * in turn.
    */
  case Categories
}

/** The children's screen: the wheel of the activities (or of the categories) that the parents
  * chose, and a big button that spins it (so does a click on the wheel, or Space). Once it stops,
  * what it drew is shown in large (an activity with its image and description), under confetti. The
  * wheel may be spun again, with or without what it drew before.
  *
  * @param fromCategories
  *   whether the wheel of the categories drew the category of these activities (it can then be spun
  *   again)
  */
final class WheelScreen(
    app: App,
    kind: WheelKind,
    criteria: DrawCriteria,
    fromCategories: Boolean
)(using ExecutionContext)
    extends Screen(app) {

  /** What the wheel drew before, and no longer has: activities' ids, or categories' names. */
  private var excluded = Set.empty[String]

  topLeftButton(i18n.changeCriteria)(() => app.showPreparation())
  if kind == WheelKind.Categories then title(i18n.categoryWheel)
  if fromCategories then {
    val back = Button(frame, i18n.backToCategoryWheel)
    back
      .setSize(back.fontString.stringWidth + 36, 38)
      .setPoint(Point.TopRight, frame, Point.TopRight, -24, 26)
      .setScript(Script.OnClick)(_ => app.showWheel(WheelKind.Categories, app.criteria))
  }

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
      showItems()
    }

  private val nothingLeft = frame
    .createFontString(
      if kind == WheelKind.Activities then i18n.noActivityLeft else i18n.noCategoryLeft,
      Theme.large
    )
    .setPoint(Point.Center, wheel, Point.Center)

  frame.enableKeyboard(true).setPropagateKeyboardInput(true)
  frame.setScript(Script.OnKeyDown)(scancode => if scancode == "space" then spin())

  private val confetti = Confetti(frame).setFrameStrata(Strata.FullscreenDialog)

  private var result = Option.empty[Dialog]

  showItems()

  private def catalog: Catalog = app.catalog

  /** How what it drew is remembered, to leave it out. */
  private def key(item: Drawable): String = item match {
    case activity: Activity => activity.id
    case other => other.name
  }

  private def items: Vector[Drawable] = {
    val all = kind match {
      case WheelKind.Activities => criteria.eligible(catalog.activities)
      case WheelKind.Categories => criteria.eligibleCategories(catalog).map(CategoryChoice(_))
    }
    all.filterNot(item => excluded.contains(key(item)))
  }

  private def showItems(): Unit = {
    val shown = items
    wheel.setItems(shown).setShown(shown.nonEmpty)
    nothingLeft.setShown(shown.isEmpty)
    spinButton.setEnabled(shown.nonEmpty)
    val names = kind match {
      case WheelKind.Activities =>
        catalog.activities.filter(a => excluded.contains(a.id)).map(_.name)
      case WheelKind.Categories => Catalog.sorted(excluded.toVector)(identity)
    }
    excludedText.setText(
      if names.isEmpty then "" else i18n.excludedFromWheel(names.mkString(", "))
    )
    restoreButton.setShown(names.nonEmpty)
  }

  private def spin(): Unit = if !wheel.isSpinning && result.isEmpty then
    Draw.pick(items, LoveMath.random()).foreach { drawn =>
      spinButton.disable()
      wheel.spin(
        drawn,
        () => {
          spinButton.enable()
          showResult(drawn)
        }
      )
    }

  /** What the wheel drew, over it. */
  private def showResult(drawn: Drawable): Unit = {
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
      .createFontString(drawn.name, Theme.giant, Colour.rgb(255, 209, 102))
      .setWordWrap(true)
      .setJustifyH(JustifyH.Center)
      .setPoint(Point.Top, heading, Point.Bottom, 0, 10)
      .setWidth(760)
    val above = drawn match {
      case activity: Activity => activityDetails(dialog, activity, name)
      case _ => categoryDetails(drawn.name, panel, name)
    }

    val again = Button(panel, i18n.spinAgain, ButtonStyle.Fun)
      .setSize(250, 56)
    again.fontString.setFontSize(Theme.large)
    again.setScript(Script.OnClick) { _ =>
      dialog.close()
      spin()
    }
    // (the big button of a category is the one to its activities)
    if kind == WheelKind.Categories then again.setStyle(ButtonStyle.Normal)
    val without = Button(
      panel,
      if kind == WheelKind.Activities then i18n.spinAgainWithout
      else i18n.spinAgainWithoutCategory
    )
      .setSize(320, 56)
    without.setScript(Script.OnClick) { _ =>
      excluded += key(drawn)
      dialog.close()
      showItems()
      spin()
    }
    // without it, there would be nothing left to draw
    without.setEnabled(items.size > 1)
    again.setPoint(Point.TopRight, above, Point.Bottom, -8, 28)
    without.setPoint(Point.TopLeft, above, Point.Bottom, 8, 28)

    // as high as its contents (which grow when the image is loaded)
    panel.setScript(Script.OnUpdate)(_ => panel.setHeight(again.bottom - panel.top + 28))
  }

  /** Under the activity's name: its image (once loaded), description and duration. Gives the region
    * under which the buttons go.
    */
  private def activityDetails(dialog: Dialog, activity: Activity, name: Region): Region = {
    val panel = dialog.panel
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
    if detailsText.nonEmpty then details else image
  }

  /** Under the category's name: its activities that can be drawn, and a big button that shows their
    * wheel. Gives the region under which the other buttons go.
    */
  private def categoryDetails(category: String, panel: Frame, name: Region): Region = {
    val narrowed   = criteria.narrowedTo(category)
    val activities = Catalog.sorted(narrowed.eligible(catalog.activities))(_.name)
    val shown =
      activities.take(maxNames).map(_.name) ++ Option.when(activities.size > maxNames)("…")
    val names = panel
      .createFontString(shown.mkString(", "), Theme.body, Theme.muted)
      .setWordWrap(true)
      .setJustifyH(JustifyH.Center)
      .setPoint(Point.Top, name, Point.Bottom, 0, 14)
      .setWidth(700)
    val activityWheel =
      Button(panel, i18n.spinActivitiesOf(activities.size), ButtonStyle.Fun)
        .setSize(520, 64)
        .setPoint(Point.Top, names, Point.Bottom, 0, 24)
    activityWheel.fontString.setFontSize(Theme.large)
    activityWheel.setScript(Script.OnClick)(_ =>
      app.showWheel(WheelKind.Activities, narrowed, fromCategories = true)
    )
    activityWheel
  }

  private val maxImageWidth  = 520.0
  private val maxImageHeight = 300.0

  /** The names of the activities of a category shown under it, at most. */
  private val maxNames = 12
}
