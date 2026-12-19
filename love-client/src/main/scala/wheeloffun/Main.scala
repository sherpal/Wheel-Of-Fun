package wheeloffun

import scala.concurrent.ExecutionContext

import wheeloffun.gui.*
import wheeloffun.love.{Fullscreen, Graphics, Keyboard, Love}
import wheeloffun.ui.Theme
import services.i18n.I18n

/** The LÖVE app of Wheel of Fun: LÖVE's callbacks go to the frames of the [[App]]'s screens. */
object Main {
  given ExecutionContext = ExecutionContext.global

  private def i18n: I18n = I18n.current

  def main(args: Array[String]): Unit = {
    val gui = new Gui

    gui.root
      .createFontString(i18n.fullscreenHint, Theme.small, Theme.muted)
      .setPoint(Point.TopLeft, gui.root, Point.BottomRight, -140, -22)
    val app = App(gui)
    app.start()

    Keyboard.setKeyRepeat(true)
    Keyboard.setTextInput(true)
    Love.draw = () => {
      Graphics.setBackgroundColor(Theme.background.r, Theme.background.g, Theme.background.b)
      gui.draw()
    }
    Love.wheelmoved = (_, dy) => gui.wheelMoved(dy)
    Love.mousepressed = (x, y, button, _, _) => gui.mousePressed(x, y, button)
    Love.mousereleased = (x, y, button, _, _) => gui.mouseReleased(x, y, button)
    Love.textinput = text => gui.textInput(text)
    Love.filedropped = file => app.fileDropped(file)
    Love.keypressed = (_, scancode, isRepeat) =>
      if scancode == Fullscreen.key then { if !isRepeat then Fullscreen.toggle() }
      else gui.keyPressed(scancode)
  }
}
