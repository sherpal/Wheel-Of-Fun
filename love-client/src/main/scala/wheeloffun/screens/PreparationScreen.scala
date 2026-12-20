package wheeloffun.screens

import models.{Catalog, DrawCriteria, SavedWheel, SubCategory, TagMode, Text}
import models.CatalogSheets.Sheet
import wheeloffun.App
import wheeloffun.gui.*
import wheeloffun.ui.{ButtonStyle, Theme}

/** The parents choose what the wheel draws from (see [[DrawCriteria]]): categories, narrowed down
  * to some of their sub-categories, and tags (all of them, or any). Or they take a wheel saved
  * before, and may save these criteria as a wheel. It shows how many activities can be drawn, and
  * only lets the children spin the wheel if there are some: the wheel of these activities, or the
  * wheel of their categories (to choose a category first, when nobody knows what they want to do).
  */
final class PreparationScreen(app: App) extends Screen(app) {
  topLeftButton(i18n.home)(() => app.showHome())
  title(i18n.prepareTheDraw)
  SaveStatusLine(app, frame).setPoint(Point.TopRight, frame, Point.TopRight, -24, 34)

  private val list = ScrollFrame(frame)
    .setPoint(Point.TopLeft, frame, Point.TopLeft, 40, 90)
    .setPoint(Point.BottomRight, frame, Point.BottomRight, -40, -150)
    .setFitsContents(true)

  /** The sections, made again at each change. */
  private var content = Option.empty[Frame]

  // --- Footer ---

  private val footer = Frame(frame)
    .setPoint(Point.TopLeft, frame, Point.BottomLeft, 0, -130)
    .setPoint(Point.BottomRight, frame, Point.BottomRight)
    .setBackdrop(Backdrop(Theme.panel, Some(Theme.border)))

  private val goButton = Button(footer, i18n.letsGo, ButtonStyle.Fun)
    .setSize(300, 80)
    .setPoint(Point.Right, footer, Point.Right, -40, 0)
  goButton.fontString.setFontSize(Theme.title)
  goButton.setScript(Script.OnClick)(_ => app.showWheel())

  // left of it, one above the other
  private val saveButton       = Button(footer, i18n.saveAsWheel)
  private val categoriesButton = Button(footer, i18n.categoryWheel)
  private val buttonsWidth =
    math.max(saveButton.fontString.stringWidth, categoriesButton.fontString.stringWidth) + 36
  saveButton
    .setSize(buttonsWidth, 36)
    .setPoint(Point.TopRight, goButton, Point.TopLeft, -24, 0)
    .setScript(Script.OnClick)(_ => saveWheel())
  categoriesButton
    .setSize(buttonsWidth, 36)
    .setPoint(Point.BottomRight, goButton, Point.BottomLeft, -24, 0)
    .setScript(Script.OnClick)(_ => app.showWheel(WheelKind.Categories))

  private val count = footer
    .createFontString(size = Theme.large)
    .setPoint(Point.TopLeft, footer, Point.TopLeft, 40, 26)
  private val names = footer
    .createFontString(size = Theme.small, colour = Theme.muted)
    .setWordWrap(true)
    .setPoint(Point.TopLeft, count, Point.BottomLeft, 0, 10)
    .setPoint(Point.TopRight, saveButton, Point.TopLeft, -30, 0)
    .setHeight(40)
    .setJustifyV(JustifyV.Top)

  render()

  private def catalog: Catalog       = app.catalog
  private def criteria: DrawCriteria = app.criteria

  private def change(criteria: DrawCriteria): Unit = {
    app.criteria = criteria
    render()
  }

  private def render(): Unit = {
    content.foreach(_.remove())
    val sections = Frame(list.scrollChild)
      .setPoint(Point.TopLeft, list.scrollChild, Point.TopLeft)
      .setPoint(Point.TopRight, list.scrollChild, Point.TopRight, -14, 0)
      .setHeight(1)
    content = Some(sections)

    var last: Region = sections

    /** A heading, under the previous section. */
    def heading(text: String): FontString = {
      val gap = if last eq sections then 0 else 26
      val h = sections
        .createFontString(text, Theme.large)
        .setPoint(Point.TopLeft, last, Point.BottomLeft, 0, gap)
      last = h
      h
    }

    /** Chips under the previous section (`indent` from its left). */
    def chips(items: Seq[(String, Boolean, () => Unit)], indent: Double = 0): Flow = {
      val flow = Flow(sections)
        .setPoint(Point.TopLeft, last, Point.BottomLeft, indent, 12)
        .setPoint(Point.TopRight, sections, Point.TopRight)
      flow.setItems(items.map { (text, selected, onClick) =>
        Flow.chip(flow, text, selected).setScript(Script.OnClick)(_ => onClick())
      })
      // back to the left edge for the next sections
      last = Frame(sections)
        .setPoint(Point.TopLeft, flow, Point.BottomLeft, -indent, 0)
        .setSize(1, 1)
      flow
    }

    // --- Saved wheels ---
    if catalog.wheels.nonEmpty then {
      heading(i18n.savedWheels)
      chips(catalog.wheels.map { wheel =>
        (wheel.name, wheel.criteria == criteria, () => change(wheel.criteria))
      })
      for wheel <- catalog.wheels.find(_.criteria == criteria) do {
        val remove = Button(sections, i18n.deleteWheel(wheel.name), ButtonStyle.Danger)
        remove
          .setSize(remove.fontString.stringWidth + 30, 32)
          .setPoint(Point.TopLeft, last, Point.BottomLeft, 0, 10)
          .setScript(Script.OnClick)(_ => removeWheel(wheel))
        last = remove
      }
    }

    // --- Categories, and their sub-categories ---
    heading(i18n.categories)
    chips(
      (
        i18n.allCategories,
        criteria.categories.isEmpty && criteria.subCategories.isEmpty,
        () => change(criteria.copy(categories = Set.empty, subCategories = Set.empty))
      ) +: catalog.categories.map(c =>
        (c.name, criteria.hasCategory(c.name), () => change(criteria.toggleCategory(c.name)))
      )
    )
    for
      category <- catalog.categories
      if criteria.hasCategory(category.name) && category.subCategories.nonEmpty
    do {
      val label = sections
        .createFontString(i18n.onlySubCategories(category.name), colour = Theme.muted)
        .setPoint(Point.TopLeft, last, Point.BottomLeft, 24, 16)
      last = Frame(sections).setPoint(Point.TopLeft, label, Point.BottomLeft, -24, 0).setSize(1, 1)
      chips(
        category.subCategories.map { sub =>
          val subCategory = SubCategory(category.name, sub)
          (
            sub,
            criteria.subCategories.contains(subCategory),
            () => change(criteria.toggleSubCategory(subCategory))
          )
        },
        indent = 24
      )
    }

    // --- Tags ---
    if catalog.tags.nonEmpty then {
      heading(i18n.tags)
      chips(
        catalog.tags.map(tag =>
          (tag, criteria.tags.contains(tag), () => change(criteria.toggleTag(tag)))
        )
      )
      if criteria.tags.size > 1 then {
        val mode = Segmented[TagMode](sections, tagModeName)
          .setSize(560, 38)
          .setPoint(Point.TopLeft, last, Point.BottomLeft, 0, 14)
        mode.setOptions(TagMode.values.toSeq, Some(criteria.tagMode))
        mode.setScript(mode.OnValueChanged)(tagMode => change(criteria.copy(tagMode = tagMode)))
        last = mode
      }
    }

    // --- Eligible activities ---
    val eligible = criteria.eligible(catalog.activities)
    count.setText(i18n.eligibleActivities(eligible.size))
    names.setText(
      if eligible.isEmpty then i18n.noEligibleActivity
      else Catalog.sorted(eligible)(_.name).map(_.name).mkString(", ")
    )
    names.setColour(if eligible.isEmpty then Theme.negative.lighter(0.3) else Theme.muted)
    goButton.setEnabled(eligible.nonEmpty)
    categoriesButton.setEnabled(eligible.nonEmpty)
    saveButton.setEnabled(!criteria.isEverything && !catalog.wheels.exists(_.criteria == criteria))
  }

  private def tagModeName(mode: TagMode): String = mode match {
    case TagMode.All => i18n.allTags
    case TagMode.Any => i18n.anyTag
  }

  private def saveWheel(): Unit =
    Dialog.prompt(frame.gui.root, i18n.saveAsWheel, "", i18n.save, i18n.cancel)(name =>
      if Text.cleanName(name).isEmpty then Some(i18n.nameRequired) else None
    ) { name =>
      // (a wheel of the same name is replaced)
      app.update(Sheet.Wheels)(_.withWheel(SavedWheel(name.trim, criteria)))
      render()
    }

  private def removeWheel(wheel: SavedWheel): Unit =
    Dialog.confirm(
      frame.gui.root,
      i18n.deleteWheelTitle,
      i18n.confirmDeleteWheel(wheel.name),
      i18n.delete,
      i18n.cancel
    ) { () =>
      app.update(Sheet.Wheels)(_.withoutWheel(wheel.name))
      render()
    }
}
