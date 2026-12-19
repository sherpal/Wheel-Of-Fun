package models

import models.CatalogSheets.Sheet

class CatalogSuite extends munit.FunSuite {

  test("Names are the same whatever their case, accents and spaces") {
    assert(Text.sameName("  Jeux de  Société ", "jeux de societe"))
    assert(!Text.sameName("Dessin", "Peinture"))
    assert(Text.matches("Les Aventuriers du Rail", "aventuriers rail"))
    assert(!Text.matches("Les Aventuriers du Rail", "aventuriers train"))
    assertEquals(Text.cleanName(" Jour,  de > pluie "), "Jour de pluie")
  }

  test("Names are sorted with their accented letters among the others") {
    assertEquals(
      Catalog.sorted(Vector("Sport", "Extérieur", "Écriture", "En famille"))(identity),
      Vector("Écriture", "En famille", "Extérieur", "Sport")
    )
  }

  private val catalog = Catalog.example
    .withActivity(
      Activity(
        "a",
        "Peinture propre",
        "Bricolage",
        Some("Peinture"),
        Vector("Avec papa"),
        Some("https://example.com/peinture.png"),
        Some("Avec des tabliers"),
        Some(45),
        2,
        active = false
      )
    )
    .withWheel(
      SavedWheel(
        "Jour de pluie",
        DrawCriteria()
          .toggleCategory("Jeux de société")
          .toggleSubCategory(SubCategory("Bricolage", "Peinture"))
          .toggleTag("Intérieur")
          .copy(tagMode = TagMode.Any)
      )
    )

  test("Renaming a category renames it in the activities and the wheels") {
    val renamed = catalog.renameCategory("Bricolage", "Activités manuelles")
    assertEquals(renamed.activity("a").map(_.category), Some("Activités manuelles"))
    assertEquals(
      renamed.findWheel("jour de pluie").map(_.criteria.subCategories),
      Some(Set(SubCategory("Activités manuelles", "Peinture")))
    )
    assert(renamed.findCategory("bricolage").isEmpty)
  }

  test("Removing a sub-category or a tag removes it from the activities") {
    val removed =
      catalog.withoutSubCategory(SubCategory("Bricolage", "Peinture")).withoutTag("Avec papa")
    assertEquals(
      removed.activity("a").map(a => (a.subCategory, a.tags)),
      Some((None, Vector.empty))
    )
    assertEquals(removed.findWheel("Jour de pluie").map(_.criteria.subCategories), Some(Set.empty))
  }

  test("The catalog is read back from its sheets") {
    val rows = Sheet.values.map(sheet => sheet -> CatalogSheets.rows(catalog, sheet)).toMap
    val (read, toBeWritten) = CatalogSheets.read(rows, () => fail("No id is missing"))
    assertEquals(read, catalog)
    assert(!toBeWritten)
  }

  test("Sheets edited by hand are completed") {
    val rows: Sheet => CatalogSheets.Rows = {
      case Sheet.Activities =>
        List(
          Sheet.Activities.header,
          List(
            "",
            "Cache-cache",
            "jeux DE societe",
            "",
            "en famille, Nouveau tag",
            "",
            "",
            "",
            "9",
            "inactif"
          ),
          List("x", "Vélo", "Sport", "Route", "", "", "", "30", "abc"),
          List(),
          List("", "", "Sans nom")
        )
      case Sheet.Categories => List(Sheet.Categories.header, List("Jeux de société", "Stratégie"))
      case Sheet.Tags => List(Sheet.Tags.header, List("En famille"))
      case Sheet.Wheels =>
        List(Sheet.Wheels.header, List("Vélo", "sport > ROUTE, Inconnue", "", "OU"))
    }
    val ids             = Iterator.from(1).map(i => s"id$i")
    val (read, changed) = CatalogSheets.read(rows, () => ids.next())
    assert(changed)
    assertEquals(
      read.activities,
      Vector(
        Activity(
          "id1",
          "Cache-cache",
          "Jeux de société",
          tags = Vector("En famille", "Nouveau tag"),
          weight = 5,
          active = false
        ),
        Activity("x", "Vélo", "Sport", Some("Route"), duration = Some(30))
      )
    )
    assertEquals(read.categories.map(_.name), Vector("Jeux de société", "Sport"))
    assertEquals(read.tags, Vector("En famille", "Nouveau tag"))
    assertEquals(
      read.wheels,
      Vector(
        SavedWheel(
          "Vélo",
          DrawCriteria(Set("Sport"), Set(SubCategory("Sport", "Route")), Set(), TagMode.Any)
        )
      )
    )
  }
}
