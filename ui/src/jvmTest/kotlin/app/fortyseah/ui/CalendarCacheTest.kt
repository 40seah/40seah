package app.fortyseah.ui

import app.fortyseah.engine.Engine
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.time.HalachicClock
import app.fortyseah.engine.time.KosherZmanim
import app.fortyseah.engine.time.plusDays
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.freshStore
import app.fortyseah.ui.model.Action
import app.fortyseah.ui.model.MonthGrid
import app.fortyseah.ui.model.gridRange
import app.fortyseah.ui.model.spanGrid
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertSame
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/**
 * The calendar draws each month from one engine run over a window of months, kept until something changes. A
 * month must come out the same as from a run over its own weeks alone, wherever it falls in the window.
 */
class CalendarCacheTest {
    private val clock = TestClock(Instant.parse("2026-12-13T04:00:00Z"))
    private val store = freshStore(clock)
    private val model = AppModel(store, clock = clock).also { it.currentPlace = brooklyn }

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

    /** The month as the calendar drew it before the shared run: the engine over the month's own weeks. */
    private fun alone(days: ClosedRange<LocalDate>): MonthGrid {
        val now = clock.now()
        val settings = model.halachic()
        val range = gridRange(days)
        val timeline =
            Engine.computeTimeline(store.entries.forEngine(), settings, brooklyn, range.start, range.endInclusive)
        val halachicClock = HalachicClock(settings.time)
        val parshas = KosherZmanim(settings.time)
        return spanGrid(
            days,
            false,
            timeline,
            brooklyn.timeZone,
            now.toLocalDateTime(brooklyn.timeZone).date,
            halachicClock::hebrewDate,
            { parshas.parsha(it, false) },
            now = now,
        )
    }

    @Test
    fun everyMonthMatchesARunOverItsOwnWeeks() {
        val now = clock.now()
        // Paging a year each way from this month puts months at every place in the shared runs' windows.
        for (offset in -12..12) {
            val month = YearMonth(2026, 12).plus(offset, DateTimeUnit.MONTH)
            assertEquals(alone(month.days), model.month(offset, hebrew = false, now), "$month")
        }
    }

    @Test
    fun aMonthIsWorkedOutOnceUntilSomethingChanges() {
        val now = clock.now()
        val first = model.month(0, hebrew = false, now)
        assertSame(first, model.month(0, hebrew = false, now))

        model.press(Action.SIGHTING)
        model.entry.submit()
        assertNotEquals(first, model.month(0, hebrew = false, now))
    }
}
