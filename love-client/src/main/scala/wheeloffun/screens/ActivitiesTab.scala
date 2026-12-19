package wheeloffun.screens

import scala.concurrent.ExecutionContext

import models.{Activity, Catalog}
import models.CatalogSheets.Sheet
import services.i18n.I18n
import wheeloffun.App
import wheeloffun.gui.*
import wheeloffun.ui.{ButtonStyle, Theme}

/** The activities, in the back-office: searched, filtered by category and status, and added,
  * changed ([[ActivityEditor]]), duplicated, activated or deactivated, and removed.
  */
final class ActivitiesTab(app: App, frame: Frame)(using ExecutionContext) {
  import ActivitiesTab.*

  private val i18n = I18n.current

  // --- Toolbar ---

  private val search = EditBox(frame, "", i18n.search, 80)
    .setSize(260, 38)
    .setPoint(Point.TopLeft, frame, Point.TopLeft)
  search.setScript(Script.OnTextChanged)(_ => refresh())

  private val categoryFilter = Dropdown[Option[String]](frame, _.getOrElse(i18n.allCategories))
    .setSize(240, 38)
    .setPoint(Point.TopLeft, search, Point.TopRight, 12, 0)
  categoryFilter.setScript(categoryFilter.OnValueChanged)(_ => refresh())

  private val statusFilter = Segmented[Status](frame, statusName)
    .setSize(330, 38)
    .setPoint(Point.TopLeft, categoryFilter, Point.TopRight, 12, 0)
  statusFilter.setOptions(Status.values.toSeq, Some(Status.All))
  statusFilter.setScript(statusFilter.OnValueChanged)(_ => refresh())

  private val addButton = Button(frame, i18n.newActivity, ButtonStyle.Primary)
  addButton
    .setSize(addButton.fontString.stringWidth + 40, 38)
    .setPoint(Point.TopRight, frame, Point.TopRight)
    .setScript(Script.OnClick)(_ => edit(None))

  private val count = frame
    .createFontString(size = Theme.small, colour = Theme.muted)
    .setPoint(Point.TopLeft, search, Point.BottomLeft, 2, 14)

  // --- List ---

  private val list = ScrollFrame(frame)
    .setPoint(Point.TopLeft, frame, Point.TopLeft, 0, 80)
    .setPoint(Point.BottomRight, frame, Point.BottomRight)
    .setFitsContents(true)

  private val empty = list.scrollChild
    .createFontString(i18n.noMatchingActivity, colour = Theme.muted)
    .setPoint(Point.Top, list.scrollChild, Point.Top, 0, 30)

  private var rows = Vector.empty[Frame]

  refresh()

  private def catalog: Catalog = app.catalog

  /** Shows the activities found, after the catalog or the filters changed. */
  private def refresh(): Unit = {
    categoryFilter.setOptions(
      None +: catalog.categories.map(c => Some(c.name)),
      categoryFilter.value.filter(_.forall(catalog.category(_).isDefined)).orElse(Some(None))
    )
    val category = categoryFilter.value.flatten
    val status   = statusFilter.value.getOrElse(Status.All)
    val found = Catalog
      .sorted(catalog.activities)(_.name)
      .filter(a => category.forall(_ == a.category))
      .filter(a =>
        status match {
          case Status.All => true
          case Status.Active => a.active
          case Status.Inactive => !a.active
        }
      )
      .filter(_.matches(search.text))
    count.setText(i18n.activitiesShown(found.size, catalog.activities.size))
    empty.setShown(found.isEmpty)
    rows.foreach(_.remove())
    rows = found.zipWithIndex.map((activity, i) => row(activity, i))
  }

  private def row(activity: Activity, index: Int): Frame = {
    val row = Frame(list.scrollChild)
      .setPoint(Point.TopLeft, list.scrollChild, Point.TopLeft, 0, index * (rowHeight + 4))
      .setPoint(Point.TopRight, list.scrollChild, Point.TopRight, -14, index * (rowHeight + 4))
      .setHeight(rowHeight)
      .setBackdrop(
        Backdrop(if index % 2 == 0 then Theme.panel else Theme.panel.lighter(0.04), None, 6)
      )
      .enableMouse(true)
    row.setScript(Script.OnClick)(_ => edit(Some(activity)))
    val nameColour = if activity.active then Theme.text else Theme.muted

    val name = row
      .createFontString(activity.name, colour = nameColour)
      .setPoint(Point.TopLeft, row, Point.TopLeft, 14, 9)
    row
      .createFontString(
        (Seq(activity.category) ++ activity.subCategory).mkString(" · "),
        Theme.small,
        Theme.muted
      )
      .setPoint(Point.TopLeft, name, Point.BottomLeft, 0, 4)
    // from the right: the buttons, the status, the weight, then the tags, as wide as what is left
    val remove = button(row, i18n.delete, ButtonStyle.Danger)(() => confirmRemove(activity))
      .setPoint(Point.Right, row, Point.Right, -10, 0)
    val duplicate = button(row, i18n.duplicate)(() => edit(Some(copyOf(activity)), isNew = true))
      .setPoint(Point.Right, remove, Point.Left, -8, 0)
    val modify = button(row, i18n.edit)(() => edit(Some(activity)))
      .setPoint(Point.Right, duplicate, Point.Left, -8, 0)

    val status = Button(row, if activity.active then i18n.active else i18n.inactive)
      .setStyle(if activity.active then ButtonStyle.Positive else ButtonStyle.Normal)
      .setSize(90, 32)
      .setPoint(Point.Right, modify, Point.Left, -24, 0)
    status.setScript(Script.OnClick)(_ =>
      save(_.withActivity(activity.copy(active = !activity.active)))
    )
    val weight = row
      .createFontString(i18n.weightShort(activity.weight), Theme.small, nameColour)
      .setPoint(Point.Right, status, Point.Left, -20, 0)
    row
      .createFontString(activity.tags.mkString(", "), Theme.small, Theme.muted)
      .setWordWrap(true)
      .setPoint(Point.Left, row, Point(0.3, 0.5))
      .setPoint(Point.Right, weight, Point.Left, -20, 0)
    row
  }

  private def button(row: Frame, text: String, style: ButtonStyle = ButtonStyle.Normal)(
      onClick: () => Unit
  ): Button = {
    val button = Button(row, text, style)
    button
      .setSize(button.fontString.stringWidth + 24, 32)
      .setScript(Script.OnClick)(_ => onClick())
  }

  /** A copy of the activity, as a new one (saved once the editor is). */
  private def copyOf(activity: Activity): Activity =
    activity.copy(id = "", name = i18n.copyOf(activity.name))

  private def edit(activity: Option[Activity], isNew: Boolean = false): Unit =
    ActivityEditor(app, frame.gui.root, activity, isNew || activity.isEmpty, () => refresh())

  private def confirmRemove(activity: Activity): Unit =
    Dialog.confirm(
      frame.gui.root,
      i18n.deleteActivity,
      i18n.confirmDeleteActivity(activity.name),
      i18n.delete,
      i18n.cancel
    )(() => save(_.withoutActivity(activity.id)))

  private def save(change: Catalog => Catalog): Unit = {
    app.update(Sheet.Activities)(change)
    refresh()
  }
}

object ActivitiesTab {
  private val rowHeight = 58.0

  enum Status {
    case All, Active, Inactive
  }

  private def statusName(status: Status): String = status match {
    case Status.All => I18n.current.allStatuses
    case Status.Active => I18n.current.activeOnes
    case Status.Inactive => I18n.current.inactiveOnes
  }
}
