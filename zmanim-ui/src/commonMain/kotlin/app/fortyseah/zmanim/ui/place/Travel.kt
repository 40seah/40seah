package app.fortyseah.zmanim.ui.place

import app.fortyseah.places.Place
import kotlinx.datetime.TimeZone

/** What the travel window says. */
sealed interface Travel {
    /** The phone is on the clock of [zone], and her times are still for [place], on another: where is she? */
    data class Ask(
        val zone: TimeZone,
        val place: Place,
    ) : Travel

    /** Her times now follow [place]. */
    data class Moved(
        val place: Place,
    ) : Travel
}

/** The city a time zone is named for: "New York" for America/New_York. */
fun zoneCity(zone: TimeZone): String = zone.id.substringAfterLast('/').replace('_', ' ')
