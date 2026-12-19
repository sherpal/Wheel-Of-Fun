package wheeloffun.screens

import scala.concurrent.ExecutionContext
import scala.util.{Failure, Success}

import models.Catalog
import wheeloffun.{App, GoogleConnection}
import wheeloffun.google.GoogleSheets
import wheeloffun.gui.*
import wheeloffun.love.DroppedFile
import wheeloffun.storage.{CatalogStore, SpreadsheetFile}
import wheeloffun.ui.{ButtonStyle, Theme}

/** Signing in with Google (see [[GoogleConnection]]), which goes on by itself when the app already
  * has a refresh token.
  */
final class ConnectionScreen(app: App)(using ExecutionContext) extends Screen(app) {
  title(i18n.appTitle)

  private val connection = GoogleConnection(frame, app.signedIn)

  override def fileDropped(file: DroppedFile): Unit = connection.fileDropped(file)
}

/** The first time: the spreadsheet where the catalog is kept, a new one (with the examples of
  * [[Catalog.example]]), or one that the parents already have (its URL pasted).
  */
final class SpreadsheetScreen(app: App, sheets: GoogleSheets)(using ExecutionContext)
    extends Screen(app) {
  title(i18n.appTitle)

  private val explanation = frame
    .createFontString(i18n.spreadsheetExplanation, colour = Theme.muted)
    .setWordWrap(true)
    .setJustifyH(JustifyH.Center)
    .setPoint(Point.Top, frame, Point.Top, 0, 120)
    .setWidth(640)

  private val createButton = Button(frame, i18n.createSpreadsheet, ButtonStyle.Primary)
    .setSize(320, 44)
    .setPoint(Point.Top, explanation, Point.Bottom, 0, 32)
  createButton.setScript(Script.OnClick)(_ => create())

  private val or = frame
    .createFontString(i18n.orUseExistingSpreadsheet, colour = Theme.muted)
    .setPoint(Point.Top, createButton, Point.Bottom, 0, 32)

  private val urlBox = EditBox(frame, "", i18n.spreadsheetUrlPlaceholder, 300)
    .setSize(520, 40)
    .setPoint(Point.TopRight, or, Point.Bottom, 90, 16)

  private val useButton = Button(frame, i18n.useSpreadsheet)
    .setSize(170, 40)
    .setPoint(Point.TopLeft, urlBox, Point.TopRight, 10, 0)
  useButton.setScript(Script.OnClick)(_ => useExisting())
  urlBox.setScript(Script.OnEnterPressed)(() => useExisting())

  private val status = frame
    .createFontString(colour = Theme.muted)
    .setWordWrap(true)
    .setJustifyH(JustifyH.Center)
    .setPoint(Point.Top, urlBox, Point.Bottom, 90, 32)
    .setWidth(640)

  private def create(): Unit = {
    createButton.disable()
    status.setColour(Theme.muted).setText(i18n.creatingSpreadsheet)
    CatalogStore.create(sheets, Catalog.example).onComplete {
      case Success(id) => chosen(id)
      case Failure(error) =>
        createButton.enable()
        failed(error.getMessage)
    }
  }

  private def useExisting(): Unit = SpreadsheetFile.idFrom(urlBox.text) match {
    case Some(id) => chosen(id)
    case None => failed(i18n.notASpreadsheetUrl)
  }

  private def chosen(id: String): Unit = SpreadsheetFile.save(id) match {
    case Right(()) => app.open(id)
    case Left(error) => failed(error)
  }

  private def failed(message: String): Unit =
    status.setColour(Theme.negative.lighter(0.3)).setText(message)
}

/** Reading the catalog in the spreadsheet: then the home screen, or what went wrong. */
final class LoadingScreen(app: App, store: CatalogStore)(using ExecutionContext)
    extends Screen(app) {
  title(i18n.appTitle)

  private val loading = Templates
    .loading(frame, i18n.loadingActivities)
    .setPoint(Point.TopLeft, frame, Point.Top, -110, 160)

  private val error = frame
    .createFontString(colour = Theme.negative.lighter(0.3))
    .setWordWrap(true)
    .setJustifyH(JustifyH.Center)
    .setPoint(Point.Top, frame, Point.Top, 0, 140)
    .setWidth(700)
    .hide()

  private val retryButton = Button(frame, i18n.retry, ButtonStyle.Primary)
    .setSize(260, 40)
    .setPoint(Point.Top, error, Point.Bottom, 0, 30)
    .hide()
  retryButton.setScript(Script.OnClick)(_ => load())

  private val otherButton = Button(frame, i18n.chooseAnotherSpreadsheet)
    .setSize(260, 40)
    .setPoint(Point.Top, retryButton, Point.Bottom, 0, 14)
    .hide()
  otherButton.setScript(Script.OnClick)(_ => app.changeSpreadsheet())

  load()

  private def load(): Unit = {
    loading.show()
    Seq(error, retryButton, otherButton).foreach(_.hide())
    store.load().onComplete {
      case Success(catalog) => app.loaded(catalog)
      case Failure(failure) =>
        loading.hide()
        error.setText(i18n.cannotLoadActivities(failure.getMessage)).show()
        retryButton.show()
        otherButton.show()
    }
  }
}
