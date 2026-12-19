package models

/** A part of the wheel: an activity, from `start` to `end` (fractions of a turn, as big as its
  * probability).
  */
final case class Segment(activity: Activity, start: Double, end: Double) {
  def size: Double = end - start

  def contains(fraction: Double): Boolean = fraction >= start && fraction < end
}

/** Drawing an activity at random among the eligible ones, after their weights. */
object Draw {

  /** The probability of each activity: its weight divided by the sum of the weights. */
  def probabilities(activities: Seq[Activity]): Vector[(Activity, Double)] = {
    val total = activities.map(_.weight).sum.toDouble
    activities.map(activity => activity -> activity.weight / total).toVector
  }

  /** The wheel's segments, one after the other from 0 to 1, in the order of `activities`. */
  def segments(activities: Seq[Activity]): Vector[Segment] = {
    val total = activities.map(_.weight).sum.toDouble
    var start = 0.0
    activities.zipWithIndex.map { (activity, i) =>
      // the last one ends at 1 exactly, whatever the rounding
      val end     = if i == activities.size - 1 then 1.0 else start + activity.weight / total
      val segment = Segment(activity, start, end)
      start = end
      segment
    }.toVector
  }

  /** The segment at `fraction` of the turn (from 0 to 1). */
  def segmentAt(segments: Seq[Segment], fraction: Double): Option[Segment] = {
    val turn = fraction - math.floor(fraction)
    segments.find(_.contains(turn)).orElse(segments.lastOption)
  }

  /** The activity drawn with `random`, uniform from 0 to 1 (none if there is no activity). */
  def pick(activities: Seq[Activity], random: Double): Option[Activity] =
    segmentAt(segments(activities), random).map(_.activity)
}
