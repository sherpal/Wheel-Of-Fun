package wheeloffun.love

/** Fullscreen (at the desktop's resolution) or windowed, toggled with F11. */
object Fullscreen {
  val key = "f11"

  def isOn: Boolean = Window.getFullscreen().fullscreen

  def toggle(): Unit = Window.setFullscreen(!isOn, "desktop")
}
