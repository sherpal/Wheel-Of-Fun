package wheeloffun.screens

import scala.concurrent.ExecutionContext

import wheeloffun.App
import wheeloffun.gui.*
import wheeloffun.love.LoveSystem
import wheeloffun.ui.Theme

/** The parents' back-office: the activities ([[ActivitiesTab]]), and their classification
  * ([[CategoriesTab]], [[TagsTab]]), in tabs.
  */
final class AdminScreen(app: App)(using ExecutionContext) extends Screen(app) {
  import AdminScreen.Tab

  topLeftButton(i18n.home)(() => app.showHome())
  title(i18n.parentsArea)
  SaveStatusLine(app, frame).setPoint(Point.TopRight, frame, Point.TopRight, -24, 34)

  private val tabs = Segmented[Tab](frame, tabName)
    .setSize(540, 40)
    .setPoint(Point.Top, frame, Point.Top, 0, 84)

  /** Where the tabs are shown. */
  private val content = Frame(frame)
    .setPoint(Point.TopLeft, frame, Point.TopLeft, 24, 144)
    .setPoint(Point.BottomRight, frame, Point.BottomRight, -24, -64)

  private var tab = Option.empty[Frame]

  tabs.setScript(tabs.OnValueChanged)(show)
  tabs.setOptions(Tab.values.toSeq, Some(Tab.Activities))
  show(Tab.Activities)

  private def show(selected: Tab): Unit = {
    tab.foreach(_.remove())
    val shown = Frame(content).setAllPoints()
    selected match {
      case Tab.Activities => ActivitiesTab(app, shown)
      case Tab.Categories => CategoriesTab(app, shown)
      case Tab.Tags => TagsTab(app, shown)
    }
    tab = Some(shown)
  }

  private def tabName(tab: Tab): String = tab match {
    case Tab.Activities => i18n.activities
    case Tab.Categories => i18n.categories
    case Tab.Tags => i18n.tags
  }

  // --- The spreadsheet, at the bottom ---

  private val spreadsheet = frame
    .createFontString(i18n.keptInSpreadsheet, Theme.small, Theme.muted)
    .setPoint(Point.BottomLeft, frame, Point.BottomLeft, 24, -26)

  private val openButton = Button(frame, i18n.openSpreadsheet)
  openButton
    .setSize(openButton.fontString.stringWidth + 30, 32)
    .setPoint(Point.Left, spreadsheet, Point.Right, 16, 0)
    .setScript(Script.OnClick)(_ =>
      app.spreadsheetId.foreach(id =>
        LoveSystem.openURL(s"https://docs.google.com/spreadsheets/d/$id/edit")
      )
    )

  private val changeButton = Button(frame, i18n.chooseAnotherSpreadsheet)
  changeButton
    .setSize(changeButton.fontString.stringWidth + 30, 32)
    .setPoint(Point.Left, openButton, Point.Right, 10, 0)
    .setScript(Script.OnClick)(_ => app.changeSpreadsheet())
}

object AdminScreen {
  enum Tab {
    case Activities, Categories, Tags
  }
}
