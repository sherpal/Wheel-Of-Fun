package wheeloffun.wheel

import wheeloffun.love.{Audio, Love, LoveSound, Source}

/** The wheel's sounds, made of samples when first played (the app has no sound files): a tick when
  * a segment passes the pointer, and a fanfare for the result. Silent without LÖVE's audio.
  */
object Sounds {
  private val rate = 22050

  private lazy val tickSource: Option[Source] = make(0.035) { time =>
    // a short knock, dying out fast
    val envelope = math.exp(-time * 160)
    envelope * (0.6 * sine(1800, time) + 0.4 * sine(900, time))
  }

  private lazy val fanfareSource: Option[Source] = {
    // C E G, then a long high C over them
    val notes  = Seq((0.0, 523.25), (0.12, 659.25), (0.24, 783.99), (0.36, 1046.5))
    val length = 1.6
    make(length) { time =>
      val sum = notes.map { (start, frequency) =>
        if time < start then 0.0
        else {
          val t    = time - start
          val held = if start == notes.last._1 then 1.1 else 0.16
          val envelope =
            math.min(1.0, t * 80) * (if t < held then 1.0 else math.exp(-(t - held) * 9))
          envelope * (sine(frequency, t) + 0.3 * sine(2 * frequency, t))
        }
      }.sum
      0.28 * sum * math.min(1.0, (length - time) * 10)
    }
  }

  def tick(): Unit = tickSource.foreach { source =>
    source.stop()
    source.play()
  }

  def fanfare(): Unit = fanfareSource.foreach { source =>
    source.stop()
    source.play()
  }

  private def sine(frequency: Double, time: Double): Double =
    math.sin(2 * math.Pi * frequency * time)

  /** A mono sound of `seconds`, whose samples (from -1 to 1) are `wave` of the time. */
  private def make(seconds: Double)(wave: Double => Double): Option[Source] =
    Option.when(Love.hasAudio) {
      val count = (seconds * rate).toInt
      val data  = LoveSound.newSoundData(count, rate, 16, 1)
      var i     = 0
      while i < count do {
        data.setSample(i, math.max(-1.0, math.min(1.0, wave(i.toDouble / rate))))
        i += 1
      }
      val source = Audio.newSource(data)
      source.setVolume(0.6)
      source
    }
}
