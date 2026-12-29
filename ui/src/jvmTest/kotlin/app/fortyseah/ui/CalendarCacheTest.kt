package app.fortyseah.ui

import app.fortyseah.calendar.ui.model.monthAt
import app.fortyseah.engine.facts.Action
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.freshStore
import app.fortyseah.ui.model.Flag
import app.fortyseah.zmanim.plusDays
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertNotEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/**
 * The calendar keeps each month it drew until something changes. That a month's tints match a run over its own
 * weeks alone, wherever it falls in the engine's window, is checked in the engine (`SnapshotTest`).
 */
class CalendarCacheTest {
    private val clock = TestClock(Instant.parse("2026-12-14T04:00:00Z"))
    private val store = freshStore(clock)
    private val model = AppModel(store, clock = clock).also { it.locations.chooseDefaultPlace(brooklyn) }

    init {
        // A synthetic history: two years of regular cycles, the last ended with a mikvah, so no hefsek is due.
        val tz = brooklyn.timeZone
        var date = LocalDate(2025, 1, 5)
        var n = 0
        while (date < LocalDate(2026, 11, 20)) {
            fun at(
                days: Int,
                hour: Int,
            ) = date.plusDays(days).atStartOfDayIn(tz) + hour.hours
            store.entries.add(EntryType.SIGHTING, at(0, 8 + n % 12), brooklyn)
            store.entries.add(EntryType.HEFSEK, at(5, 14), brooklyn)
            for (d in 6..12) store.entries.add(EntryType.BEDIKAH, at(d, 8), brooklyn)
            store.entries.add(EntryType.MIKVAH, at(12, 21), brooklyn)
            date = date.plusDays(26 + n % 6)
            n++
        }
    }

    @Test
    fun aMonthIsWorkedOutOnceUntilSomethingChanges() {
        val now = clock.now()
        val days = monthAt(brooklyn.dateOf(now), 0, hebrew = false)
        val first = model.calendar.month(days, now)
        assertSame(first, model.calendar.month(days, now))
        val revision = model.revision
        model.setFlag(Flag.TERMS_HINTED, true)
        assertTrue(model.revision > revision, "screens read again")
        assertSame(first, model.calendar.month(days, now), "a hint changes nothing in the calendar")

        model.entry.press(Action.SIGHTING)
        model.entry.submit()
        assertNotEquals(first, model.calendar.month(days, now))
    }
}
