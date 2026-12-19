package wheeloffun.screens

import services.i18n.I18n
import wheeloffun.App
import wheeloffun.gui.*
import wheeloffun.storage.SaveStatus
import wheeloffun.ui.Theme

/** Whether the changes are saved in the spreadsheet (with a button to try again when they could not
  * be), anchored by its top right corner.
  */
final class SaveStatusLine(app: App, parentFrame: Frame) extends Frame(parentFrame) {
  private val i18n = I18n.current

  setSize(1, 30)

  private val retryButton = Button(this, i18n.retry)
    .setSize(120, 30)
    .setPoint(Point.TopRight, this, Point.TopRight)
  retryButton.setScript(Script.OnClick)(_ => app.retrySave())

  private val text = createFontString(size = Theme.small, colour = Theme.muted)
    .setPoint(Point.Right, this, Point.Right)

  setScript(Script.OnUpdate) { _ =>
    app.saveStatus match {
      case SaveStatus.Saved =>
        retryButton.hide()
        text.setText(i18n.saved).setColour(Theme.muted)
      case SaveStatus.Saving =>
        retryButton.hide()
        text.setText(i18n.saving).setColour(Theme.muted)
      case SaveStatus.Failed(_) =>
        retryButton.show()
        text.setText(i18n.cannotSave).setColour(Theme.negative.lighter(0.3))
    }
    text.setPoint(Point.Right, this, Point.Right, if retryButton.isShown then -132 else 0, 0)
  }
}
