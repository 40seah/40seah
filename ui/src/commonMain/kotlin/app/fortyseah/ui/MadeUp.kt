package app.fortyseah.ui

import app.fortyseah.engine.place.Place
import app.fortyseah.engine.time.instantIn
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlin.time.Instant

/** Where and when made-up entries are: the tour's, those in How to's pictures, and the desktop app's city. */
object MadeUp {
    val CITY = Place(40.6501, -73.9496, "America/New_York", label = "Brooklyn, NY")

    internal val AFTERNOON = LocalTime(15, 0)

    /** The moment of [date] at [time] there. */
    internal fun at(
        date: LocalDate,
        time: LocalTime,
    ): Instant = date.atTime(time).instantIn(CITY.timeZone)
}
