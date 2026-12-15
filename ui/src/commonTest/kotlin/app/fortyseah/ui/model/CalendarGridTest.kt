package app.fortyseah.ui.model

import app.fortyseah.engine.Engine
import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.engine.time.KosherZmanim
import app.fortyseah.engine.time.hebrewMonthDays
import app.fortyseah.engine.time.plusDays
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.sampleCycle
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.testing.sampleSighting
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.JewishCalendar
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateRange
import kotlinx.datetime.YearMonth
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class CalendarGridTest {
    private val tz = brooklyn.timeZone
    private val settings = Presets.chassidish
    private val zmanim = KosherZmanim(settings.time)

    private val entries = sampleCycle().entries

    private fun timeline(
        list: List<Entry>,
        range: LocalDateRange = gridRange(YearMonth(2026, 12).days),
    ) = Engine.computeTimeline(list, settings, brooklyn, range.start, range.endInclusive)

    private fun grid(month: YearMonth): MonthGrid {
        val timeline = timeline(entries, gridRange(month.days))
        return spanGrid(month.days, false, timeline, tz, LocalDate(2026, 12, 12), zmanim::hebrewDate, { null })
    }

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
    fun theSightingDayIsShadedFromTheTimeOfTheSighting() {
        val g = grid(YearMonth(2026, 12))
        val sunday = g.weeks.first().first()
        val shade = sunday.shades.single()
        assertEquals(Tint.NIDDAH, shade.tint)
        // 10:00 AM is 10/24 of the way across the square.
        assertEquals(10f / 24f, shade.start, 0.001f)
        assertEquals(1f, shade.end)
    }

    @Test
    fun theHefsekDayTurnsFromNiddahToTheSevenDays() {
        val thursday = grid(YearMonth(2026, 12)).weeks.flatten().first { it.date == LocalDate(2026, 12, 3) }
        assertEquals(listOf(Tint.NIDDAH, Tint.SEVEN_DAYS), thursday.shades.map { it.tint })
        assertEquals(thursday.shades[0].end, thursday.shades[1].start)
    }

    @Test
    fun afterTheMikvahTheDaysAreUnshadedUntilAnOnah() {
        val g = grid(YearMonth(2026, 12))
        val monday = g.weeks.flatten().first { it.date == LocalDate(2026, 12, 14) }
        assertTrue(monday.shades.isEmpty())
        // Onah beinonis: day 30 from the sighting is Monday 2026-12-28, day onah.
        val onahDay = g.weeks.flatten().first { it.date == LocalDate(2026, 12, 28) }
        assertTrue(onahDay.shades.any { it.tint == Tint.ONAH })
    }

    @Test
    fun anOnahStaysTintedUntilItsBedikah() {
        // Onah beinonis, around day 30 from the sighting: the day after its last onah stays tinted until a bedikah.
        val now = Instant.parse("2027-01-02T17:00:00Z")

        fun tints(
            list: List<Entry>,
            date: LocalDate,
        ) = dayShades(date, timeline(list), tz, now).map { it.tint }.toSet()
        val last = timeline(entries).onahs.last { it.bedikah != null }
        val ended = last.end.toLocalDateTime(tz)
        val after = ended.date.plusDays(1)
        assertEquals(setOf(Tint.ONAH), tints(entries, after), "no bedikah yet: up to now")
        val checked = sampleCycle().apply { bedikah("${(last.end + 1.hours).toLocalDateTime(tz)}") }.entries
        assertEquals(emptySet(), tints(checked, after), "the bedikah ends it")
    }

    @Test
    fun aShailahAskedWhilePermittedIsHatchedUpToNow() {
        val list = sampleCycle().apply { shailah("2026-12-15T10:00") }.entries
        val month = YearMonth(2026, 12)
        val timeline = timeline(list)
        val now = Instant.parse("2026-12-16T17:00:00Z")
        val grid = spanGrid(month.days, false, timeline, tz, LocalDate(2026, 12, 16), zmanim::hebrewDate, { null }, now)
        val cells = grid.weeks.flatten().associateBy { it.date }
        assertTrue(cells.getValue(LocalDate(2026, 12, 15)).pending.isNotEmpty())
        val today = cells.getValue(LocalDate(2026, 12, 16)).pending
        assertTrue(today.single().endInclusive < 1f, "up to now")
        assertTrue(cells.getValue(LocalDate(2026, 12, 17)).pending.isEmpty())
    }

    @Test
    fun clipKeepsOnlyThePartInsideTheDay() {
        val start = LocalDate(2026, 12, 14).atStartOfDayIn(tz)
        val end = LocalDate(2026, 12, 15).atStartOfDayIn(tz)
        assertNull(clip(end, null, start, end))
        assertEquals(0f..1f, clip(start, null, start, end))
        assertNotNull(clip(Instant.parse("2026-12-14T17:00:00Z"), Instant.parse("2026-12-15T12:00:00Z"), start, end))
    }

    @Test
    fun dayCountsAndIntervals() {
        val more = sampleCycle().apply { sighting("2026-12-27T10:00") }.entries
        val timeline =
            timeline(more, LocalDate(2026, 11, 1)..LocalDate(2027, 1, 10))
        val counts = assertNotNull(dayCounts(LocalDate(2026, 12, 29), timeline.vestStarts))
        assertEquals(3, counts.sinceSighting)
        assertEquals(LocalDate(2026, 12, 27), counts.sightingDate)
        // Both days counted, as the engine counts a haflagah (p. 65).
        assertEquals(listOf(29), counts.intervals)

        // A stain answered niddah begins a period, but the count stays with the sighting, as onah beinonis does.
        val stain = sampleCycle().apply { shailah("2026-12-20T10:00", ShailahOutcome.NIDDAH) }.entries
        val counted = timeline(stain, LocalDate(2026, 11, 1)..LocalDate(2026, 12, 31))
        assertEquals(
            LocalDate(2026, 11, 29),
            assertNotNull(dayCounts(LocalDate(2026, 12, 22), counted.vestStarts)).sightingDate,
        )

        // A sighting in the seven days starts a period of its own for vestos.
        val restart = sampleSeparation().apply { sighting("2026-12-06T10:00") }.entries
        val again = timeline(restart, LocalDate(2026, 11, 1)..LocalDate(2026, 12, 10))
        assertEquals(
            listOf(8),
            assertNotNull(dayCounts(LocalDate(2026, 12, 7), again.vestStarts)).intervals,
        )
    }

    @Test
    fun whyNamesTheRuleAndTheSighting() {
        val timeline =
            timeline(entries, LocalDate(2026, 12, 27)..LocalDate(2026, 12, 29))
        val dates = entries.associate { it.id to LocalDate(2026, 11, 29) }
        val onahs = onahsOn(LocalDate(2026, 12, 28), timeline.onahs, tz) { dates[it] }
        val why = onahs.flatMap { it.why }
        assertTrue(why.contains(WhyLine.OnahBeinonis(30, LocalDate(2026, 11, 29))), "$why")
    }

    @Test
    fun withNoMikvahEnteredTheFutureIsDrawnAsIfSheWent() {
        // The same cycle, but no mikvah entered: mikvah night was Thursday, Dec 10.
        val noMikvah = sampleSeparation().entries
        val month = YearMonth(2026, 12)
        val timeline = timeline(noMikvah)
        // The projection has the mikvah on mikvah night.
        val projection = timeline(sampleCycle().entries)
        val now = Instant.parse("2026-12-12T17:00:00Z")

        fun shades(
            date: LocalDate,
            at: Instant?,
        ) = dayShades(date, timeline, tz, at, projection)
        // Days already past mikvah night stay amber; today is amber up to now; the future is clear.
        assertEquals(listOf(Shade(0f, 1f, Tint.SEVEN_DAYS)), shades(LocalDate(2026, 12, 11), now))
        val today = shades(LocalDate(2026, 12, 12), now).single()
        assertEquals(Tint.SEVEN_DAYS, today.tint)
        assertTrue(today.end < 1f)
        assertTrue(shades(LocalDate(2026, 12, 14), now).none { it.tint == Tint.SEVEN_DAYS })
        // Without a time, the engine's open-ended separation is drawn as it is.
        assertEquals(listOf(Shade(0f, 1f, Tint.SEVEN_DAYS)), shades(LocalDate(2026, 12, 14), null))
        // Before mikvah night, the future is clear from mikvah night on.
        val before = Instant.parse("2026-12-08T17:00:00Z")
        assertTrue(shades(LocalDate(2026, 12, 12), before).none { it.tint == Tint.SEVEN_DAYS })
    }

    @Test
    fun theDaysAheadFollowTheProjectionAndThePastWhatWasEntered() {
        // A sighting Sunday, Nov 29 and nothing after; now is Tuesday, Dec 1.
        val sighting = sampleSighting().entries
        // The projection: the hefsek and the mikvah on time.
        val projected = sampleCycle().entries
        val actual = timeline(sighting)
        val projection = timeline(projected)
        val now = Instant.parse("2026-12-01T17:00:00Z")

        fun tints(date: LocalDate) = dayShades(date, actual, tz, now, projection).map { it.tint }.toSet()
        assertEquals(setOf(Tint.NIDDAH), tints(LocalDate(2026, 11, 30)))
        // Crimson up to the projected hefsek, then the seven days, then clear after mikvah night.
        assertEquals(setOf(Tint.NIDDAH), tints(LocalDate(2026, 12, 2)))
        assertEquals(setOf(Tint.SEVEN_DAYS), tints(LocalDate(2026, 12, 6)))
        assertTrue(Tint.NIDDAH !in tints(LocalDate(2026, 12, 15)) && Tint.SEVEN_DAYS !in tints(LocalDate(2026, 12, 15)))
        // Without a projection the open niddah runs on.
        assertEquals(
            setOf(Tint.NIDDAH),
            dayShades(LocalDate(2026, 12, 15), actual, tz, now).map { it.tint }.toSet(),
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
        val timeline = timeline(entries, gridRange(days))
        val grid =
            spanGrid(days, true, timeline, tz, LocalDate(2026, 12, 12), zmanim::hebrewDate, {
                zmanim.parsha(it, inIsrael = false)
            })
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
        val niddah = Shade(0f, 0.76f, Tint.NIDDAH)
        val seven = Shade(0.76f, 1f, Tint.SEVEN_DAYS)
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
        val onah = Shade(0.68f, 1f, Tint.ONAH)
        assertEquals(
            BandEnds(start = true, end = false),
            bandEnds(listOf(onah), onah, weekStart = false, weekEnd = false),
        )
        val ending = Shade(0f, 0.3f, Tint.ONAH)
        assertEquals(
            BandEnds(start = false, end = true),
            bandEnds(listOf(ending), ending, weekStart = false, weekEnd = false),
        )
    }
}
