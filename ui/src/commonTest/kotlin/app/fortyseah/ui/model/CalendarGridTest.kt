package app.fortyseah.ui.model

import app.fortyseah.engine.Engine
import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.time.KosherZmanim
import app.fortyseah.engine.time.hebrewMonthDays
import app.fortyseah.engine.time.plusDays
import app.fortyseah.testing.TestPlaces.brooklyn
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.JewishCalendar
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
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

    private fun entry(
        type: EntryType,
        at: String,
    ) = Entry("$type-$at", type, Instant.parse(at), brooklyn)

    // Sighting Sunday 2026-11-29 at 10 AM; hefsek Thursday 2026-12-03 at 3 PM; mikvah Thursday 2026-12-10 at 8 PM.
    private val entries =
        listOf(
            entry(EntryType.SIGHTING, "2026-11-29T15:00:00Z"),
            entry(EntryType.HEFSEK, "2026-12-03T20:00:00Z"),
            entry(EntryType.MIKVAH, "2026-12-11T01:00:00Z"),
        )

    private fun grid(month: YearMonth): MonthGrid {
        val range = gridRange(month.days)
        val timeline = Engine.computeTimeline(entries, settings, brooklyn, range.start, range.endInclusive)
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
        val range = gridRange(YearMonth(2026, 12).days)
        val now = Instant.parse("2027-01-02T17:00:00Z")

        fun timeline(list: List<Entry>) =
            Engine.computeTimeline(list, settings, brooklyn, range.start, range.endInclusive)

        fun tints(
            list: List<Entry>,
            date: LocalDate,
        ) = dayShades(date, timeline(list), tz, now).map { it.tint }.toSet()
        val last = timeline(entries).onahs.last { it.bedikah != null }
        val ended = last.end.toLocalDateTime(tz)
        val after = ended.date.plusDays(1)
        assertEquals(setOf(Tint.ONAH), tints(entries, after), "no bedikah yet: up to now")
        val checked = entries + entry(EntryType.BEDIKAH, (last.end + 1.hours).toString())
        assertEquals(emptySet(), tints(checked, after), "the bedikah ends it")
    }

    @Test
    fun aShailahAskedWhilePermittedIsHatchedUpToNow() {
        val list = entries + entry(EntryType.SHAILAH, "2026-12-15T15:00:00Z")
        val month = YearMonth(2026, 12)
        val range = gridRange(month.days)
        val timeline = Engine.computeTimeline(list, settings, brooklyn, range.start, range.endInclusive)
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
        val more = entries + entry(EntryType.SIGHTING, "2026-12-27T15:00:00Z")
        val timeline =
            Engine.computeTimeline(more, settings, brooklyn, LocalDate(2026, 11, 1), LocalDate(2027, 1, 10))
        val counts = assertNotNull(dayCounts(LocalDate(2026, 12, 29), timeline.cycles))
        assertEquals(3, counts.sinceSighting)
        assertEquals(LocalDate(2026, 12, 27), counts.sightingDate)
        assertEquals(listOf(28), counts.intervals)
    }

    @Test
    fun whyNamesTheRuleAndTheSighting() {
        val timeline =
            Engine.computeTimeline(entries, settings, brooklyn, LocalDate(2026, 12, 27), LocalDate(2026, 12, 29))
        val dates = entries.associate { it.id to LocalDate(2026, 11, 29) }
        val onahs = onahsOn(LocalDate(2026, 12, 28), timeline.onahs, tz) { dates[it] }
        val why = onahs.flatMap { it.why }
        assertTrue(why.contains(WhyLine.OnahBeinonis(30, LocalDate(2026, 11, 29))), "$why")
    }

    @Test
    fun withNoMikvahEnteredTheFutureIsDrawnAsIfSheWent() {
        // The same cycle, but no mikvah entered: mikvah night was Thursday, Dec 10.
        val noMikvah = entries.filter { it.type != EntryType.MIKVAH }
        val month = YearMonth(2026, 12)
        val range = gridRange(month.days)
        val timeline = Engine.computeTimeline(noMikvah, settings, brooklyn, range.start, range.endInclusive)
        val now = Instant.parse("2026-12-12T17:00:00Z")

        fun shades(
            date: LocalDate,
            at: Instant?,
        ) = dayShades(date, timeline, tz, at)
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
        val sighting = entries.take(1)
        val projected = sighting + entry(EntryType.HEFSEK, "2026-12-03T20:00:00Z")
        val range = gridRange(YearMonth(2026, 12).days)
        val actual = Engine.computeTimeline(sighting, settings, brooklyn, range.start, range.endInclusive)
        val projection = Engine.computeTimeline(projected, settings, brooklyn, range.start, range.endInclusive)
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
    fun aHebrewMonthGridCarriesHebrewDaysAndTheParsha() {
        val days = hebrewMonthDays(LocalDate(2026, 12, 12), zmanim::hebrewDate)
        val range = gridRange(days)
        val timeline = Engine.computeTimeline(entries, settings, brooklyn, range.start, range.endInclusive)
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
