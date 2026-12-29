package app.fortyseah.zmanim.ui.place

import app.fortyseah.testing.TestPlaces.brooklyn
import kotlinx.datetime.TimeZoneContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

/** When the phone's clock is another than her place's, and what its zone is called. */
class TravelTest {
    private val newYork = TimeZoneContext.System.get("America/New_York")

    private fun differs(
        zone: String,
        day: String,
    ) = onAnotherClock(TimeZoneContext.System.get(zone), brooklyn, Instant.parse("${day}T12:00:00Z"))

    @Test
    fun londonIsOnAnotherClockThanBrooklyn() = assertTrue(differs("Europe/London", "2026-12-21"))

    @Test
    fun anotherZoneOnTheSameClockIsNotTravel() = assertFalse(differs("America/Detroit", "2026-12-21"))

    @Test
    fun aClockChangeAtHerPlaceIsNotTravel() {
        // New York's clocks go forward on 14 March 2027.
        assertFalse(differs(newYork.id, "2027-03-13"))
        assertFalse(differs(newYork.id, "2027-03-15"))
    }

    @Test
    fun aZoneIsNamedForItsCity() {
        assertEquals("New York", zoneCity(newYork))
        assertEquals("London", zoneCity(TimeZoneContext.System.get("Europe/London")))
    }
}
