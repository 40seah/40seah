package app.fortyseah.engine.rules

import app.fortyseah.places.Place
import app.fortyseah.places.onAnotherClock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** A [place] she left for one on another clock, as was known [at] a moment. */
data class PlaceLeft(
    val place: Place,
    val at: Instant,
)

/** How long a place left is remembered: longer than an onah lasts at any two places, so none goes while it counts. */
private val REMEMBERED = 2.days

/** A place left again this soon was a city picked by mistake: no trip reaches another clock and leaves it in less. */
private val MISTAKE_WITHIN = 1.hours

/** The places left once she moved [from] one [to] another at [at]: the same where clocks show the same time, no trip. */
fun List<PlaceLeft>.afterMove(
    from: Place,
    to: Place,
    at: Instant,
): List<PlaceLeft> =
    if (onAnotherClock(from.timeZone, to, at)) filter { at - it.at < REMEMBERED } + PlaceLeft(from, at) else this

/** The places she was in, without those picked by mistake: left again within the hour of the move that led there. */
internal fun List<PlaceLeft>.withoutMistakes(): List<PlaceLeft> =
    filterIndexed { i, left -> i == 0 || left.at - this[i - 1].at >= MISTAKE_WITHIN }
