package wheeloffun.gui

import wheeloffun.ui.{ButtonStyle, Theme}

/** Frames side by side from left to right (e.g. [[Flow.chip]]s), on as many lines as its width
  * needs: it is as high as its lines. Its items are frames of a given size, created in it.
  */
class Flow(parentFrame: Frame, gap: Double = 8, lineGap: Double = 8) extends Frame(parentFrame) {
  private var items       = Vector.empty[Frame]
  private var placedWidth = -1.0

  setHeight(0)

  /** Replaces the items (removing the previous ones). */
  def setItems(newItems: Seq[Frame]): this.type = applySideEffect {
    items.foreach(_.remove())
    items = newItems.toVector
    placedWidth = -1
    if isAnchored then place()
  }

  def clear(): this.type = setItems(Nil)

  private def place(): Unit = {
    placedWidth = width
    var x          = 0.0
    var y          = 0.0
    var lineHeight = 0.0
    for item <- items do {
      if x > 0 && x + item.width > width then {
        x = 0
        y += lineHeight + lineGap
        lineHeight = 0
      }
      item.setPoint(Point.TopLeft, this, Point.TopLeft, x, y)
      x += item.width + gap
      lineHeight = math.max(lineHeight, item.height)
    }
    setHeight(if items.isEmpty then 0 else y + lineHeight)
  }

  override protected[gui] def refresh(gui: Gui): Unit = if width != placedWidth then place()
}

object Flow {
  val chipHeight = 34.0

  /** A button as wide as its text, highlighted when `selected` (e.g. a category to draw from). */
  def chip(flow: Flow, text: String, selected: Boolean, size: Int = Theme.body): Button = {
    val button = Button(flow, text, if selected then ButtonStyle.Primary else ButtonStyle.Normal)
    button.fontString.setFontSize(size)
    button.setSize(button.fontString.stringWidth + 28, chipHeight * size / Theme.body)
  }
}
