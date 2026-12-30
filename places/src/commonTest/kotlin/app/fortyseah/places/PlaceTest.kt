package app.fortyseah.places

import app.fortyseah.testing.TestPlaces
import kotlinx.datetime.TimeZoneContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class PlaceTest {
    @Test
    fun acceptsARegionTimeZone() {
        val place = Place(40.65, -73.95, "America/New_York")
        assertEquals("America/New_York", place.timeZone.id)
    }

    @Test
    fun theWestBankZoneIsInIsraelAndKeepsItsClock() {
        // Saved on entries from the old downloaded list, before Jerusalem moved to Israel's zone (ADR 0033).
        val eastJerusalem = Place(31.79, 35.2, "Asia/Hebron")
        assertEquals("Asia/Jerusalem", eastJerusalem.timeZone.id)
        assertTrue(eastJerusalem.inIsrael)
        assertTrue(eastJerusalem.copy(tzId = "Asia/Jerusalem").inIsrael)
        assertFalse(Place(40.65, -73.95, "America/New_York").inIsrael)
    }

    @Test
    fun refusesFixedOffsets() {
        assertFalse(Place.isValidTimeZoneId("-05:00"))
        assertFalse(Place.isValidTimeZoneId("UTC-5"))
        assertFalse(Place.isValidTimeZoneId("GMT+2"))
        assertFalse(Place.isValidTimeZoneId(""))
        assertFalse(Place.isValidTimeZoneId("Not/AZone"))
        assertTrue(Place.isValidTimeZoneId("Asia/Jerusalem"))
    }

    @Test
    fun refusesOutOfRangeCoordinates() {
        assertFailsWith<IllegalArgumentException> { Place(91.0, 0.0, "Europe/London") }
        assertFailsWith<IllegalArgumentException> { Place(0.0, 181.0, "Europe/London") }
        assertFailsWith<IllegalArgumentException> { Place(0.0, 0.0, "+02:00") }
    }

    /** Whether a phone in [zone] shows another time than New York at noon UTC on [day]. */
    private fun differs(
        zone: String,
        day: String,
    ) = onAnotherClock(
        TimeZoneContext.System.get(zone),
        TestPlaces.brooklyn,
        Instant.parse("${day}T12:00:00Z"),
    )

    @Test
    fun londonIsOnAnotherClockThanNewYork() = assertTrue(differs("Europe/London", "2026-12-21"))

    @Test
    fun anotherZoneOnTheSameClockIsNotTravel() = assertFalse(differs("America/Detroit", "2026-12-21"))

    @Test
    fun aClockChangeAtHerPlaceIsNotTravel() {
        // New York's clocks go forward on 14 March 2027.
        assertFalse(differs("America/New_York", "2027-03-13"))
        assertFalse(differs("America/New_York", "2027-03-15"))
    }
}
