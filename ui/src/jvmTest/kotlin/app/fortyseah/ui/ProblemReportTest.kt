package app.fortyseah.ui

import app.fortyseah.engine.rules.EntryType
import app.fortyseah.places.Place
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.freshStore
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

/** A tester's report holds the phone's own data, exact, and what it worked out there (ADR 0049). Synthetic history. */
class ProblemReportTest {
    @Test
    fun theReportHoldsTheExactRecordsSettingsAndWhatWasWorkedOut() {
        val home = Place(40.6350, -73.9900, "America/New_York", "Home street")
        val clock = TestClock(Instant.parse("2026-11-20T17:00:00Z"))
        val store = freshStore(clock)
        store.entries.add(EntryType.SIGHTING, Instant.parse("2026-11-01T16:00:37.250Z"), home, id = "sighting-1")
        val model = AppModel(store, clock = clock).apply { locations.foundPlace(home) }
        val text = runBlocking { model.records.report().text("The onah looks wrong", "en") }

        val records = text.section("Records")
        assertTrue("sighting-1" in records && "40.635" in records && "Home street" in records, records)
        assertTrue("${Instant.parse("2026-11-01T16:00:37.250Z").toEpochMilliseconds()}" in records, records)
        assertTrue("last-place = " in text.section("Settings"), text)
        assertTrue("Place: $home" in text.section("Worked out") && "Status: Status(kind=NIDDAH" in text, text)
        assertTrue("Made: 2026-11-20T17:00:00Z" in text, text)
        assertFalse("== Sharing" in text, "nothing is shared")
    }

    private fun String.section(title: String) = substringAfter("== $title\n").substringBefore("\n\n==")
}
