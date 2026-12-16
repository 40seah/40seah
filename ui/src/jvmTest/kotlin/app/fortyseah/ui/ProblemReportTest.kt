package app.fortyseah.ui

import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.freshStore
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

/** A tester's report sends places to the town, unless asked for exact ones (ADR 0049). Synthetic history. */
class ProblemReportTest {
    private val near = Place(40.6350, -73.9900, "America/New_York", "Home street")
    private val town = Place(40.63399, -73.99681, "America/New_York", "Borough Park, NY")

    private fun report(
        at: Place,
        exact: Boolean,
    ): String {
        val clock = TestClock(Instant.parse("2026-11-20T17:00:00Z"))
        val store = freshStore(clock)
        store.entries.add(EntryType.SIGHTING, Instant.parse("2026-11-01T16:00:00Z"), at, id = "sighting-1")
        val model = AppModel(store, clock = clock).apply { currentPlace = at }
        return runBlocking { model.report(exact).text("The onah looks wrong", "en") }
    }

    private fun String.section(title: String) = substringAfter("== $title\n").substringBefore("\n\n==")

    @Test
    fun placesGoToTheNearestTownBeforeAnythingIsWorkedOut() {
        val text = report(near, exact = false)
        assertFalse("40.635" in text || "Home street" in text, text)
        assertTrue("Borough Park" in text.section("Records"), text)
        assertTrue("last-place = $town" in text.section("Settings"), text)
        assertTrue("Status: Status(kind=NIDDAH" in text && "Made: 2026-11-20T17:00:00Z" in text, text)
        // The times are the town's, as if she lived there, so they give away no more than the records.
        assertEquals(report(town, exact = true).section("Worked out"), text.section("Worked out"))
    }

    @Test
    fun exactPlacesOnlyWhenAsked() {
        val records = report(near, exact = true).section("Records")
        assertTrue("40.635" in records && "Home street" in records, records)
    }
}
