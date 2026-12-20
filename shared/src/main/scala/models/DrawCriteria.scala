package models

/** How the selected tags combine. */
enum TagMode {

  /** The activities have all the selected tags (e.g. "en famille" AND "intérieur"). */
  case All

  /** The activities have at least one of them. */
  case Any
}

/** Which active activities the wheel draws from, as chosen by the parents.
  *
  * The categories combine with OR (board games OR crafts); a selected category is narrowed down to
  * its selected sub-categories, if any (board games of strategy OR crafts). The tags combine with
  * the classification with AND (board games AND "avec maman"), and with each other after `tagMode`.
  * Without any category nor sub-category, all the categories are in; without tags, the tags do not
  * matter.
  */
final case class DrawCriteria(
    categories: Set[String] = Set.empty,
    subCategories: Set[SubCategory] = Set.empty,
    tags: Set[String] = Set.empty,
    tagMode: TagMode = TagMode.All
) {

  /** Whether it is all the active activities. */
  def isEverything: Boolean = categories.isEmpty && subCategories.isEmpty && tags.isEmpty

  /** Whether the category is selected (itself, or some of its sub-categories). */
  def hasCategory(category: String): Boolean =
    categories.contains(category) || subCategories.exists(_.category == category)

  /** Selects the whole category, or unselects it with its sub-categories. */
  def toggleCategory(category: String): DrawCriteria =
    if hasCategory(category) then
      copy(
        categories = categories - category,
        subCategories = subCategories.filterNot(_.category == category)
      )
    else copy(categories = categories + category)

  /** (Selecting a sub-category selects its category too.) */
  def toggleSubCategory(subCategory: SubCategory): DrawCriteria =
    if subCategories.contains(subCategory) then copy(subCategories = subCategories - subCategory)
    else
      copy(
        categories = categories + subCategory.category,
        subCategories = subCategories + subCategory
      )

  def toggleTag(tag: String): DrawCriteria =
    if tags.contains(tag) then copy(tags = tags - tag) else copy(tags = tags + tag)

  def accepts(activity: Activity): Boolean =
    activity.active && acceptsClassification(activity) && acceptsTags(activity)

  private def acceptsClassification(activity: Activity): Boolean =
    if categories.isEmpty && subCategories.isEmpty then true
    else {
      val selectedSubCategories = subCategories.filter(_.category == activity.category)
      if selectedSubCategories.nonEmpty then
        activity.subCategory.exists(name =>
          selectedSubCategories.contains(SubCategory(activity.category, name))
        )
      else categories.contains(activity.category)
    }

  private def acceptsTags(activity: Activity): Boolean =
    tags.isEmpty || (tagMode match {
      case TagMode.All => tags.forall(activity.hasTag)
      case TagMode.Any => tags.exists(activity.hasTag)
    })

  /** The activities that the wheel can draw. */
  def eligible(activities: Seq[Activity]): Vector[Activity] = activities.filter(accepts).toVector

  /** The categories that have activities to draw, in the catalog's order (for the wheel of the
    * categories).
    */
  def eligibleCategories(catalog: Catalog): Vector[String] = {
    val withActivities = eligible(catalog.activities).map(_.category).toSet
    catalog.categories.map(_.name).filter(withActivities.contains)
  }

  /** Only the activities of this category, of the ones these criteria accept (e.g. once the wheel
    * of the categories chose it).
    */
  def narrowedTo(category: String): DrawCriteria =
    copy(
      categories = Set(category),
      subCategories = subCategories.filter(_.category == category)
    )
}
