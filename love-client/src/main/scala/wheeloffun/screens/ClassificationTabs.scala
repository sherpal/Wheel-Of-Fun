package wheeloffun.screens

import models.{Catalog, SubCategory, Text}
import models.CatalogSheets.Sheet
import services.i18n.I18n
import wheeloffun.App
import wheeloffun.gui.*
import wheeloffun.ui.{ButtonStyle, Theme}

/** A list of rows in the back-office, under a button that adds an item: each row has a name, how
  * many activities it has, and its buttons (from the right).
  */
private abstract class ClassificationTab(
    app: App,
    frame: Frame,
    addText: String,
    emptyText: String
) {
  protected val i18n: I18n = I18n.current

  private val addButton = Button(frame, addText, ButtonStyle.Primary)
  addButton
    .setSize(addButton.fontString.stringWidth + 40, 38)
    .setPoint(Point.TopLeft, frame, Point.TopLeft)
    .setScript(Script.OnClick)(_ => add())

  private val list = ScrollFrame(frame)
    .setPoint(Point.TopLeft, frame, Point.TopLeft, 0, 56)
    .setPoint(Point.BottomRight, frame, Point.BottomRight)
    .setFitsContents(true)

  private val empty = list.scrollChild
    .createFontString(emptyText, colour = Theme.muted)
    .setPoint(Point.Top, list.scrollChild, Point.Top, 0, 30)

  private var rows    = Vector.empty[Frame]
  private var nextTop = 0.0

  protected def root: Frame = frame.gui.root

  protected def catalog: Catalog = app.catalog

  protected def add(): Unit

  /** Adds the rows (with [[row]]). */
  protected def fill(): Unit

  protected def refresh(): Unit = {
    rows.foreach(_.remove())
    rows = Vector.empty
    nextTop = 0
    fill()
    empty.setShown(rows.isEmpty)
  }

  /** A row under the previous ones, indented by `indent`, with these buttons from the right. */
  protected def row(name: String, activities: Int, indent: Double, large: Boolean)(
      buttons: (String, ButtonStyle, () => Unit)*
  ): Frame = {
    val height = if large then 48.0 else 40.0
    val top    = nextTop + (if large && rows.nonEmpty then 14 else 0)
    nextTop = top + height + 4
    val row = Frame(list.scrollChild)
      .setPoint(Point.TopLeft, list.scrollChild, Point.TopLeft, indent, top)
      .setPoint(Point.TopRight, list.scrollChild, Point.TopRight, -14, top)
      .setHeight(height)
      .setBackdrop(Backdrop(if large then Theme.panel.lighter(0.05) else Theme.panel, None, 6))
    val label = row
      .createFontString(name, if large then Theme.large else Theme.body)
      .setPoint(Point.Left, row, Point.Left, 14, 0)
    row
      .createFontString(i18n.activityCount(activities), Theme.small, Theme.muted)
      .setPoint(Point.Left, label, Point.Right, 12, 1)
    var right = -8.0
    for (text, style, onClick) <- buttons do {
      val button = Button(row, text, style)
      button
        .setSize(button.fontString.stringWidth + 24, 32)
        .setPoint(Point.Right, row, Point.Right, right, 0)
        .setScript(Script.OnClick)(_ => onClick())
      right -= button.width + 8
    }
    rows :+= row
    row
  }

  /** Changes the catalog, saves it, and shows it. */
  protected def save(sheets: Sheet*)(change: Catalog => Catalog): Unit = {
    app.update(sheets*)(change)
    refresh()
  }

  /** Whether another name than `current` is the same as `name`. */
  protected def taken(names: Seq[String], current: String)(name: String): Boolean =
    names.exists(other => other != current && Text.sameName(other, name))
}

/** The categories and their sub-categories, in the back-office. A category can only be removed once
  * it has no activities; a sub-category can be at any time (its activities stay in its category).
  */
final class CategoriesTab(app: App, frame: Frame)
    extends ClassificationTab(app, frame, I18n.current.newCategory, I18n.current.noCategory) {
  refresh()

  protected def add(): Unit = Prompts.newCategory(app, root)(_ => refresh())

  protected def fill(): Unit =
    for category <- catalog.categories do {
      val name = category.name
      row(name, catalog.activitiesIn(name).size, 0, large = true)(
        (i18n.delete, ButtonStyle.Danger, () => remove(name)),
        (i18n.rename, ButtonStyle.Normal, () => rename(name)),
        (
          i18n.newSubCategory,
          ButtonStyle.Normal,
          () => Prompts.newSubCategory(app, root, name)(_ => refresh())
        )
      )
      for sub <- category.subCategories do {
        val subCategory = SubCategory(name, sub)
        row(sub, catalog.activitiesIn(subCategory).size, 40, large = false)(
          (i18n.delete, ButtonStyle.Danger, () => removeSub(subCategory)),
          (i18n.rename, ButtonStyle.Normal, () => renameSub(subCategory))
        )
      }
    }

  private def rename(name: String): Unit =
    Prompts.rename(root, i18n.renameCategory, name, taken(catalog.categories.map(_.name), name))(
      newName =>
        save(Sheet.Categories, Sheet.Activities, Sheet.Wheels)(_.renameCategory(name, newName))
    )

  private def remove(name: String): Unit = {
    val count = catalog.activitiesIn(name).size
    if count > 0 then
      Dialog.message(root, i18n.deleteCategory, i18n.categoryHasActivities(name, count), i18n.ok)
    else
      Dialog.confirm(
        root,
        i18n.deleteCategory,
        i18n.confirmDeleteCategory(name),
        i18n.delete,
        i18n.cancel
      )(() => save(Sheet.Categories, Sheet.Wheels)(_.withoutCategory(name)))
  }

  private def renameSub(subCategory: SubCategory): Unit = {
    val names = catalog.category(subCategory.category).fold(Vector.empty[String])(_.subCategories)
    Prompts.rename(root, i18n.renameSubCategory, subCategory.name, taken(names, subCategory.name))(
      newName =>
        save(Sheet.Categories, Sheet.Activities, Sheet.Wheels)(
          _.renameSubCategory(subCategory, newName)
        )
    )
  }

  private def removeSub(subCategory: SubCategory): Unit =
    Dialog.confirm(
      root,
      i18n.deleteSubCategory,
      i18n.confirmDeleteSubCategory(subCategory.name, catalog.activitiesIn(subCategory).size),
      i18n.delete,
      i18n.cancel
    )(() =>
      save(Sheet.Categories, Sheet.Activities, Sheet.Wheels)(_.withoutSubCategory(subCategory))
    )
}

/** The tags, in the back-office. Removing one removes it from its activities. */
final class TagsTab(app: App, frame: Frame)
    extends ClassificationTab(app, frame, I18n.current.newTag, I18n.current.noTag) {
  refresh()

  protected def add(): Unit = Prompts.newTag(app, root)(_ => refresh())

  protected def fill(): Unit =
    for tag <- catalog.tags do
      row(tag, catalog.activitiesWith(tag).size, 0, large = false)(
        (i18n.delete, ButtonStyle.Danger, () => remove(tag)),
        (i18n.rename, ButtonStyle.Normal, () => rename(tag))
      )

  private def rename(tag: String): Unit =
    Prompts.rename(root, i18n.renameTag, tag, taken(catalog.tags, tag))(newName =>
      save(Sheet.Tags, Sheet.Activities, Sheet.Wheels)(_.renameTag(tag, newName))
    )

  private def remove(tag: String): Unit =
    Dialog.confirm(
      root,
      i18n.deleteTag,
      i18n.confirmDeleteTag(tag, catalog.activitiesWith(tag).size),
      i18n.delete,
      i18n.cancel
    )(() => save(Sheet.Tags, Sheet.Activities, Sheet.Wheels)(_.withoutTag(tag)))
}
