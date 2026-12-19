package models

/** Everything the parents keep: the activities, their classification (categories with their
  * sub-categories, and tags), and the saved wheels.
  *
  * Categories, sub-categories and tags are known by their names, which are unique (whatever their
  * case and accents, see [[Text.sameName]]): renaming or removing one changes the activities and
  * the wheels that use it. The lists are sorted by name, except the activities, kept in the order
  * they were added.
  */
final case class Catalog(
    activities: Vector[Activity] = Vector.empty,
    categories: Vector[Category] = Vector.empty,
    tags: Vector[String] = Vector.empty,
    wheels: Vector[SavedWheel] = Vector.empty
) {

  // --- Lookups ---

  def activity(id: String): Option[Activity] = activities.find(_.id == id)

  def category(name: String): Option[Category] = categories.find(_.name == name)

  /** The category of that name (whatever its case and accents), as it is written. */
  def findCategory(name: String): Option[Category] =
    categories.find(c => Text.sameName(c.name, name))

  def findSubCategory(category: String, name: String): Option[String] =
    this.category(category).flatMap(_.subCategories.find(Text.sameName(_, name)))

  def findTag(name: String): Option[String] = tags.find(Text.sameName(_, name))

  def findWheel(name: String): Option[SavedWheel] = wheels.find(w => Text.sameName(w.name, name))

  def activitiesIn(category: String): Vector[Activity] = activities.filter(_.category == category)

  def activitiesIn(subCategory: SubCategory): Vector[Activity] =
    activities.filter(a =>
      a.category == subCategory.category && a.subCategory.contains(subCategory.name)
    )

  def activitiesWith(tag: String): Vector[Activity] = activities.filter(_.hasTag(tag))

  // --- Activities ---

  /** Adds the activity, or replaces the one with its id (with its classification, if new). */
  def withActivity(activity: Activity): Catalog = {
    val withClassification = activity.tags.foldLeft(
      activity.subCategory.foldLeft(withCategory(activity.category))(
        _.withSubCategory(activity.category, _)
      )
    )(_.withTag(_))
    val index = activities.indexWhere(_.id == activity.id)
    withClassification.copy(activities =
      if index < 0 then activities :+ activity else activities.updated(index, activity)
    )
  }

  def withoutActivity(id: String): Catalog = copy(activities = activities.filterNot(_.id == id))

  // --- Categories ---

  /** Adds the category, unless there is one of that name. */
  def withCategory(name: String): Catalog =
    if findCategory(name).isDefined then this
    else copy(categories = Catalog.sorted(categories :+ Category(name))(_.name))

  def renameCategory(name: String, newName: String): Catalog =
    copy(
      categories = Catalog.sorted(
        categories.map(c => if c.name == name then c.copy(name = newName) else c)
      )(_.name),
      activities =
        activities.map(a => if a.category == name then a.copy(category = newName) else a),
      wheels = wheels.map(w =>
        w.copy(criteria =
          w.criteria.copy(
            categories = w.criteria.categories.map(c => if c == name then newName else c),
            subCategories = w.criteria.subCategories.map(s =>
              if s.category == name then s.copy(category = newName) else s
            )
          )
        )
      )
    )

  /** Only for a category without activities (the wheels forget it). */
  def withoutCategory(name: String): Catalog = {
    require(activitiesIn(name).isEmpty, s"The category $name has activities")
    copy(
      categories = categories.filterNot(_.name == name),
      wheels = wheels.map(w =>
        w.copy(criteria =
          w.criteria.copy(
            categories = w.criteria.categories - name,
            subCategories = w.criteria.subCategories.filterNot(_.category == name)
          )
        )
      )
    )
  }

  // --- Sub-categories ---

  /** Adds the sub-category to the category (which must exist), unless it has one of that name. */
  def withSubCategory(category: String, name: String): Catalog =
    if findSubCategory(category, name).isDefined then this
    else
      updateCategory(category)(c =>
        c.copy(subCategories = Catalog.sorted(c.subCategories :+ name)(identity))
      )

  def renameSubCategory(subCategory: SubCategory, newName: String): Catalog = {
    val SubCategory(category, name) = subCategory
    updateCategory(category)(c =>
      c.copy(subCategories =
        Catalog.sorted(c.subCategories.map(s => if s == name then newName else s))(identity)
      )
    ).copy(
      activities = activities.map(a =>
        if a.category == category && a.subCategory.contains(name) then
          a.copy(subCategory = Some(newName))
        else a
      ),
      wheels = wheels.map(w =>
        w.copy(criteria =
          w.criteria.copy(subCategories =
            w.criteria.subCategories.map(s =>
              if s == subCategory then s.copy(name = newName) else s
            )
          )
        )
      )
    )
  }

  /** Its activities stay in its category, without sub-category. */
  def withoutSubCategory(subCategory: SubCategory): Catalog = {
    val SubCategory(category, name) = subCategory
    updateCategory(category)(c => c.copy(subCategories = c.subCategories.filterNot(_ == name)))
      .copy(
        activities = activities.map(a =>
          if a.category == category && a.subCategory.contains(name) then a.copy(subCategory = None)
          else a
        ),
        wheels = wheels.map(w =>
          w.copy(criteria = w.criteria.copy(subCategories = w.criteria.subCategories - subCategory))
        )
      )
  }

  private def updateCategory(name: String)(update: Category => Category): Catalog =
    copy(categories = categories.map(c => if c.name == name then update(c) else c))

  // --- Tags ---

  /** Adds the tag, unless there is one of that name. */
  def withTag(name: String): Catalog =
    if findTag(name).isDefined then this else copy(tags = Catalog.sorted(tags :+ name)(identity))

  def renameTag(name: String, newName: String): Catalog =
    copy(
      tags = Catalog.sorted(tags.map(t => if t == name then newName else t))(identity),
      activities =
        activities.map(a => a.copy(tags = a.tags.map(t => if t == name then newName else t))),
      wheels = wheels.map(w =>
        w.copy(criteria =
          w.criteria.copy(tags = w.criteria.tags.map(t => if t == name then newName else t))
        )
      )
    )

  /** The activities and the wheels lose it. */
  def withoutTag(name: String): Catalog =
    copy(
      tags = tags.filterNot(_ == name),
      activities = activities.map(a => a.copy(tags = a.tags.filterNot(_ == name))),
      wheels = wheels.map(w => w.copy(criteria = w.criteria.copy(tags = w.criteria.tags - name)))
    )

  // --- Saved wheels ---

  /** Adds the wheel, or replaces the one of that name. */
  def withWheel(wheel: SavedWheel): Catalog =
    copy(wheels =
      Catalog.sorted(wheels.filterNot(w => Text.sameName(w.name, wheel.name)) :+ wheel)(_.name)
    )

  def withoutWheel(name: String): Catalog = copy(wheels = wheels.filterNot(_.name == name))
}

object Catalog {

  /** What a new spreadsheet starts with: the examples of the app's specification. */
  val example: Catalog = {
    val classified = Catalog(
      categories = sorted(
        Vector(
          Category("Jeux de société", Vector("Coopération", "Stratégie")),
          Category("Bricolage", Vector("Dessin", "Peinture")),
          Category("Sorties", Vector("Balades")),
          Category("Construction"),
          Category("Cuisine"),
          Category("Films"),
          Category("Sport")
        )
      )(_.name),
      tags = sorted(
        Vector(
          "Avec maman",
          "Avec papa",
          "En famille",
          "Entre frères",
          "Intérieur",
          "Extérieur",
          "Jour de pluie"
        )
      )(identity)
    )
    val games = Seq(
      ("Dobble", 1),
      ("Dixit", 1),
      ("Labyrinthe", 1),
      ("Carcassonne", 1),
      ("Les Aventuriers du Rail", 3)
    )
    games.zipWithIndex.foldLeft(classified) { case (catalog, ((name, weight), i)) =>
      catalog.withActivity(
        Activity(
          id = s"exemple-${i + 1}",
          name = name,
          category = "Jeux de société",
          tags = Vector("En famille", "Intérieur"),
          weight = weight
        )
      )
    }
  }

  /** By name, whatever the case and accents. */
  def sorted[A](items: Vector[A])(name: A => String): Vector[A] =
    items.sortBy(a => Text.sortKey(name(a)))
}
