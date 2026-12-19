package wheeloffun.screens

import scala.concurrent.ExecutionContext

import models.{Activity, Catalog, Text}
import models.CatalogSheets.Sheet
import services.i18n.I18n
import wheeloffun.App
import wheeloffun.gui.*
import wheeloffun.love.Timer
import wheeloffun.lua.FilesModule
import wheeloffun.storage.{ActivityImages, CatalogStore}
import wheeloffun.ui.{ButtonStyle, Theme}

/** The form of an activity, in a dialog: a new one, or one to change. The categories,
  * sub-categories and tags can be created from there too (they are saved at once, the activity only
  * once the form is).
  *
  * @param activity
  *   its values at first (none for a new one)
  * @param isNew
  *   whether saving it adds an activity (with a new id), e.g. a copy of another one
  */
final class ActivityEditor(
    app: App,
    root: Frame,
    activity: Option[Activity],
    isNew: Boolean,
    onSaved: () => Unit
)(using ExecutionContext) {
  import ActivityEditor.*

  private val i18n = I18n.current

  private val dialog = Dialog(root, 860, 620).keepOpenOnClickOutside()
  private val panel  = dialog.panel
  dialog.title(if isNew then i18n.newActivity else i18n.editActivity)

  /** The tags of the activity, chosen in the form. */
  private var tags = activity.fold(Vector.empty[String])(_.tags)

  /** A label on the left, and what is right of it (its field). */
  private def field(label: String, above: Region, gap: Double = 14): Frame = {
    val row = Frame(panel)
      .setPoint(Point.TopLeft, above, Point.BottomLeft, 0, gap)
      .setPoint(Point.TopRight, above, Point.BottomRight, 0, gap)
      .setHeight(38)
    panel
      .createFontString(label, colour = Theme.muted)
      .setPoint(Point.Left, row, Point.Left, -labelWidth, 0)
    row
  }

  /** The top of the fields, under the title. */
  private val top = Frame(panel)
    .setPoint(Point.TopLeft, panel, Point.TopLeft, 24 + labelWidth, 50)
    .setPoint(Point.TopRight, panel, Point.TopRight, -24, 50)
    .setHeight(1)

  // --- Name ---

  private val nameRow = field(i18n.name, top)
  private val nameBox = EditBox(nameRow, activity.fold("")(_.name), i18n.namePlaceholder, 100)
    .setAllPoints()

  // --- Category and sub-category ---

  private val categoryRow = field(i18n.category, nameRow)
  private val categories = Dropdown[String](categoryRow)
    .setPoint(Point.TopLeft, categoryRow, Point.TopLeft)
    .setPoint(Point.BottomRight, categoryRow, Point.BottomRight, -150, 0)
  categories.setScript(categories.OnValueChanged)(_ => showSubCategories(None))
  newButton(categoryRow, i18n.createNew)(() =>
    Prompts.newCategory(app, root)(name => showCategories(Some(name)))
  )

  private val subCategoryRow = field(i18n.subCategory, categoryRow)
  private val subCategories = Dropdown[Option[String]](subCategoryRow, _.getOrElse(i18n.none))
    .setPoint(Point.TopLeft, subCategoryRow, Point.TopLeft)
    .setPoint(Point.BottomRight, subCategoryRow, Point.BottomRight, -150, 0)
  private val newSubCategory = newButton(subCategoryRow, i18n.createNew)(() =>
    categories.value.foreach(category =>
      Prompts.newSubCategory(app, root, category)(name => showSubCategories(Some(Some(name))))
    )
  )

  // --- Tags ---

  private val tagsRow = field(i18n.tags, subCategoryRow)
  private val tagChips = Flow(tagsRow, 6, 6)
    .setPoint(Point.TopLeft, tagsRow, Point.TopLeft, 0, 2)
    .setPoint(Point.TopRight, tagsRow, Point.TopRight, 0, 2)
  tagsRow.setScript(Script.OnUpdate)(_ => tagsRow.setHeight(math.max(38, tagChips.height + 4)))

  // --- Image ---

  private val imageRow = field(i18n.image, tagsRow)
  private val imageBox =
    EditBox(imageRow, activity.flatMap(_.image).getOrElse(""), i18n.imagePlaceholder, 1000)
      .setPoint(Point.TopLeft, imageRow, Point.TopLeft)
      .setPoint(Point.BottomRight, imageRow, Point.BottomRight, -250, 0)
  private val chooseImage = Button(imageRow, i18n.chooseImage)
    .setSize(170, 38)
    .setPoint(Point.Left, imageBox, Point.Right, 10, 0)
  chooseImage.setScript(Script.OnClick)(_ =>
    FilesModule.choose(
      i18n.chooseImage,
      i18n.images,
      "png;jpg;jpeg",
      (path, _, _) => if path.nonEmpty then imageBox.setText(path)
    )
  )
  private val preview = imageRow
    .createTexture()
    .setPoint(Point.Left, chooseImage, Point.Right, 10, 0)
    .hide()
  // once the typing stops for a moment (not to download every URL on the way)
  private var previewAt = Option.empty[Double]
  imageBox.setScript(Script.OnTextChanged)(_ => previewAt = Some(Timer.getTime() + 0.6))
  imageRow.setScript(Script.OnUpdate)(_ =>
    if previewAt.exists(_ <= Timer.getTime()) then {
      previewAt = None
      showPreview()
    }
  )

  // --- Description and duration ---

  private val descriptionRow = field(i18n.description, imageRow)
  private val descriptionBox =
    EditBox(
      descriptionRow,
      activity.flatMap(_.description).getOrElse(""),
      i18n.descriptionPlaceholder,
      500
    )
      .setAllPoints()

  private val durationRow = field(i18n.duration, descriptionRow)
  private val durationBox =
    EditBox(durationRow, activity.flatMap(_.duration).fold("")(_.toString), "", 4)
      .setPoint(Point.TopLeft, durationRow, Point.TopLeft)
      .setSize(90, 38)
  durationBox.setScript(Script.OnTextChanged)(text =>
    if !text.forall(_.isDigit) then durationBox.setText(text.filter(_.isDigit))
  )
  durationRow
    .createFontString(i18n.minutes, colour = Theme.muted)
    .setPoint(Point.Left, durationBox, Point.Right, 10, 0)

  // --- Weight and status ---

  private val weightRow = field(i18n.weight, durationRow)
  private val weight = Segmented[Int](weightRow)
    .setPoint(Point.TopLeft, weightRow, Point.TopLeft)
    .setSize(260, 38)
  weight.setOptions(
    Activity.minWeight to Activity.maxWeight,
    Some(activity.fold(Activity.defaultWeight)(_.weight))
  )
  weightRow
    .createFontString(i18n.weightExplanation, Theme.small, Theme.muted)
    .setWordWrap(true)
    .setPoint(Point.Left, weight, Point.Right, 14, 0)
    .setPoint(Point.Right, weightRow, Point.Right)

  private val statusRow = field(i18n.status, weightRow)
  private val active = CheckButton(statusRow, i18n.activeExplanation)
    .setChecked(activity.forall(_.active))
    .setPoint(Point.Left, statusRow, Point.Left)

  // --- Buttons ---

  private val error = panel
    .createFontString(colour = Theme.negative.lighter(0.3))
    .setPoint(Point.BottomLeft, panel, Point.BottomLeft, 24, -30)

  dialog.button(i18n.save, ButtonStyle.Primary)(() => save())
  dialog.button(i18n.cancel)(() => dialog.close())
  nameBox.setScript(Script.OnTextChanged)(_ => error.setText(""))

  showCategories(activity.map(_.category))
  showPreview()
  if activity.isEmpty then nameBox.setFocus()

  // ---

  private def catalog: Catalog = app.catalog

  private def newButton(row: Frame, text: String)(onClick: () => Unit): Button =
    Button(row, text)
      .setSize(140, 38)
      .setPoint(Point.TopRight, row, Point.TopRight)
      .setScript(Script.OnClick)(_ => onClick())

  /** The categories, with this one chosen (or the current one, or the first one). */
  private def showCategories(chosen: Option[String]): Unit = {
    val names   = catalog.categories.map(_.name)
    val current = chosen.orElse(categories.value).filter(names.contains).orElse(names.headOption)
    categories.setOptions(names, current)
    showSubCategories(
      Some(activity.filter(a => current.contains(a.category)).flatMap(_.subCategory))
    )
    showTags()
  }

  /** The sub-categories of the chosen category, with this one chosen (none if not given). */
  private def showSubCategories(chosen: Option[Option[String]]): Unit = {
    val names =
      categories.value.flatMap(catalog.category).fold(Vector.empty[String])(_.subCategories)
    subCategories.setOptions(
      None +: names.map(Some(_)),
      Some(chosen.flatten.filter(names.contains))
    )
    subCategories.setEnabled(names.nonEmpty)
    newSubCategory.setEnabled(categories.value.isDefined)
  }

  private def showTags(): Unit = {
    val chips = catalog.tags.map { tag =>
      val chip = Flow.chip(tagChips, tag, tags.contains(tag), Theme.small)
      chip.setScript(Script.OnClick) { _ =>
        tags = if tags.contains(tag) then tags.filterNot(_ == tag) else tags :+ tag
        showTags()
      }
    }
    val add = Flow.chip(tagChips, i18n.newTag, selected = false, Theme.small)
    add.setTextColours(Theme.muted, Theme.disabledText)
    add.setScript(Script.OnClick)(_ =>
      Prompts.newTag(app, root) { tag =>
        tags :+= tag
        showTags()
      }
    )
    tagChips.setItems(chips :+ add)
  }

  private def showPreview(): Unit = {
    val source = imageBox.text.trim
    preview.hide()
    if source.nonEmpty then
      ActivityImages.get(source).foreach {
        case Some(image) if imageBox.text.trim == source =>
          val scale = previewSize / math.max(image.getWidth(), image.getHeight())
          preview
            .setImage(image)
            .setSize(image.getWidth() * scale, image.getHeight() * scale)
            .show()
        case _ => ()
      }
  }

  private def save(): Unit = {
    val name = nameBox.text.trim
    if name.isEmpty then error.setText(i18n.nameRequired)
    else
      categories.value match {
        case None => error.setText(i18n.categoryRequired)
        case Some(category) =>
          val saved = Activity(
            id = activity.filterNot(_ => isNew).fold(CatalogStore.newId())(_.id),
            name = name,
            category = category,
            subCategory = subCategories.value.flatten,
            // in the catalog's order
            tags = catalog.tags.filter(tags.contains),
            image = Option(imageBox.text.trim).filter(_.nonEmpty),
            description = Option(descriptionBox.text.trim).filter(_.nonEmpty),
            duration = durationBox.text.toIntOption.filter(_ > 0),
            weight = weight.value.getOrElse(Activity.defaultWeight),
            active = active.isChecked
          )
          app.update(Sheet.Activities)(_.withActivity(saved))
          dialog.close()
          onSaved()
      }
  }
}

object ActivityEditor {
  private val labelWidth  = 150.0
  private val previewSize = 60.0
}

/** The dialogs that ask for the name of a new category, sub-category or tag (and save it). */
object Prompts {
  private def i18n: I18n = I18n.current

  /** What is wrong with a name, if anything: empty, or already taken (`exists`). */
  def check(name: String, exists: String => Boolean): Option[String] = {
    val cleaned = Text.cleanName(name)
    if cleaned.isEmpty then Some(i18n.nameRequired)
    else if exists(cleaned) then Some(i18n.nameTaken)
    else None
  }

  def newCategory(app: App, root: Frame)(onAdded: String => Unit): Unit =
    Dialog.prompt(root, i18n.newCategory, "", i18n.add, i18n.cancel)(
      check(_, app.catalog.findCategory(_).isDefined)
    ) { name =>
      val cleaned = Text.cleanName(name)
      app.update(Sheet.Categories)(_.withCategory(cleaned))
      onAdded(cleaned)
    }

  def newSubCategory(app: App, root: Frame, category: String)(onAdded: String => Unit): Unit =
    Dialog.prompt(root, i18n.newSubCategoryOf(category), "", i18n.add, i18n.cancel)(
      check(_, app.catalog.findSubCategory(category, _).isDefined)
    ) { name =>
      val cleaned = Text.cleanName(name)
      app.update(Sheet.Categories)(_.withSubCategory(category, cleaned))
      onAdded(cleaned)
    }

  def newTag(app: App, root: Frame)(onAdded: String => Unit): Unit =
    Dialog.prompt(root, i18n.newTag, "", i18n.add, i18n.cancel)(
      check(_, app.catalog.findTag(_).isDefined)
    ) { name =>
      val cleaned = Text.cleanName(name)
      app.update(Sheet.Tags)(_.withTag(cleaned))
      onAdded(cleaned)
    }

  /** Asks for a new name (`exists` tells the names taken, except the current one). */
  def rename(root: Frame, title: String, current: String, exists: String => Boolean)(
      onRenamed: String => Unit
  ): Unit =
    Dialog.prompt(root, title, current, i18n.rename, i18n.cancel)(name =>
      if Text.cleanName(name) == current then None else check(name, exists)
    ) { name =>
      val cleaned = Text.cleanName(name)
      if cleaned != current then onRenamed(cleaned)
    }
}
