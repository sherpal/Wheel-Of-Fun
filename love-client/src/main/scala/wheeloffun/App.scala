package wheeloffun

import scala.concurrent.ExecutionContext

import models.{Catalog, DrawCriteria, SubCategory}
import models.CatalogSheets.Sheet
import wheeloffun.google.GoogleSheets
import wheeloffun.gui.Gui
import wheeloffun.love.DroppedFile
import wheeloffun.screens.*
import wheeloffun.storage.{CatalogStore, SaveStatus, SpreadsheetFile}

/** The app: its screens, one at a time, and what they share: the catalog, kept in a Google
  * spreadsheet, and the criteria of the draw.
  *
  * It starts by signing in with Google ([[ConnectionScreen]]), then asks for the spreadsheet the
  * first time ([[SpreadsheetScreen]]), and reads it ([[LoadingScreen]]), before the [[HomeScreen]].
  * From there, the parents manage the activities ([[AdminScreen]], the back-office), or choose what
  * to draw from ([[PreparationScreen]]), before the children spin the wheel ([[WheelScreen]]) of
  * the activities, or of their categories.
  */
final class App(val gui: Gui)(using ExecutionContext) {
  private var screen = Option.empty[Screen]
  private var sheets = Option.empty[GoogleSheets]
  private var store  = Option.empty[CatalogStore]

  private var _catalog = Catalog()

  /** What the wheel draws from (see [[PreparationScreen]]). */
  var criteria: DrawCriteria = DrawCriteria()

  def catalog: Catalog = _catalog

  /** Changes the catalog, and saves the sheets that changed. */
  def update(changed: Sheet*)(change: Catalog => Catalog): Catalog = {
    _catalog = change(_catalog)
    store.foreach(_.save(_catalog, changed.toSet))
    _catalog
  }

  def saveStatus: SaveStatus = store.fold(SaveStatus.Saved)(_.status)

  def retrySave(): Unit = store.foreach(_.retry())

  def fileDropped(file: DroppedFile): Unit = screen.foreach(_.fileDropped(file))

  private def show(next: Screen): Unit = {
    screen.foreach(_.close())
    screen = Some(next)
  }

  // --- Start ---

  def start(): Unit = show(ConnectionScreen(this))

  def signedIn(googleSheets: GoogleSheets): Unit = {
    sheets = Some(googleSheets)
    SpreadsheetFile.load() match {
      case Some(id) => open(id)
      case None => show(SpreadsheetScreen(this, googleSheets))
    }
  }

  /** Reads the catalog in this spreadsheet. */
  def open(spreadsheetId: String): Unit = sheets.foreach { googleSheets =>
    val opened = CatalogStore(googleSheets, spreadsheetId)
    store = Some(opened)
    show(LoadingScreen(this, opened))
  }

  def loaded(catalog: Catalog): Unit = {
    _catalog = catalog
    criteria = DrawCriteria()
    showHome()
  }

  /** Forgets the spreadsheet, to choose another one. */
  def changeSpreadsheet(): Unit = sheets.foreach { googleSheets =>
    SpreadsheetFile.forget()
    store = None
    show(SpreadsheetScreen(this, googleSheets))
  }

  def spreadsheetId: Option[String] = store.map(_.spreadsheetId)

  // --- Screens ---

  def showHome(): Unit = show(HomeScreen(this))

  def showAdmin(): Unit = show(AdminScreen(this))

  def showPreparation(): Unit = {
    criteria = known(criteria)
    show(PreparationScreen(this))
  }

  /** The wheel of `kind`, of what `criteria` accept (see [[WheelScreen]]). */
  def showWheel(
      kind: WheelKind = WheelKind.Activities,
      criteria: DrawCriteria = this.criteria,
      fromCategories: Boolean = false
  ): Unit = show(WheelScreen(this, kind, criteria, fromCategories))

  /** The criteria without what the catalog no longer has (renamed or removed meanwhile). */
  private def known(criteria: DrawCriteria): DrawCriteria =
    criteria.copy(
      categories = criteria.categories.filter(_catalog.category(_).isDefined),
      subCategories = criteria.subCategories.filter { case SubCategory(category, name) =>
        _catalog.category(category).exists(_.hasSubCategory(name))
      },
      tags = criteria.tags.filter(_catalog.tags.contains)
    )
}
