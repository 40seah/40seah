package app.fortyseah.engine.facts

import app.fortyseah.engine.Engine
import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.SeparatedBy
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.engine.rules.hefsekDeadline
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.chassidishClock
import app.fortyseah.testing.sampleCycle
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.testing.sampleSighting
import app.fortyseah.zmanim.civilDays
import app.fortyseah.zmanim.plusDays
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** The calendar's tints and the day card's onahs, from the engine. */
class TintsTest {
    private val tz = brooklyn.timeZone
    private val settings = Presets.of(PresetId.CHASSIDISH)
    private val entries = sampleCycle().entries

    private fun timeline(
        list: List<Entry>,
        range: ClosedRange<LocalDate> = LocalDate(2026, 11, 29)..LocalDate(2027, 1, 2),
    ) = Engine.computeTimeline(list, settings, brooklyn, range.start, range.endInclusive, left = emptyList())

    @Test
    fun theSightingDayIsShadedFromTheTimeOfTheSighting() {
        val shade = dayShades(LocalDate(2026, 11, 29), timeline(entries), tz).single()
        assertEquals(SeparatedBy.NIDDAH, shade.by)
        // 10:00 AM is 10/24 of the way across the square.
        assertEquals(10f / 24f, shade.start, 0.001f)
        assertEquals(1f, shade.end)
    }

    @Test
    fun theHefsekDayTurnsFromNiddahToTheSevenDays() {
        val thursday = dayShades(LocalDate(2026, 12, 3), timeline(entries), tz)
        assertEquals(listOf(SeparatedBy.NIDDAH, SeparatedBy.SEVEN_DAYS), thursday.map { it.by })
        assertEquals(thursday[0].end, thursday[1].start)
    }

    @Test
    fun fromTheFirstHefseksDeadlineTheDaysAwaitItUntilItIsMade() {
        // Made on Sunday, Dec 6: the first day for it was Thursday, Dec 3, until sunset.
        val timeline = timeline(sampleSeparation("2026-12-06T15:00").entries)

        fun shades(day: Int) = dayShades(LocalDate(2026, 12, day), timeline, tz)
        assertEquals(listOf(Shade(0f, 1f, SeparatedBy.NIDDAH)), shades(2))
        val first = shades(3)
        assertEquals(listOf(SeparatedBy.NIDDAH, SeparatedBy.AWAITING_HEFSEK), first.map { it.by })
        val (start, end) = LocalDate(2026, 12, 3).civilDays(tz)
        val deadline = chassidishClock.hefsekDeadline(LocalDate(2026, 12, 3), brooklyn)
        assertEquals(clip(deadline, null, start, end), first[1].start..first[1].end)
        assertEquals(first[0].end, first[1].start)
        assertEquals(listOf(Shade(0f, 1f, SeparatedBy.AWAITING_HEFSEK)), shades(5))
        assertEquals(listOf(SeparatedBy.AWAITING_HEFSEK, SeparatedBy.SEVEN_DAYS), shades(6).map { it.by })
    }

    @Test
    fun aHefsekInItsTimeOnTheFirstDayIsNeverAwaited() {
        val days = LocalDate(2026, 11, 29)..LocalDate(2026, 12, 12)
        val timeline = timeline(entries, days)
        val shades = days.flatMap { dayShades(it, timeline, tz) }
        assertTrue(shades.isNotEmpty() && shades.none { it.by == SeparatedBy.AWAITING_HEFSEK })
    }

    @Test
    fun aSightingInTheSevenDaysAwaitsAHefsekFromThatDaysDeadline() {
        val restarted = timeline(sampleSeparation().apply { sighting("2026-12-06T10:00") }.entries)
        val day = dayShades(LocalDate(2026, 12, 6), restarted, tz)
        assertEquals(
            listOf(SeparatedBy.SEVEN_DAYS, SeparatedBy.NIDDAH, SeparatedBy.AWAITING_HEFSEK),
            day.map { it.by },
        )
    }

    @Test
    fun aSightingPastItsDaysDeadlineAwaitsAHefsekFromTheNextDays() {
        // Friday, Dec 4, after candle lighting and before sunset: the next deadline is Shabbos's sunset.
        val late = timeline(sampleSeparation().apply { sighting("2026-12-04T16:20") }.entries)
        val friday = dayShades(LocalDate(2026, 12, 4), late, tz)
        assertEquals(listOf(SeparatedBy.SEVEN_DAYS, SeparatedBy.NIDDAH), friday.map { it.by })
        assertEquals(
            chassidishClock.hefsekDeadline(LocalDate(2026, 12, 5), brooklyn),
            late.separatedSpans.single { it.by == SeparatedBy.AWAITING_HEFSEK }.start,
        )
    }

    @Test
    fun afterTheMikvahTheDaysAreUnshadedUntilAnOnah() {
        assertTrue(dayShades(LocalDate(2026, 12, 14), timeline(entries), tz).isEmpty())
        // Onah beinonis: day 30 from the sighting is Monday 2026-12-28, day onah.
        assertTrue(dayShades(LocalDate(2026, 12, 28), timeline(entries), tz).any { it.by == SeparatedBy.ONAH })
    }

    @Test
    fun aShailahAskedWhilePermittedIsHatchedUpToNow() {
        val timeline = timeline(sampleCycle().apply { shailah("2026-12-15T10:00") }.entries)
        val now = Instant.parse("2026-12-16T17:00:00Z")
        assertTrue(dayTints(LocalDate(2026, 12, 15), timeline, tz, now).pending.isNotEmpty())
        assertTrue(dayTints(LocalDate(2026, 12, 16), timeline, tz, now).pending.single().endInclusive < 1f, "up to now")
        assertTrue(dayTints(LocalDate(2026, 12, 17), timeline, tz, now).pending.isEmpty())
    }

    @Test
    fun theRingIsOnTheDayWhoseCardListsTheBedikah() {
        // At 1 AM on Friday, a try of Thursday for the hefsek, but an entry of Friday.
        val history = sampleSighting().apply { bloodOnBedikah("2026-12-04T01:00") }
        val snapshot = history.snapshot(history.at("2026-12-04T09:00"))
        for (day in 3..5) {
            val date = LocalDate(2026, 12, day)
            assertEquals(snapshot.day(date).entryIds.any(), snapshot.tints(date).bedikahNotClean, "$date")
        }
    }

    /** Synthetic: a cycle with its hefsek on the second day for it, and a question on most kinds of days. */
    @Test
    fun aBedikahAnsweredNiddahHasARing() {
        val history =
            sampleSeparation("2026-12-05T15:00").apply {
                bloodOnBedikah("2026-12-04T15:00")
                add(EntryType.SHAILAH, "2026-12-07T09:00", ShailahOutcome.CONTINUE, aboutBedikah = true)
                bloodOnBedikah("2026-12-08T09:00")
                spotting("2026-12-09T09:00", ShailahOutcome.NIDDAH)
                add(EntryType.SHAILAH, "2026-12-10T09:00", aboutBedikah = true)
                hefsek("2026-12-13T15:00")
                mikvah("2026-12-20T20:00")
                bloodOnBedikah("2026-12-28T09:00")
            }
        val snapshot = history.snapshot(history.at("2027-01-02T12:00"))
        assertEquals(listOf(4, 8, 28), (1..31).filter { snapshot.tints(LocalDate(2026, 12, it)).bedikahNotClean })
    }

    @Test
    fun anOnahStaysTintedUntilItsBedikah() {
        // Onah beinonis, around day 30 from the sighting: the day after its last onah stays tinted until a bedikah.
        val now = Instant.parse("2027-01-02T17:00:00Z")

        fun tints(
            list: List<Entry>,
            date: LocalDate,
        ) = dayShades(date, timeline(list), tz, now).map { it.by }.toSet()
        val last = timeline(entries).onahs.last { it.bedikah != null }
        val ended = last.end.toLocalDateTime(tz)
        val after = ended.date.plusDays(1)
        assertEquals(setOf(SeparatedBy.ONAH), tints(entries, after), "no bedikah yet: up to now")
        val checked = sampleCycle().apply { bedikah("${(last.end + 1.hours).toLocalDateTime(tz)}") }.entries
        assertEquals(emptySet(), tints(checked, after), "the bedikah ends it")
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
        val timeline = timeline(noMikvah)
        // The projection has the mikvah on mikvah night.
        val projection = timeline(sampleCycle().entries)
        val now = Instant.parse("2026-12-12T17:00:00Z")

        fun shades(
            date: LocalDate,
            at: Instant?,
        ) = dayShades(date, timeline, tz, at, projection)
        // Days already past mikvah night stay amber; today is amber up to now; the future is clear.
        assertEquals(listOf(Shade(0f, 1f, SeparatedBy.SEVEN_DAYS)), shades(LocalDate(2026, 12, 11), now))
        val today = shades(LocalDate(2026, 12, 12), now).single()
        assertEquals(SeparatedBy.SEVEN_DAYS, today.by)
        assertTrue(today.end < 1f)
        assertTrue(shades(LocalDate(2026, 12, 14), now).none { it.by == SeparatedBy.SEVEN_DAYS })
        // Without a time, the engine's open-ended separation is drawn as it is.
        assertEquals(listOf(Shade(0f, 1f, SeparatedBy.SEVEN_DAYS)), shades(LocalDate(2026, 12, 14), null))
        // Before mikvah night, the future is clear from mikvah night on.
        val before = Instant.parse("2026-12-08T17:00:00Z")
        assertTrue(shades(LocalDate(2026, 12, 12), before).none { it.by == SeparatedBy.SEVEN_DAYS })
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

        fun tints(date: LocalDate) = dayShades(date, actual, tz, now, projection).map { it.by }.toSet()
        assertEquals(setOf(SeparatedBy.NIDDAH), tints(LocalDate(2026, 11, 30)))
        // Crimson up to the projected hefsek, then the seven days, then clear after mikvah night.
        assertEquals(setOf(SeparatedBy.NIDDAH), tints(LocalDate(2026, 12, 2)))
        assertEquals(setOf(SeparatedBy.SEVEN_DAYS), tints(LocalDate(2026, 12, 6)))
        assertTrue(
            SeparatedBy.NIDDAH !in tints(LocalDate(2026, 12, 15)) &&
                SeparatedBy.SEVEN_DAYS !in tints(LocalDate(2026, 12, 15)),
        )
        // Without a projection the wait for a hefsek runs on.
        assertEquals(
            setOf(SeparatedBy.AWAITING_HEFSEK),
            dayShades(LocalDate(2026, 12, 15), actual, tz, now).map { it.by }.toSet(),
        )
    }
}
