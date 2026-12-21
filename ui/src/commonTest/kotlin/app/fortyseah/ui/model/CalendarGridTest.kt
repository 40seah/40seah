package app.fortyseah.ui.model

import app.fortyseah.engine.Engine
import app.fortyseah.engine.facts.Shade
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.SeparatedBy
import app.fortyseah.engine.time.KosherZmanim
import app.fortyseah.engine.time.hebrewMonthDays
import app.fortyseah.engine.time.plusDays
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.sampleCycle
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.JewishCalendar
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class CalendarGridTest {
    private val tz = brooklyn.timeZone
    private val settings = Presets.of(PresetId.CHASSIDISH)
    private val zmanim = KosherZmanim(settings.time)

    private val entries = sampleCycle().entries

    /** The engine's answer on Saturday, Dec 12, whose tints the grid draws. */
    private val snapshot = Engine.snapshot(entries, settings, brooklyn, Instant.parse("2026-12-12T17:00:00Z"))

    private fun grid(month: YearMonth): MonthGrid =
        spanGrid(month.days, false, LocalDate(2026, 12, 12), zmanim::hebrewDate, { null }, snapshot::tints)

    @Test
    fun gridIsWholeWeeksFromSunday() {
        val g = grid(YearMonth(2026, 12))
        // December 2026 starts on a Tuesday and ends on a Thursday.
        assertEquals(5, g.weeks.size)
        assertTrue(g.weeks.all { it.size == 7 })
        assertEquals(
            DayOfWeek.SUNDAY,
            g.weeks
                .first()
                .first()
                .date.dayOfWeek,
        )
        assertEquals(
            LocalDate(2026, 11, 29),
            g.weeks
                .first()
                .first()
                .date,
        )
        assertTrue(
            g.weeks
                .flatten()
                .single { it.isToday }
                .date == LocalDate(2026, 12, 12),
        )
    }

    @Test
    fun hebrewMonthsRunFromTheFirstToTheLastHebrewDay() {
        // Tevet 5787 has 29 days: 1 Tevet is Friday 11 December 2026.
        val tevet = hebrewMonthDays(LocalDate(2026, 12, 12), zmanim::hebrewDate)
        assertEquals(LocalDate(2026, 12, 11)..LocalDate(2027, 1, 8), tevet)
        assertEquals(LocalDate(2027, 1, 9), hebrewMonthAt(LocalDate(2026, 12, 12), 1, zmanim::hebrewDate).start)
        assertEquals(
            LocalDate(2026, 12, 10),
            hebrewMonthAt(LocalDate(2026, 12, 12), -1, zmanim::hebrewDate).endInclusive,
        )
        assertEquals(tevet, hebrewMonthAt(LocalDate(2027, 1, 8), 0, zmanim::hebrewDate))
    }

    @Test
    fun hebrewMonthsBetweenIsTheOffsetOfTheMonthADayFallsIn() {
        val today = LocalDate(2026, 12, 12)
        assertEquals(0, hebrewMonthsBetween(today, LocalDate(2027, 1, 8), zmanim::hebrewDate))
        assertEquals(1, hebrewMonthsBetween(today, LocalDate(2027, 1, 9), zmanim::hebrewDate))
        assertEquals(-1, hebrewMonthsBetween(today, LocalDate(2026, 12, 10), zmanim::hebrewDate))
        listOf(-3, 2, 7).forEach { offset ->
            val start = hebrewMonthAt(today, offset, zmanim::hebrewDate).start
            assertEquals(offset, hebrewMonthsBetween(today, start, zmanim::hebrewDate))
        }
    }

    @Test
    fun civilMonthsCountFromTodaysMonth() {
        val today = LocalDate(2026, 12, 12)
        assertEquals(YearMonth(2027, 2).days, monthAt(today, 2, hebrew = false, zmanim::hebrewDate))
        assertEquals(-13, monthsBetween(today, LocalDate(2025, 11, 30), hebrew = false, zmanim::hebrewDate))
    }

    /** The calendar's picker offers the first day of its earliest page to the last of its latest: both reachable. */
    @Test
    fun theEdgesOfTheCalendarsReachAreItsFirstAndLastPages() {
        val today = LocalDate(2026, 12, 12)
        for (hebrew in listOf(false, true)) {
            val first = monthAt(today, -120, hebrew, zmanim::hebrewDate).start
            val last = monthAt(today, 120, hebrew, zmanim::hebrewDate).endInclusive
            assertEquals(-120, monthsBetween(today, first, hebrew, zmanim::hebrewDate), "hebrew=$hebrew")
            assertEquals(120, monthsBetween(today, last, hebrew, zmanim::hebrewDate), "hebrew=$hebrew")
            assertEquals(-121, monthsBetween(today, first.plusDays(-1), hebrew, zmanim::hebrewDate), "hebrew=$hebrew")
        }
    }

    @Test
    fun aHebrewMonthGridCarriesHebrewDaysAndTheParsha() {
        val days = hebrewMonthDays(LocalDate(2026, 12, 12), zmanim::hebrewDate)
        val grid =
            spanGrid(days, true, LocalDate(2026, 12, 12), zmanim::hebrewDate, {
                zmanim.parsha(it, inIsrael = false)
            }, snapshot::tints)
        val cells = grid.weeks.flatten()
        val first = cells.first { it.date == LocalDate(2026, 12, 11) }
        assertEquals(1, first.hebrewDay)
        assertTrue(first.inMonth)
        assertEquals(false, cells.first { it.date == LocalDate(2026, 12, 10) }.inMonth)
        assertEquals(JewishCalendar.Parsha.VAYIGASH, cells.first { it.date == LocalDate(2026, 12, 19) }.parsha)
        assertNull(cells.first { it.date == LocalDate(2026, 12, 18) }.parsha)
        assertTrue(grid.hebrew)
    }

    @Test
    fun aBandIsRoundedWhereItsStretchBeginsEndsOrMeetsTheWeeksEdge() {
        val niddah = Shade(0f, 0.76f, SeparatedBy.NIDDAH)
        val seven = Shade(0.76f, 1f, SeparatedBy.SEVEN_DAYS)
        val hefsekDay = listOf(niddah, seven)
        // Midweek the niddah band runs in from the day before and meets the seven days: square at both ends.
        assertEquals(
            BandEnds(start = false, end = false),
            bandEnds(hefsekDay, niddah, weekStart = false, weekEnd = false),
        )
        assertEquals(
            BandEnds(start = false, end = false),
            bandEnds(hefsekDay, seven, weekStart = false, weekEnd = false),
        )
        // On Shabbos the seven days' band reaches the end of the week's row, and on Sunday niddah starts one.
        assertEquals(BandEnds(start = false, end = true), bandEnds(hefsekDay, seven, weekStart = false, weekEnd = true))
        assertEquals(
            BandEnds(start = true, end = false),
            bandEnds(hefsekDay, niddah, weekStart = true, weekEnd = false),
        )
        // An onah that starts at sunset and a sighting at midday begin inside the day, with nothing before them.
        val onah = Shade(0.68f, 1f, SeparatedBy.ONAH)
        assertEquals(
            BandEnds(start = true, end = false),
            bandEnds(listOf(onah), onah, weekStart = false, weekEnd = false),
        )
        val ending = Shade(0f, 0.3f, SeparatedBy.ONAH)
        assertEquals(
            BandEnds(start = false, end = true),
            bandEnds(listOf(ending), ending, weekStart = false, weekEnd = false),
        )
    }
}
