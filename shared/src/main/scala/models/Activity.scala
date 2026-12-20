package models

/** An activity that the wheel can draw.
  *
  * It refers to its category, sub-category and tags by their names (see [[Catalog]], which renames
  * them everywhere).
  *
  * @param id
  *   given when it is created, never shown (the spreadsheet's rows may move)
  * @param image
  *   the URL of an image, or the path of an image file on the computer
  * @param duration
  *   about how long it lasts, in minutes
  * @param weight
  *   how likely it is to be drawn, compared to the others (from [[Activity.minWeight]] to
  *   [[Activity.maxWeight]]): its probability is its weight divided by the sum of the weights of
  *   the activities that can be drawn
  * @param active
  *   the inactive ones are never drawn
  */
final case class Activity(
    id: String,
    name: String,
    category: String,
    subCategory: Option[String] = None,
    tags: Vector[String] = Vector.empty,
    image: Option[String] = None,
    description: Option[String] = None,
    duration: Option[Int] = None,
    weight: Int = Activity.defaultWeight,
    active: Boolean = true
) extends Drawable {
  def hasTag(tag: String): Boolean = tags.contains(tag)

  /** Whether the search (see [[Text.matches]]) finds it, by its name, classification or
    * description.
    */
  def matches(query: String): Boolean =
    Text.matches(
      (Seq(name, category) ++ subCategory ++ tags ++ description).mkString(" "),
      query
    )
}

object Activity {
  val minWeight     = 1
  val maxWeight     = 5
  val defaultWeight = 1

  def clampWeight(weight: Int): Int = math.max(minWeight, math.min(maxWeight, weight))
}

/** A category of activities ("Jeux de société", "Bricolage", ...), and its sub-categories
  * ("Stratégie", "Coopération", ...), sorted by name.
  */
final case class Category(name: String, subCategories: Vector[String] = Vector.empty) {
  def hasSubCategory(subCategory: String): Boolean = subCategories.contains(subCategory)
}

/** A sub-category, with its category. */
final case class SubCategory(category: String, name: String)

/** A wheel that the parents saved, to draw among the same activities another time ("Jeux avec
  * maman", "Jour de pluie", ...).
  */
final case class SavedWheel(name: String, criteria: DrawCriteria)
