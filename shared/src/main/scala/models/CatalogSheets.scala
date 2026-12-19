package models

/** The [[Catalog]] as the sheets of a spreadsheet (one per list, with a header row), which the
  * parents may also read and edit themselves: the classification is written with names (the tags of
  * an activity separated by commas), its status as "Active" or "Inactive", ...
  *
  * Reading is forgiving: the names are matched whatever their case and accents, the categories,
  * sub-categories and tags used by an activity but missing from their sheets are added, a weight
  * that is not a number is the default one, and an activity without id is given one (see
  * [[CatalogSheets.read]], which then says that the catalog should be written again).
  */
object CatalogSheets {

  /** Rows of cells, as in the Google Sheets API. */
  type Rows = List[List[String]]

  enum Sheet(val title: String, val header: List[String]) {
    case Activities
        extends Sheet(
          "Activités",
          List(
            "Id",
            "Nom",
            "Catégorie",
            "Sous-catégorie",
            "Tags",
            "Image",
            "Description",
            "Durée (min)",
            "Pondération",
            "Statut"
          )
        )
    case Categories extends Sheet("Catégories", List("Catégorie", "Sous-catégories"))
    case Tags extends Sheet("Tags", List("Tag"))
    case Wheels extends Sheet("Roues", List("Nom", "Catégories", "Tags", "Tags combinés avec"))

    def columns: Int = header.size
  }

  private val separator   = ", "
  private val subCategory = " > "
  private val active      = "Active"
  private val inactive    = "Inactive"

  /** In the wheels' sheet: [[TagMode.All]] and [[TagMode.Any]]. */
  private val and = "ET"
  private val or  = "OU"

  // --- Writing ---

  /** The rows of the sheet, with its header. */
  def rows(catalog: Catalog, sheet: Sheet): Rows =
    sheet.header :: (sheet match {
      case Sheet.Activities => catalog.activities.toList.map(activityRow)
      case Sheet.Categories =>
        catalog.categories.toList.map(c => List(c.name, c.subCategories.mkString(separator)))
      case Sheet.Tags => catalog.tags.toList.map(List(_))
      case Sheet.Wheels => catalog.wheels.toList.map(wheelRow)
    })

  private def activityRow(a: Activity): List[String] =
    List(
      a.id,
      a.name,
      a.category,
      a.subCategory.getOrElse(""),
      a.tags.mkString(separator),
      a.image.getOrElse(""),
      a.description.getOrElse(""),
      a.duration.fold("")(_.toString),
      a.weight.toString,
      if a.active then active else inactive
    )

  private def wheelRow(w: SavedWheel): List[String] = {
    val criteria = w.criteria
    // a category narrowed down to sub-categories is only written with them
    val whole = criteria.categories.filterNot(c => criteria.subCategories.exists(_.category == c))
    val classification =
      whole.toList.sortBy(Text.sortKey) ++
        criteria.subCategories.toList
          .map(s => s"${s.category}$subCategory${s.name}")
          .sortBy(Text.sortKey)
    List(
      w.name,
      classification.mkString(separator),
      criteria.tags.toList.sortBy(Text.sortKey).mkString(separator),
      if criteria.tagMode == TagMode.All then and else or
    )
  }

  // --- Reading ---

  /** The catalog in the rows of the sheets (with their headers), and whether it should be written
    * again (it was completed: missing ids, or classification).
    *
    * @param newId
    *   gives the id of an activity without one
    */
  def read(sheets: Sheet => Rows, newId: () => String): (Catalog, Boolean) = {
    def body(sheet: Sheet): List[List[String]] =
      sheets(sheet).drop(1).map(_.map(_.trim)).filter(_.exists(_.nonEmpty))

    def cell(row: List[String], column: Int): String = row.lift(column).getOrElse("")

    def list(value: String): List[String] =
      value.split(',').toList.map(Text.cleanName).filter(_.nonEmpty)

    var completed = false

    val classified = body(Sheet.Categories).foldLeft(Catalog()) { (catalog, row) =>
      val name = Text.cleanName(cell(row, 0))
      if name.isEmpty then catalog
      else {
        val withCategory = catalog.withCategory(name)
        val category     = withCategory.findCategory(name).get.name
        list(cell(row, 1)).foldLeft(withCategory)(_.withSubCategory(category, _))
      }
    }
    val tagged = body(Sheet.Tags).foldLeft(classified)((catalog, row) =>
      Option(Text.cleanName(cell(row, 0))).filter(_.nonEmpty).fold(catalog)(catalog.withTag)
    )

    /** The name as it is in the catalog, adding it if it is not. */
    def known(
        catalog: Catalog,
        name: String,
        find: Catalog => Option[String],
        add: Catalog => Catalog
    ) =
      find(catalog) match {
        case Some(existing) => (catalog, existing)
        case None =>
          completed = true
          val added = add(catalog)
          (added, find(added).get)
      }

    val withActivities = body(Sheet.Activities).foldLeft(tagged) { (catalog, row) =>
      val name         = cell(row, 1)
      val categoryName = Text.cleanName(cell(row, 2))
      if name.isEmpty || categoryName.isEmpty then catalog
      else {
        val (c1, category) = known(
          catalog,
          categoryName,
          _.findCategory(categoryName).map(_.name),
          _.withCategory(categoryName)
        )
        val subCategoryName = Text.cleanName(cell(row, 3))
        val (c2, subCategory) =
          if subCategoryName.isEmpty then (c1, None)
          else {
            val (c, found) =
              known(
                c1,
                subCategoryName,
                _.findSubCategory(category, subCategoryName),
                _.withSubCategory(category, subCategoryName)
              )
            (c, Some(found))
          }
        val (c3, tags) = list(cell(row, 4)).foldLeft((c2, Vector.empty[String])) {
          case ((c, found), tag) =>
            val (withTag, existing) = known(c, tag, _.findTag(tag), _.withTag(tag))
            (withTag, if found.contains(existing) then found else found :+ existing)
        }
        val id = Option(cell(row, 0))
          .filter(_.nonEmpty)
          .filterNot(id => c3.activity(id).isDefined)
          .getOrElse {
            completed = true
            newId()
          }
        val activity = Activity(
          id = id,
          name = name,
          category = category,
          subCategory = subCategory,
          tags = tags,
          image = Option(cell(row, 5)).filter(_.nonEmpty),
          description = Option(cell(row, 6)).filter(_.nonEmpty),
          duration = cell(row, 7).toIntOption.filter(_ > 0),
          weight = cell(row, 8).toIntOption.fold(Activity.defaultWeight)(Activity.clampWeight),
          active = !Text.normalize(cell(row, 9)).startsWith("inacti")
        )
        c3.copy(activities = c3.activities :+ activity)
      }
    }

    val withWheels = body(Sheet.Wheels).foldLeft(withActivities) { (catalog, row) =>
      val name = cell(row, 0)
      if name.isEmpty then catalog
      else {
        // (the names unknown here are left out)
        val classification = cell(row, 1).split(',').toList.map(_.trim).filter(_.nonEmpty)
        val categories = classification
          .filterNot(_.contains(subCategory.trim))
          .flatMap(catalog.findCategory(_).map(_.name))
        val subCategories = classification.filter(_.contains(subCategory.trim)).flatMap { entry =>
          val at = entry.indexOf(subCategory.trim)
          for
            category <- catalog.findCategory(entry.substring(0, at).trim)
            sub      <- catalog.findSubCategory(category.name, entry.substring(at + 1).trim)
          yield SubCategory(category.name, sub)
        }
        val tags = list(cell(row, 2)).flatMap(catalog.findTag)
        val mode = if Text.sameName(cell(row, 3), or) then TagMode.Any else TagMode.All
        catalog.withWheel(
          SavedWheel(
            name,
            DrawCriteria(
              (categories ++ subCategories.map(_.category)).toSet,
              subCategories.toSet,
              tags.toSet,
              mode
            )
          )
        )
      }
    }

    (withWheels, completed)
  }
}
