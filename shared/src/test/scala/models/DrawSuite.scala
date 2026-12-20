package models

class DrawSuite extends munit.FunSuite {

  private def activity(
      name: String,
      category: String = "Jeux de société",
      subCategory: Option[String] = None,
      tags: Vector[String] = Vector.empty,
      weight: Int = 1,
      active: Boolean = true
  ) = Activity(name, name, category, subCategory, tags, weight = weight, active = active)

  private val dobble = activity("Dobble", tags = Vector("En famille", "Intérieur"))
  private val carcassonne =
    activity("Carcassonne", subCategory = Some("Stratégie"), tags = Vector("Avec maman"))
  private val peinture =
    activity("Peinture", "Bricolage", Some("Peinture"), Vector("Avec papa", "Intérieur"))
  private val balade =
    activity("Balade en forêt", "Sorties", tags = Vector("En famille", "Extérieur"))
  private val inactive   = activity("Uno", active = false)
  private val activities = Vector(dobble, carcassonne, peinture, balade, inactive)

  test("Without criteria, all the active activities are eligible") {
    assertEquals(DrawCriteria().eligible(activities), Vector(dobble, carcassonne, peinture, balade))
  }

  test("Several categories combine with OR") {
    val criteria = DrawCriteria().toggleCategory("Jeux de société").toggleCategory("Bricolage")
    assertEquals(criteria.eligible(activities), Vector(dobble, carcassonne, peinture))
  }

  test("A sub-category narrows its category down, not the others") {
    val criteria = DrawCriteria()
      .toggleCategory("Bricolage")
      .toggleSubCategory(SubCategory("Jeux de société", "Stratégie"))
    assert(criteria.hasCategory("Jeux de société"))
    assertEquals(criteria.eligible(activities), Vector(carcassonne, peinture))
  }

  test("Unselecting a category unselects its sub-categories") {
    val criteria = DrawCriteria()
      .toggleSubCategory(SubCategory("Jeux de société", "Stratégie"))
      .toggleCategory("Jeux de société")
    assert(criteria.isEverything)
  }

  test("Categories and tags combine with AND") {
    val criteria = DrawCriteria().toggleCategory("Jeux de société").toggleTag("Avec maman")
    assertEquals(criteria.eligible(activities), Vector(carcassonne))
  }

  test("Tags combine with AND or OR") {
    val both = DrawCriteria().toggleTag("En famille").toggleTag("Intérieur")
    assertEquals(both.eligible(activities), Vector(dobble))
    assertEquals(
      both.copy(tagMode = TagMode.Any).eligible(activities),
      Vector(dobble, peinture, balade)
    )
  }

  test("The probability of an activity is its weight divided by the sum of the weights") {
    val games = Vector("Dobble", "Dixit", "Labyrinthe", "Carcassonne").map(activity(_)) :+
      activity("Les Aventuriers du Rail", weight = 3)
    val probabilities =
      Draw.probabilities(games).map((a, p) => a.name -> math.round(p * 1000) / 10.0)
    assertEquals(
      probabilities,
      Vector(
        "Dobble"                  -> 14.3,
        "Dixit"                   -> 14.3,
        "Labyrinthe"              -> 14.3,
        "Carcassonne"             -> 14.3,
        "Les Aventuriers du Rail" -> 42.9
      )
    )
  }

  test("The segments cover the turn, as big as the probabilities") {
    val heavy    = activity("Heavy", weight = 3)
    val segments = Draw.segments(Vector(dobble, heavy))
    assertEquals(segments.map(s => (s.start, s.end)), Vector((0.0, 0.25), (0.25, 1.0)))
    assertEquals(Draw.pick(Vector(dobble, heavy), 0.1), Some(dobble))
    assertEquals(Draw.pick(Vector(dobble, heavy), 0.25), Some(heavy))
    assertEquals(Draw.pick(Vector(dobble, heavy), 0.999), Some(heavy))
    assertEquals(Draw.pick(Vector.empty, 0.5), None)
  }

  private val catalog = activities.foldLeft(Catalog())(_.withActivity(_)).withCategory("Cuisine")

  test("The wheel of the categories has the categories with activities to draw") {
    assertEquals(
      DrawCriteria().eligibleCategories(catalog),
      Vector("Bricolage", "Jeux de société", "Sorties")
    )
    assertEquals(
      DrawCriteria().toggleTag("Intérieur").eligibleCategories(catalog),
      Vector("Bricolage", "Jeux de société")
    )
    val categories = Vector("Bricolage", "Sorties").map(CategoryChoice(_))
    assertEquals(Draw.probabilities(categories).map(_._2), Vector(0.5, 0.5))
  }

  test("The criteria narrowed down to a category keep its sub-categories and the tags") {
    val criteria = DrawCriteria()
      .toggleCategory("Bricolage")
      .toggleSubCategory(SubCategory("Jeux de société", "Stratégie"))
      .toggleTag("Avec maman")
    assertEquals(
      criteria.narrowedTo("Jeux de société"),
      DrawCriteria(
        Set("Jeux de société"),
        Set(SubCategory("Jeux de société", "Stratégie")),
        Set("Avec maman")
      )
    )
    assertEquals(criteria.narrowedTo("Jeux de société").eligible(activities), Vector(carcassonne))
    assertEquals(DrawCriteria().narrowedTo("Sorties").eligible(activities), Vector(balade))
  }
}
