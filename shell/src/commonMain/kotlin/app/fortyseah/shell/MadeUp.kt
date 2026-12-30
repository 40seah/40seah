package app.fortyseah.shell

import app.fortyseah.places.Place
import app.fortyseah.zmanim.instantIn
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlin.time.Clock
import kotlin.time.Instant

/** Where and when what an app makes up to show itself is, as in its tour: never the user's own place or day. */
object MadeUp {
    val CITY = Place(40.6501, -73.9496, "America/New_York", label = "Brooklyn, NY")

    /** The moment of [date] at [time] there. */
    fun at(
        date: LocalDate,
        time: LocalTime,
    ): Instant = date.atTime(time).instantIn(CITY.timeZone)

    /** A clock that always reads what [moment] is then. */
    fun clock(moment: () -> Instant): Clock =
        object : Clock {
            override fun now() = moment()
        }
}
