package app.fortyseah.engine.facts

import app.fortyseah.engine.Engine
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.SeparatedBy
import app.fortyseah.engine.time.HalachicClock
import app.fortyseah.engine.time.plusDays
import app.fortyseah.testing.History
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.testing.sampleSighting
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** The snapshot screens read. The histories are synthetic. */
class SnapshotTest {
    private val settings = Presets.of(PresetId.CHASSIDISH)
    private val clock = HalachicClock(settings.time)

    private fun snapshot(
        history: History,
        now: String,
    ) = Engine.snapshot(history.entries, settings, brooklyn, history.at(now), clock)

    @Test
    fun theDayIsNamedAsPeopleSayIt() {
        // Monday Dec 7 at 9 PM is still Monday, though the Hebrew date has moved on at sunset.
        val monday = snapshot(History(), "2026-12-07T21:00").today
        assertEquals(DayName.Weekday(DayOfWeek.MONDAY), monday.dayName)
        assertEquals(clock.hebrewDate(LocalDate(2026, 12, 8)), monday.hebrewDate)
        // Friday Dec 11: Shabbos from candle lighting, Motzei Shabbos from nightfall Saturday until midnight.
        val friday = clock.boundaries(LocalDate(2026, 12, 11), brooklyn)
        val before = Engine.snapshot(emptyList(), settings, brooklyn, friday.candleLighting - 1.minutes, clock)
        assertEquals(DayName.Weekday(DayOfWeek.FRIDAY), before.today.dayName)
        val lit = Engine.snapshot(emptyList(), settings, brooklyn, friday.candleLighting + 1.minutes, clock)
        assertEquals(DayName.Shabbos, lit.today.dayName)
        val end = clock.boundaries(LocalDate(2026, 12, 12), brooklyn).nightfall
        val last = Engine.snapshot(emptyList(), settings, brooklyn, end - 1.minutes, clock)
        assertEquals(DayName.Shabbos, last.today.dayName)
        assertEquals(DayName.MotzeiShabbos, snapshot(History(), "2026-12-12T23:00").today.dayName)
        assertEquals(DayName.Weekday(DayOfWeek.SUNDAY), snapshot(History(), "2026-12-13T00:30").today.dayName)
    }

    @Test
    fun theDayCardFilesEntriesAndBedikosByTheEnginesDay() {
        // Synthetic: day 1 of the seven days is Friday Dec 4; a bedikah after its sunset is too late for it.
        val history = sampleSeparation().apply { bedikah("2026-12-04T09:00") }
        val late = history.bedikah("2026-12-04T18:00")
        val day = snapshot(history, "2026-12-05T12:00").day(LocalDate(2026, 12, 4))
        val bedikos = assertNotNull(day.sevenDay).bedikos
        assertEquals(1, day.sevenDay?.day)
        assertEquals(listOf(false, true), bedikos.map { it.timing.afterSunset })
        assertTrue(late.id in day.entryIds)
    }

    @Test
    fun todayShowsTheBedikosOfTheDayOrThoseAnOnahCallsFor() {
        val seven = snapshot(sampleSeparation(), "2026-12-06T10:00").today
        assertEquals(3, seven.sevenDay?.day)
        assertNull(seven.afterOnah)
        assertNull(snapshot(sampleSighting(), "2026-12-01T10:00").today.sevenDay)
    }

    @Test
    fun theCalendarAheadDrawsTheNextStepsOnTime() {
        // A sighting and nothing after: the days ahead show the hefsek and the mikvah on time.
        val ahead = snapshot(sampleSighting(), "2026-12-01T12:00")
        assertEquals(listOf(SeparatedBy.SEVEN_DAYS), ahead.tints(LocalDate(2026, 12, 6)).shades.map { it.by })
        assertTrue(ahead.tints(LocalDate(2026, 12, 15)).shades.isEmpty())
    }

    @Test
    fun aPastPeriodIsClosedByItsLikelyHefsekAndMikvah() {
        val history = History().apply { sighting("2026-11-01T10:00") }
        val start = history.entries.single().at
        val limit = Instant.parse("2026-12-20T12:00:00Z")
        val steps = snapshot(history, "2026-12-20T12:00").closing(start, limit, fitsOnly = true)
        assertEquals(listOf(EntryType.HEFSEK, EntryType.MIKVAH), steps.map { it.first })
        assertTrue(steps.first().second < steps.last().second)
    }

    @Test
    fun theDayCardFilesAHefsekOrMikvahOnTheDayItIsFor() {
        // Synthetic: a mikvah at 00:30 belongs to the evening before, as the entry screen shows it.
        val history = sampleSeparation()
        val mikvah = history.mikvah("2026-12-11T00:30")
        val snapshot = snapshot(history, "2026-12-12T12:00")
        assertTrue(mikvah.id in snapshot.day(LocalDate(2026, 12, 10)).entryIds)
        assertTrue(mikvah.id !in snapshot.day(LocalDate(2026, 12, 11)).entryIds)
    }

    @Test
    fun afterTheMikvahTodayHasNothingToCheckOffWhileTheCardKeepsItsRecord() {
        // Synthetic: mikvah night is the evening of day 7, Thursday Dec 10; once she has gone, Today shows no ticks.
        val history = sampleSeparation().apply { mikvah("2026-12-10T19:00") }
        val snapshot = snapshot(history, "2026-12-10T20:00")
        assertNull(snapshot.today.sevenDay)
        assertEquals(7, snapshot.day(LocalDate(2026, 12, 10)).sevenDay?.day)
    }

    @Test
    fun everyMonthsTintsMatchARunOverItsOwnWeeks() {
        // Synthetic: two years of regular cycles, the last ended with a mikvah, so nothing is projected ahead.
        val history = History()
        var date = LocalDate(2025, 1, 5)
        var n = 0
        while (date < LocalDate(2026, 11, 20)) {
            history.sighting("${date}T${(8 + n % 12).toString().padStart(2, '0')}:00")
            history.hefsek("${date.plusDays(5)}T14:00")
            history.mikvah("${date.plusDays(12)}T21:00")
            date = date.plusDays(26 + n % 6)
            n++
        }
        val now = Instant.parse("2026-12-13T04:00:00Z")
        val snapshot = Engine.snapshot(history.entries, settings, brooklyn, now, clock)
        // A year each way puts months at every place in the snapshot's windows.
        for (offset in -12..12) {
            val days = YearMonth(2026, 12).plus(offset, DateTimeUnit.MONTH).days
            val alone =
                Engine.computeTimeline(
                    history.entries,
                    settings,
                    brooklyn,
                    days.start,
                    days.endInclusive,
                    clock,
                )
            for (day in days) assertEquals(dayTints(day, alone, brooklyn.timeZone, now), snapshot.tints(day), "$day")
        }
    }
}
