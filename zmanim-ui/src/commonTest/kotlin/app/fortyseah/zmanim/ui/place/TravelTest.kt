package app.fortyseah.zmanim.ui.place

import kotlinx.datetime.TimeZoneContext
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the travel window calls a time zone. */
class TravelTest {
    @Test
    fun aZoneIsNamedForItsCity() {
        assertEquals("New York", zoneCity(TimeZoneContext.System.get("America/New_York")))
        assertEquals("London", zoneCity(TimeZoneContext.System.get("Europe/London")))
    }
}
