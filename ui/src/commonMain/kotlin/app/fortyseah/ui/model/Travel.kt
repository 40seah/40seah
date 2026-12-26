package app.fortyseah.ui.model

import app.fortyseah.engine.place.Place
import kotlinx.datetime.TimeZone
import kotlinx.datetime.offsetAt
import kotlin.time.Instant

/** What the travel window says. */
sealed interface Travel {
    /** The phone is on the clock of [zone], and her times are still for [place], on another: where is she? */
    data class Ask(
        val zone: TimeZone,
        val place: Place,
    ) : Travel

    /** Her times now follow [place]; with [askRav], the seven days end sooner there and she asks a rav. */
    data class Moved(
        val place: Place,
        val askRav: Boolean,
    ) : Travel
}

/** Whether a phone in the zone [phone] shows another time at [now] than clocks at [place] do. */
fun onAnotherClock(
    phone: TimeZone,
    place: Place,
    now: Instant,
): Boolean = phone.offsetAt(now) != place.timeZone.offsetAt(now)

/** The city a time zone is named for: "New York" for America/New_York. */
fun zoneCity(zone: TimeZone): String = zone.id.substringAfterLast('/').replace('_', ' ')
