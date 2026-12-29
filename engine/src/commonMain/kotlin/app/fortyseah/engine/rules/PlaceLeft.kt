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

/** How far apart the moves of one trip can be: more than an onah lasts at any two places, so it cuts none short. */
private val TRIP_ONAH_WITHIN = 2.days

/** A place left again this soon was a city picked by mistake: no trip reaches another clock and leaves it in less. */
private val MISTAKE_WITHIN = 1.hours

/**
 * The places left on this trip once she moved [from] one [to] another at [at]: those before it that the trip can still
 * be one with, such as a stop's, then [from]. The same places where clocks show the same time, which is no trip.
 */
fun List<PlaceLeft>.afterMove(
    from: Place,
    to: Place,
    at: Instant,
): List<PlaceLeft> {
    if (!onAnotherClock(from.timeZone, to, at)) return this
    val trip = filter { at - it.at < TRIP_ONAH_WITHIN }
    val mistaken = trip.lastOrNull()?.takeIf { at - it.at < MISTAKE_WITHIN }
    return when {
        mistaken == null -> trip + PlaceLeft(from, at)

        // On to a third place: the mistake was only what she picked in between.
        onAnotherClock(mistaken.place.timeZone, to, at) -> trip

        // Back where she was, so she never left it.
        else -> trip - mistaken
    }
}
