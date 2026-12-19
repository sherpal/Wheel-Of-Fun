package wheeloffun.gui

import wheeloffun.ui.{ButtonStyle, Colour, Theme}

/** A window over everything else, in the middle of the screen, over a veil that takes the clicks (a
  * click on the veil, or Escape, closes it): its contents go in [[panel]].
  */
class Dialog(root: Frame, width: Double, height: Double) {
  val veil: Frame = Frame(root)
    .setAllPoints()
    .setFrameStrata(Strata.Dialog)
    .setBackdrop(Backdrop(Colour(0, 0, 0, 0.6)))
    .enableMouse(true)
    .enableMouseWheel(true)
    .enableKeyboard(true)
  veil.setScript(Script.OnClick)(_ => close())
  veil.setScript(Script.OnKeyDown)(scancode => if scancode == "escape" then close())

  val panel: Frame = Frame(veil)
    .setBackdrop(Backdrop(Theme.panel, Some(Theme.border), 8))
    .setSize(width, height)
    .setPoint(Point.Center, veil, Point.Center)
    .enableMouse(true) // a click on it does not close it

  private var onClose: () => Unit = () => ()
  private var buttons             = Vector.empty[Button]

  /** Called once it is closed (however it is). */
  def setOnClose(handler: () => Unit): this.type = { onClose = handler; this }

  def isOpen: Boolean = veil.parent.isDefined

  /** A click on the veil no longer closes it (e.g. not to lose what is typed in a form). */
  def keepOpenOnClickOutside(): this.type = { veil.setScript(Script.OnClick)(_ => ()); this }

  def close(): Unit = if isOpen then {
    veil.remove()
    onClose()
  }

  /** The dialog's title, at its top. */
  def title(text: String): FontString =
    panel
      .createFontString(text, Theme.large)
      .setPoint(Point.TopLeft, panel, Point.TopLeft, 24, 20)
      .setPoint(Point.TopRight, panel, Point.TopRight, -24, 20)

  /** A button at the bottom right, left of the buttons already there (the first one on the right).
    */
  def button(text: String, style: ButtonStyle = ButtonStyle.Normal)(onClick: () => Unit): Button = {
    val button = Button(panel, text, style)
    button.setSize(math.max(120, button.fontString.stringWidth + 40), 40)
    val right = -24 - buttons.map(_.width + 12).sum
    button.setPoint(Point.BottomRight, panel, Point.BottomRight, right, -20)
    button.setScript(Script.OnClick)(_ => onClick())
    buttons :+= button
    button
  }
}

object Dialog {

  /** Asks to confirm something (e.g. a deletion). */
  def confirm(root: Frame, title: String, message: String, confirmText: String, cancelText: String)(
      onConfirm: () => Unit
  ): Dialog = {
    val dialog = Dialog(root, 520, 230)
    dialog.title(title)
    dialog.panel
      .createFontString(message, colour = Theme.muted)
      .setWordWrap(true)
      .setPoint(Point.TopLeft, dialog.panel, Point.TopLeft, 24, 64)
      .setPoint(Point.TopRight, dialog.panel, Point.TopRight, -24, 64)
    dialog.button(confirmText, ButtonStyle.Danger) { () =>
      dialog.close()
      onConfirm()
    }
    dialog.button(cancelText)(() => dialog.close())
    dialog
  }

  /** Tells something (e.g. why something cannot be done). */
  def message(root: Frame, title: String, message: String, okText: String): Dialog = {
    val dialog = Dialog(root, 520, 230)
    dialog.title(title)
    dialog.panel
      .createFontString(message, colour = Theme.muted)
      .setWordWrap(true)
      .setPoint(Point.TopLeft, dialog.panel, Point.TopLeft, 24, 64)
      .setPoint(Point.TopRight, dialog.panel, Point.TopRight, -24, 64)
    dialog.button(okText, ButtonStyle.Primary)(() => dialog.close())
    dialog
  }

  /** Asks for a name (e.g. of a new category). `check` says what is wrong with it, if anything;
    * otherwise the dialog closes and gives it to `onConfirm`. Enter confirms too.
    */
  def prompt(root: Frame, title: String, initial: String, confirmText: String, cancelText: String)(
      check: String => Option[String]
  )(onConfirm: String => Unit): Dialog = {
    val dialog = Dialog(root, 520, 230)
    dialog.title(title)
    val box = EditBox(dialog.panel, initial, "", 80)
      .setPoint(Point.TopLeft, dialog.panel, Point.TopLeft, 24, 66)
      .setPoint(Point.TopRight, dialog.panel, Point.TopRight, -24, 66)
      .setHeight(38)
    val error = dialog.panel
      .createFontString(colour = Theme.negative.lighter(0.3))
      .setPoint(Point.TopLeft, box, Point.BottomLeft, 0, 10)
    def confirmed(): Unit = check(box.text) match {
      case Some(problem) => error.setText(problem)
      case None =>
        dialog.close()
        onConfirm(box.text)
    }
    box.setScript(Script.OnEnterPressed)(() => confirmed())
    box.setScript(Script.OnEscapePressed)(() => dialog.close())
    box.setScript(Script.OnTextChanged)(_ => error.setText(""))
    box.setFocus()
    box.selectAll()
    dialog.button(confirmText, ButtonStyle.Primary)(() => confirmed())
    dialog.button(cancelText)(() => dialog.close())
    dialog
  }
}
