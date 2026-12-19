package wheeloffun.screens

import services.i18n.I18n
import wheeloffun.App
import wheeloffun.gui.*
import wheeloffun.love.DroppedFile
import wheeloffun.ui.Theme

/** A screen of the app, in its [[frame]] (which covers the window), until it is closed. */
abstract class Screen(app: App) {
  protected def i18n: I18n = I18n.current

  val frame: Frame = Frame(app.gui.root).setAllPoints()

  /** A file dropped on the window, while the screen is shown. */
  def fileDropped(file: DroppedFile): Unit = ()

  def close(): Unit = frame.remove()

  /** The screen's title, at its top. */
  protected def title(text: String): FontString =
    frame
      .createFontString(text, Theme.title)
      .setPoint(Point.Top, frame, Point.Top, 0, 28)

  /** A button at the top left (e.g. back to the home screen). */
  protected def topLeftButton(text: String)(onClick: () => Unit): Button = {
    val button = Button(frame, text)
    button
      .setSize(button.fontString.stringWidth + 36, 38)
      .setPoint(Point.TopLeft, frame, Point.TopLeft, 24, 26)
      .setScript(Script.OnClick)(_ => onClick())
  }
}
