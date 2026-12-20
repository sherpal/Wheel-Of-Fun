package wheeloffun.wheel

import models.{Draw, Drawable, Segment}
import wheeloffun.gui.{EditBox, Fonts, Frame, Script}
import wheeloffun.love.{Graphics, LoveMath}
import wheeloffun.ui.{Colour, Rect, Theme}

/** The wheel of the activities (or of the categories), as big as the frame allows, with the pointer
  * at its top: each item has a segment as big as its probability, with its name. With too many
  * items for their names to be read, it is a generic wheel of colours, and the result is only told
  * at the end.
  *
  * [[spin]] turns it, then slows it down until the pointer is on the item drawn (a tick at each
  * segment passing the pointer). It turns slowly by itself meanwhile.
  */
final class WheelView(parentFrame: Frame) extends Frame(parentFrame) {
  import WheelView.*

  private var segments = Vector.empty[Segment[Drawable]]

  /** Whether each item has its own segment (otherwise, `segments` are generic). */
  private var labelled = true

  /** How much it is turned (radians, clockwise). */
  private var angle = 0.0

  private var spinning = Option.empty[Spin]

  /** The pointer swings when a segment passes it, then comes back. */
  private var pointerSwing = 0.0
  private var underPointer = -1

  setDrawer(draw)
  setScript(Script.OnUpdate)(update)

  def isSpinning: Boolean = spinning.isDefined

  /** What it can draw: activities, or categories (in the order of their segments). */
  def setItems(items: Vector[Drawable]): this.type = applySideEffect {
    labelled = items.size <= maxLabelled
    segments =
      if labelled then Draw.segments(items)
      else Draw.segments(Vector.fill(genericSegments)(WheelView.generic))
  }

  /** Turns it until the pointer is on `result`, which must be one of its items, then calls
    * `onStopped`.
    */
  def spin(result: Drawable, onStopped: () => Unit): Unit = if spinning.isEmpty then {
    // where the pointer stops: anywhere in the segment, but not too close to its edges
    val target = segments.find(s => labelled && (s.item eq result)) match {
      case Some(segment) => segment.start + segment.size * (0.15 + 0.7 * LoveMath.random())
      case None => LoveMath.random()
    }
    // the angle where the pointer is at `target` of the turn, after a few full turns
    val turns = 5 + LoveMath.random(0, 2)
    val delta = positiveModulo(-target * fullTurn - angle, fullTurn)
    spinning = Some(Spin(angle, angle + turns * fullTurn + delta, 0, spinDuration, onStopped))
  }

  private def update(elapsed: Double): Unit = {
    spinning match {
      case Some(spin) =>
        val time     = spin.time + elapsed
        val progress = math.min(1.0, time / spin.duration)
        // fast, then slower and slower (an ease out)
        angle = spin.from + (spin.to - spin.from) * (1 - math.pow(1 - progress, 4))
        if progress < 1 then spinning = Some(spin.copy(time = time))
        else {
          spinning = None
          spin.onStopped()
        }
      case None => angle += idleSpeed * elapsed
    }
    val index =
      Draw.segmentAt(segments, positiveModulo(-angle / fullTurn, 1)).fold(-1)(segments.indexOf)
    if index != underPointer then {
      if underPointer >= 0 && spinning.isDefined then {
        Sounds.tick()
        pointerSwing = 0.45
      }
      underPointer = index
    }
    pointerSwing = math.max(0.0, pointerSwing - elapsed * 3)
  }

  // --- Drawing ---

  private def colour(index: Int): Colour = {
    val colours = Theme.wheelColours
    // the last segment is not of the first one's colour
    if index == segments.size - 1 && index % colours.size == 0 && index > 0 then colours(1)
    else colours(index % colours.size)
  }

  private def draw(r: Rect): Unit = if segments.nonEmpty then {
    val radius = math.min(r.width, r.height - pointerHeight) / 2 - rim
    val cx     = r.x + r.width / 2
    val cy     = r.y + pointerHeight / 2 + r.height / 2

    // shadow, then rim
    Graphics.setColor(0, 0, 0, 0.35)
    Graphics.circle("fill", cx + 6, cy + 10, radius + rim)
    Graphics.setColor(0.98, 0.85, 0.45)
    Graphics.circle("fill", cx, cy, radius + rim)
    Graphics.setColor(0.75, 0.55, 0.2)
    Graphics.setLineWidth(3)
    Graphics.circle("line", cx, cy, radius + rim - 1.5)

    for (segment, i) <- segments.zipWithIndex do {
      val c = colour(i)
      Graphics.setColor(c.r, c.g, c.b)
      Graphics.arc("fill", "pie", cx, cy, radius, startAngle(segment), endAngle(segment), 64)
    }
    // separators, and pegs on the rim
    if segments.size > 1 then
      for segment <- segments do {
        val a = startAngle(segment)
        Graphics.setColor(1, 1, 1, 0.8)
        Graphics.setLineWidth(2)
        Graphics.line(cx, cy, cx + math.cos(a) * radius, cy + math.sin(a) * radius)
        Graphics.setColor(1, 1, 1)
        Graphics.circle(
          "fill",
          cx + math.cos(a) * (radius + rim / 2),
          cy + math.sin(a) * (radius + rim / 2),
          4
        )
      }
    Graphics.setLineWidth(1)
    if labelled then
      for (segment, i) <- segments.zipWithIndex do drawLabel(segment, colour(i), cx, cy, radius)

    // the hub
    Graphics.setColor(1, 1, 1)
    Graphics.circle("fill", cx, cy, radius * 0.13)
    Graphics.setColor(Theme.fun.r, Theme.fun.g, Theme.fun.b)
    Graphics.circle("fill", cx, cy, radius * 0.1)
    if !labelled then {
      val font = Fonts(math.max(12, (radius * 0.12).toInt))
      Graphics.setFont(font)
      Graphics.setColor(1, 1, 1)
      Graphics.printf("?", cx - radius * 0.1, cy - font.getHeight() / 2, radius * 0.2, "center")
    }

    drawPointer(cx, cy - radius - rim)
  }

  private def startAngle(segment: Segment[?]): Double =
    -math.Pi / 2 + angle + segment.start * fullTurn
  private def endAngle(segment: Segment[?]): Double = -math.Pi / 2 + angle + segment.end * fullTurn

  /** The name along the middle of the segment, towards the rim, as large as it fits. */
  private def drawLabel(
      segment: Segment[?],
      background: Colour,
      cx: Double,
      cy: Double,
      radius: Double
  ): Unit = {
    val middle = (startAngle(segment) + endAngle(segment)) / 2
    // its height at 60% of the radius
    val room    = segment.size * fullTurn * radius * 0.6
    val width   = radius * 0.72
    val largest = math.min(math.min(26.0, radius / 11), room * 0.7)
    // smaller for a long name (down to a point), then cut
    val fitting = largest * width / Fonts(largest.toInt.max(1)).getWidth(segment.item.name)
    val size    = math.max(math.min(largest, fitting), math.min(largest, 14.0)).toInt
    if size >= 9 then {
      val font = Fonts(size)
      val text = fitted(segment.item.name, width, font.getWidth)
      // the texts on the left half are turned the other way, not to be upside down
      val flipped = math.cos(middle) < 0
      Graphics.setFont(font)
      Graphics.push()
      Graphics.translate(cx, cy)
      Graphics.rotate(if flipped then middle + math.Pi else middle)
      val dark = 0.3 * background.r + 0.55 * background.g + 0.15 * background.b > 0.55
      if dark then Graphics.setColor(0.12, 0.12, 0.18) else Graphics.setColor(1, 1, 1)
      val y = -font.getHeight() / 2
      if flipped then Graphics.printf(text, -radius * 0.92, y, width, "left")
      else Graphics.printf(text, radius * 0.2, y, width, "right")
      Graphics.pop()
    }
  }

  private def drawPointer(x: Double, y: Double): Unit = {
    Graphics.push()
    Graphics.translate(x, y)
    // it swings to the left, pushed by the wheel turning clockwise
    Graphics.rotate(-pointerSwing)
    Graphics.setColor(0, 0, 0, 0.3)
    Graphics.triangle("fill", -18, -12, 22, -12, 2, 34)
    Graphics.setColor(1, 1, 1)
    Graphics.triangle("fill", -21, -18, 21, -18, 0, 32)
    Graphics.setColor(Theme.negative.r, Theme.negative.g, Theme.negative.b)
    Graphics.triangle("fill", -15, -13, 15, -13, 0, 24)
    Graphics.pop()
  }
}

object WheelView {
  private val fullTurn = 2 * math.Pi

  /** Above that, the names would be too small: the wheel is generic. */
  private val maxLabelled = 24

  private val genericSegments = 16

  /** The item of the generic segments, which does not matter. */
  private object generic extends Drawable {
    val name   = ""
    val weight = 1
  }

  private val spinDuration = 6.0

  /** Radians per second, while it does not spin. */
  private val idleSpeed = 0.08

  private val rim           = 14.0
  private val pointerHeight = 40.0

  private final case class Spin(
      from: Double,
      to: Double,
      time: Double,
      duration: Double,
      onStopped: () => Unit
  )

  private def positiveModulo(value: Double, modulo: Double): Double = {
    val m = value % modulo
    if m < 0 then m + modulo else m
  }

  /** The text, cut (with an ellipsis) to fit in `width`. */
  private def fitted(text: String, width: Double, measure: String => Double): String =
    if measure(text) <= width then text
    else {
      var end = text.length
      while end > 0 && measure(text.substring(0, end) + "…") > width do
        end = EditBox.previousCharacter(text, end)
      text.substring(0, end).trim + "…"
    }
}
