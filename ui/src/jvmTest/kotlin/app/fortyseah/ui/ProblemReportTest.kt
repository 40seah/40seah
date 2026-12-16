package app.fortyseah.ui

import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.freshStore
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

/** A tester's report sends places to the city, unless asked for exact ones (ADR 0049). Synthetic history. */
class ProblemReportTest {
    private val near = Place(40.6350, -73.9900, "America/New_York", "Home street")

    private fun report(exact: Boolean): String {
        val clock = TestClock(Instant.parse("2026-11-20T17:00:00Z"))
        val store = freshStore(clock)
        store.entries.add(EntryType.SIGHTING, Instant.parse("2026-11-01T16:00:00Z"), near)
        val model = AppModel(store, clock = clock).apply { currentPlace = near }
        return runBlocking { model.report(exact).text("The onah looks wrong", "en") }
    }

    @Test
    fun placesGoToTheNearestCity() {
        val text = report(exact = false)
        assertFalse("40.635" in text || "Home street" in text, text)
        assertTrue("Borough Park" in text.substringAfter("== Records").substringBefore("== Worked out"), text)
        assertTrue("last-place = Place(latitude=40.63399" in text, text)
        assertTrue("Status: Status(kind=NIDDAH" in text && "Made: 2026-11-20T17:00:00Z" in text, text)
    }

    @Test
    fun exactPlacesOnlyWhenAsked() {
        val text = report(exact = true)
        val records = text.substringAfter("== Records").substringBefore("== Worked out")
        assertTrue("40.635" in records && "Home street" in records, text)
    }
}
