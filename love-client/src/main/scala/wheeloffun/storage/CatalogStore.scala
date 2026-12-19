package wheeloffun.storage

import scala.collection.mutable
import scala.concurrent.{ExecutionContext, Future}
import scala.util.{Failure, Success}

import io.circe.Codec

import models.{Catalog, CatalogSheets}
import models.CatalogSheets.{Rows, Sheet}
import wheeloffun.google.GoogleSheets
import wheeloffun.love.LoveMath

/** Where the saving of the catalog is. */
enum SaveStatus {
  case Saved
  case Saving

  /** It is tried again with the next change, or [[CatalogStore.retry]]. */
  case Failed(reason: String)
}

/** The catalog, kept in a Google spreadsheet: one sheet per list (see [[CatalogSheets]]).
  *
  * It is read once ([[load]]), then each change writes the whole sheets that it changed ([[save]]):
  * one write at a time, the later changes waiting for it, then written together.
  */
final class CatalogStore(sheets: GoogleSheets, val spreadsheetId: String)(using
    ExecutionContext
) {
  import CatalogStore.*

  /** How many rows each sheet has (with its header), to empty the ones that a write leaves. */
  private val rowCounts = mutable.Map.empty[Sheet, Int]

  private var latest  = Catalog()
  private var dirty   = Set.empty[Sheet]
  private var writing = false
  private var _status = SaveStatus.Saved

  def status: SaveStatus = _status

  /** The catalog in the spreadsheet, whose missing sheets are added (and the catalog written again
    * if the parents left something out, see [[CatalogSheets.read]]).
    */
  def load(): Future[Catalog] =
    for
      spreadsheet <- sheets.spreadsheet(spreadsheetId)
      existing = spreadsheet.sheets.map(_.properties.title).toSet
      missing  = Sheet.values.toList.filterNot(sheet => existing.contains(sheet.title))
      _    <- addSheets(missing)
      rows <- sheets.readAll(spreadsheetId, Sheet.values.toList.map(range))
    yield {
      val bySheet = Sheet.values.toList.zip(rows).toMap
      for (sheet, sheetRows) <- bySheet do rowCounts(sheet) = sheetRows.size
      val (catalog, completed) = CatalogSheets.read(bySheet, () => newId())
      latest = catalog
      if completed then save(catalog, Sheet.values.toSet)
      else if missing.nonEmpty then save(catalog, missing.toSet)
      catalog
    }

  private def addSheets(missing: List[Sheet]): Future[Unit] =
    missing.foldLeft(Future.unit)((previous, sheet) =>
      previous.flatMap(_ => sheets.addSheet(spreadsheetId, sheet.title))
    )

  /** Writes the sheets of the catalog that changed (with the others still to write, if any). */
  def save(catalog: Catalog, changed: Set[Sheet]): Unit = {
    latest = catalog
    dirty ++= changed
    if !writing then writeNext()
  }

  /** Tries again to write what could not be. */
  def retry(): Unit = if !writing then writeNext()

  private def writeNext(): Unit =
    if dirty.isEmpty then _status = SaveStatus.Saved
    else {
      writing = true
      _status = SaveStatus.Saving
      val written = dirty
      dirty = Set.empty
      write(latest, written).onComplete { result =>
        writing = false
        result match {
          case Success(_) => writeNext()
          case Failure(error) =>
            dirty ++= written
            _status = SaveStatus.Failed(error.getMessage)
        }
      }
    }

  private def write(catalog: Catalog, written: Set[Sheet]): Future[Unit] = {
    val data = written.toList.map { sheet =>
      val rows = CatalogSheets.rows(catalog, sheet)
      // the rows after them are emptied, if there were more
      val count = math.max(rows.size, rowCounts.getOrElse(sheet, 0))
      sheet -> padded(rows, sheet.columns, count)
    }
    sheets
      .writeAll(spreadsheetId, data.map((sheet, rows) => s"${quoted(sheet)}!A1" -> rows))
      .map(_ => for sheet <- written do rowCounts(sheet) = CatalogSheets.rows(catalog, sheet).size)
  }
}

object CatalogStore {

  /** The title of the spreadsheets that the app creates. */
  val spreadsheetTitle = "La roue des activités"

  /** Creates a spreadsheet with the catalog, and gives its id. */
  def create(sheets: GoogleSheets, catalog: Catalog)(using ExecutionContext): Future[String] =
    for
      spreadsheet <- sheets.create(spreadsheetTitle, Sheet.values.toList.map(_.title))
      id = spreadsheet.spreadsheetId
      _ <- sheets.writeAll(
        id,
        Sheet.values.toList.map(sheet =>
          s"${quoted(sheet)}!A1" -> CatalogSheets.rows(catalog, sheet)
        )
      )
    yield id

  /** The sheet's name in a range (in quotes, for its accents and spaces). */
  private def quoted(sheet: Sheet): String = s"'${sheet.title}'"

  /** All its columns, e.g. "'Activités'!A:J". */
  private def range(sheet: Sheet): String =
    s"${quoted(sheet)}!A:${('A' + sheet.columns - 1).toChar}"

  /** `rows` of `columns` cells, followed by empty ones up to `count` rows. */
  private def padded(rows: Rows, columns: Int, count: Int): Rows =
    rows.map(_.padTo(columns, "")) ++ List.fill(count - rows.size)(List.fill(columns)(""))

  private val idCharacters = ('a' to 'z') ++ ('0' to '9')

  /** An activity's id, e.g. "k3x9q0vm2a". */
  def newId(): String =
    (1 to 10).map(_ => idCharacters(LoveMath.random(0, idCharacters.size - 1))).mkString
}

/** The spreadsheet that the app uses, kept in the save directory. */
final case class SpreadsheetFile(spreadsheetId: String) derives Codec.AsObject

object SpreadsheetFile {
  val file = "spreadsheet.json"

  def load(): Option[String] =
    SaveFiles.readJson[SpreadsheetFile](file).flatMap(_.toOption).map(_.spreadsheetId)

  def save(spreadsheetId: String): Either[String, Unit] =
    SaveFiles.writeJson(file, SpreadsheetFile(spreadsheetId))

  def forget(): Unit = SaveFiles.remove(file)

  /** The id of a spreadsheet, given as its URL (docs.google.com/spreadsheets/d/<id>/edit) or as the
    * id itself.
    */
  def idFrom(input: String): Option[String] = {
    val trimmed = input.trim
    val marker  = "/d/"
    val at      = trimmed.indexOf(marker)
    val id =
      if at < 0 then trimmed
      else trimmed.substring(at + marker.length).takeWhile(c => c != '/' && c != '?' && c != '#')
    Option(id).filter(id =>
      id.length >= 20 && id.forall(c => c.isLetterOrDigit || c == '-' || c == '_')
    )
  }
}
