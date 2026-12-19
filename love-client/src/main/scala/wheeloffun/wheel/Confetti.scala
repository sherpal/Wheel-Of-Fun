package wheeloffun.wheel

import wheeloffun.gui.{Frame, Script}
import wheeloffun.love.{Graphics, LoveMath}
import wheeloffun.ui.{Colour, Theme}

/** Confetti shot from the bottom corners of the frame (which it covers, over everything in it),
  * falling for a few seconds. It does not take the mouse.
  */
final class Confetti(parentFrame: Frame) extends Frame(parentFrame) {
  import Confetti.*

  private var pieces = Vector.empty[Piece]

  setAllPoints()
  setDrawer { _ =>
    for piece <- pieces do {
      Graphics.setColor(piece.colour.r, piece.colour.g, piece.colour.b, piece.alpha)
      Graphics.push()
      Graphics.translate(piece.x, piece.y)
      Graphics.rotate(piece.rotation)
      // flipping over: its height goes up and down
      val height = piece.size * 0.6 * math.abs(math.cos(piece.flip))
      Graphics.rectangle("fill", -piece.size / 2, -height / 2, piece.size, height)
      Graphics.pop()
    }
  }
  setScript(Script.OnUpdate) { elapsed =>
    val dt = math.min(elapsed, 0.05)
    pieces = pieces.map(_.moved(dt)).filter(piece => piece.alpha > 0 && piece.y < bottom + 40)
  }

  /** Shoots a volley. */
  def burst(): Unit = {
    def random(min: Double, max: Double): Double = min + LoveMath.random() * (max - min)
    val shot = for
      fromLeft <- Seq(true, false)
      _        <- 0 until 90
    yield {
      // upwards, towards the middle
      val angle = random(-1.35, -0.75)
      val speed = random(1100, 1900) * math.sqrt(height / 800)
      Piece(
        x = if fromLeft then left + 20 else right - 20,
        y = bottom - 10,
        vx = (if fromLeft then 1 else -1) * math.cos(angle) * speed,
        vy = math.sin(angle) * speed,
        rotation = random(0, math.Pi * 2),
        spin = random(-8, 8),
        flip = random(0, math.Pi),
        flipSpeed = random(4, 12),
        size = random(8, 16),
        colour = Theme.wheelColours(LoveMath.random(0, Theme.wheelColours.size - 1)),
        alpha = 1,
        age = random(-0.15, 0)
      )
    }
    pieces ++= shot
  }
}

object Confetti {
  private val gravity  = 1200.0
  private val drag     = 1.2
  private val lifetime = 4.5

  private final case class Piece(
      x: Double,
      y: Double,
      vx: Double,
      vy: Double,
      rotation: Double,
      spin: Double,
      flip: Double,
      flipSpeed: Double,
      size: Double,
      colour: Colour,
      alpha: Double,
      age: Double
  ) {
    def moved(dt: Double): Piece = {
      val slowing = math.exp(-drag * dt)
      copy(
        x = x + vx * dt,
        y = y + vy * dt,
        vx = vx * slowing,
        // falling slowly, like paper
        vy = math.min(vy * slowing + gravity * dt, 180),
        rotation = rotation + spin * dt,
        flip = flip + flipSpeed * dt,
        alpha = if age > lifetime - 1 then math.max(0.0, lifetime - age) else 1.0,
        age = age + dt
      )
    }
  }
}
