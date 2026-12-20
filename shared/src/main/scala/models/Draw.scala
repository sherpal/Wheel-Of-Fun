package models

/** What a wheel can draw: an activity, or a category (see [[CategoryChoice]]), with its name and
  * its weight.
  */
trait Drawable {
  def name: String
  def weight: Int
}

/** A category on the wheel of the categories, to choose among them before choosing an activity:
  * they all have the same chance, whatever their activities.
  */
final case class CategoryChoice(name: String) extends Drawable {
  def weight: Int = 1
}

/** A part of the wheel: an item, from `start` to `end` (fractions of a turn, as big as its
  * probability).
  */
final case class Segment[A <: Drawable](item: A, start: Double, end: Double) {
  def size: Double = end - start

  def contains(fraction: Double): Boolean = fraction >= start && fraction < end
}

/** Drawing an item at random (e.g. an activity among the eligible ones), after their weights. */
object Draw {

  /** The probability of each item: its weight divided by the sum of the weights. */
  def probabilities[A <: Drawable](items: Seq[A]): Vector[(A, Double)] = {
    val total = items.map(_.weight).sum.toDouble
    items.map(item => item -> item.weight / total).toVector
  }

  /** The wheel's segments, one after the other from 0 to 1, in the order of `items`. */
  def segments[A <: Drawable](items: Seq[A]): Vector[Segment[A]] = {
    val total = items.map(_.weight).sum.toDouble
    var start = 0.0
    items.zipWithIndex.map { (item, i) =>
      // the last one ends at 1 exactly, whatever the rounding
      val end     = if i == items.size - 1 then 1.0 else start + item.weight / total
      val segment = Segment(item, start, end)
      start = end
      segment
    }.toVector
  }

  /** The segment at `fraction` of the turn (from 0 to 1). */
  def segmentAt[A <: Drawable](segments: Seq[Segment[A]], fraction: Double): Option[Segment[A]] = {
    val turn = fraction - math.floor(fraction)
    segments.find(_.contains(turn)).orElse(segments.lastOption)
  }

  /** The item drawn with `random`, uniform from 0 to 1 (none if there is no item). */
  def pick[A <: Drawable](items: Seq[A], random: Double): Option[A] =
    segmentAt(segments(items), random).map(_.item)
}
