package app.fortyseah.engine.place

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlaceTest {
    @Test
    fun acceptsARegionTimeZone() {
        val place = Place(40.65, -73.95, "America/New_York")
        assertEquals("America/New_York", place.timeZone.id)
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
        assertFailsWith<IllegalArgumentException> { Place(0.0, 0.0, "Europe/London", elevationMeters = -1.0) }
        assertFailsWith<IllegalArgumentException> { Place(0.0, 0.0, "+02:00") }
    }
}
