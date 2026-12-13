package app.fortyseah.ui.model

import app.fortyseah.engine.Engine
import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.MikvahPreparation
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.time.Onah
import app.fortyseah.engine.time.plusDays
import app.fortyseah.testing.TestPlaces.brooklyn
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class TodayViewTest {
    private val settings = Presets.standardAshkenazi

    // Sunday 2026-11-29, 10 AM in Brooklyn (day onah).
    private val sightingAt = Instant.parse("2026-11-29T15:00:00Z")

    private fun entry(
        type: EntryType,
        at: Instant,
    ) = Entry(id = "$type-$at", type = type, at = at, place = brooklyn)

    private fun view(
        entries: List<Entry>,
        now: Instant,
        settings: HalachicSettings = this.settings,
    ) = todayView(Engine.status(entries, settings, brooklyn, now), brooklyn, now)

    // A hefsek on Thursday 2026-12-03 at 3 PM, and the bedikah of day 1, Friday, so no warning is due.
    private val hefsekAndDay1 =
        listOf(
            entry(EntryType.SIGHTING, sightingAt),
            entry(EntryType.HEFSEK, Instant.parse("2026-12-03T20:00:00Z")),
            entry(EntryType.BEDIKAH, Instant.parse("2026-12-04T14:00:00Z")),
        )

    @Test
    fun noEntriesIsPermittedWithTheSightingButton() {
        val v = view(emptyList(), sightingAt)
        assertEquals(Action.SIGHTING, v.action)
        assertEquals(Tone.PERMITTED, v.tone)
        assertIs<Ring.Countdown>(v.ring)
    }

    @Test
    fun niddahCountsDaysTowardTheEarliestHefsek() {
        val v = view(listOf(entry(EntryType.SIGHTING, sightingAt)), sightingAt + 2.days)
        assertEquals(Action.HEFSEK, v.action)
        assertEquals(Ring.Segments(Tone.NIDDAH, 5, 3), v.ring)
        assertEquals(Tone.NIDDAH, v.tone)
        assertNull(v.permittedDays)
        assertEquals(StatusLine.Separated(3), v.lines[0])
        assertEquals(StatusLine.EarliestHefsek(LocalDate(2026, 12, 3)), v.lines[1])
    }

    @Test
    fun onTheEarliestDayTheHefsekDeadlineShows() {
        val v = view(listOf(entry(EntryType.SIGHTING, sightingAt)), sightingAt + 4.days)
        assertEquals(Ring.Segments(Tone.NIDDAH, 5, 5), v.ring)
        assertEquals(StatusLine.HefsekToday, v.lines[0])
        assertIs<StatusLine.HefsekBy>(v.lines[1])
    }

    @Test
    fun sevenDaysCountUpAndNameMikvahNight() {
        val v = view(hefsekAndDay1, Instant.parse("2026-12-06T15:00:00Z"))
        assertEquals(Action.MIKVAH, v.action)
        // Day 1 is Friday 2026-12-04, so Sunday is day 3.
        assertEquals(Ring.Segments(Tone.SEVEN_DAYS, 7, 3), v.ring)
        assertEquals(StatusLine.DayOfSeven(3), v.lines[0])
        assertIs<StatusLine.MikvahNight>(v.lines[1])
    }

    @Test
    fun mikvahNightDaySaysTonight() {
        // Day 7 is Thursday 2026-12-10; mikvah night is that evening.
        val v = view(hefsekAndDay1, Instant.parse("2026-12-10T15:00:00Z"))
        assertEquals(Ring.Segments(Tone.SEVEN_DAYS, 7, 7), v.ring)
        assertEquals(StatusLine.MikvahTonight, v.lines[0])
        assertIs<StatusLine.AfterNightfall>(v.lines[1])
    }

    @Test
    fun afterMikvahThePermittedRingCountsDownToTheNextOnah() {
        val entries =
            listOf(
                entry(EntryType.SIGHTING, sightingAt),
                entry(EntryType.HEFSEK, Instant.parse("2026-12-03T20:00:00Z")),
                entry(EntryType.MIKVAH, Instant.parse("2026-12-11T01:00:00Z")),
            )
        val v = view(entries, Instant.parse("2026-12-14T15:00:00Z"))
        assertEquals(Action.SIGHTING, v.action)
        val ring = assertIs<Ring.Countdown>(v.ring)
        assertTrue(ring.remaining > 0f && ring.remaining < 1f, "remaining ${ring.remaining}")
        assertEquals(Tone.PERMITTED, v.tone)
        // The status word says permitted and for how many days, so the one line is when the next onah is.
        val next = assertIs<StatusLine.NextOnah>(v.lines.single())
        val days = assertNotNull(v.permittedDays)
        assertTrue(days > 0)
        assertEquals(LocalDate(2026, 12, 14).plusDays(days), next.date)
    }

    @Test
    fun duringOnahBeinonisTheRingIsSolid() {
        val entries =
            listOf(
                entry(EntryType.SIGHTING, sightingAt),
                entry(EntryType.HEFSEK, Instant.parse("2026-12-03T20:00:00Z")),
                entry(EntryType.MIKVAH, Instant.parse("2026-12-11T01:00:00Z")),
            )
        // Day 30 from Sunday 2026-11-29 (day 1) is Monday 2026-12-28; the sighting was in the day onah.
        val v = view(entries, Instant.parse("2026-12-28T17:00:00Z"))
        assertEquals(Ring.Solid(Tone.ONAH), v.ring)
        assertEquals(StatusLine.OnahNow(Onah.DAY), v.lines[0])
        val times = assertIs<StatusLine.OnahTimes>(v.lines[1])
        assertEquals(OnahReason.ONAH_BEINONIS, times.reason)
    }

    @Test
    fun aPendingShailahTakesTheButtonAndTheSecondLine() {
        val entries =
            listOf(
                entry(EntryType.SIGHTING, sightingAt),
                entry(EntryType.HEFSEK, Instant.parse("2026-12-03T20:00:00Z")),
                entry(EntryType.SHAILAH, Instant.parse("2026-12-05T15:00:00Z")),
            )
        val v = view(entries, Instant.parse("2026-12-05T16:00:00Z"))
        assertEquals(Action.SHAILAH, v.action)
        assertEquals(listOf(StatusLine.DayOfSeven(2), StatusLine.ShailahPending), v.lines)
    }

    private val shailahWhilePermitted =
        hefsekAndDay1 +
            listOf(
                entry(EntryType.MIKVAH, Instant.parse("2026-12-11T01:00:00Z")),
                entry(EntryType.SHAILAH, Instant.parse("2026-12-15T15:00:00Z")),
            )

    @Test
    fun aShailahAskedWhilePermittedKeepsHerSeparated() {
        val v = view(shailahWhilePermitted, Instant.parse("2026-12-15T16:00:00Z"))
        assertEquals(Action.SHAILAH, v.action)
        // The word says separated, so the line says why.
        assertEquals(Ring.Solid(Tone.SHAILAH_HELD), v.ring)
        assertEquals(listOf(StatusLine.ShailahPending), v.lines)
        assertEquals(StatusLine.ShailahPending, v.dayLine)
    }

    @Test
    fun aShailahAskedWhilePermittedCanBeNeutral() {
        val neutral = settings.copy(separation = settings.separation.copy(separatedWhileShailahPending = false))
        val v = view(shailahWhilePermitted, Instant.parse("2026-12-15T16:00:00Z"), neutral)
        assertEquals(Action.SHAILAH, v.action)
        assertEquals(Ring.Solid(Tone.PENDING), v.ring)
        // The status word says it, so no line repeats it on Today; the day card, which has no word, keeps it.
        assertEquals(emptyList(), v.lines)
        assertEquals(StatusLine.ShailahPending, v.dayLine)
    }

    @Test
    fun theWeekdayBeforeAMikvahNightOnShabbosSaysToPrepare() {
        // A hefsek on Friday Dec 4 puts mikvah night on Friday night Dec 11: she prepares on Friday, before Shabbos.
        val entries =
            listOf(
                entry(EntryType.SIGHTING, sightingAt),
                entry(EntryType.HEFSEK, Instant.parse("2026-12-04T19:00:00Z")),
                entry(EntryType.BEDIKAH, Instant.parse("2026-12-05T15:00:00Z")),
            )
        val friday = view(entries, Instant.parse("2026-12-11T15:00:00Z"))
        val prepare = MikvahPreparation(LocalDate(2026, 12, 11), yomTov = false)
        assertEquals(StatusLine.PrepareMikvah(prepare), friday.lines.last())
        val thursday = view(entries, Instant.parse("2026-12-10T16:00:00Z"))
        assertTrue(thursday.lines.none { it is StatusLine.PrepareMikvah })
    }

    @Test
    fun theFridayBeforeAMikvahNightAfterShabbosSaysToPrepare() {
        // A hefsek on Shabbos Dec 5 puts mikvah night on Motzei Shabbos Dec 12: she prepares on Friday in daylight.
        val entries =
            listOf(
                entry(EntryType.SIGHTING, sightingAt),
                entry(EntryType.HEFSEK, Instant.parse("2026-12-05T19:00:00Z")),
                entry(EntryType.BEDIKAH, Instant.parse("2026-12-06T15:00:00Z")),
            )
        val friday = view(entries, Instant.parse("2026-12-11T15:00:00Z"))
        val prepare = MikvahPreparation(LocalDate(2026, 12, 11), yomTov = false, after = true)
        assertEquals(StatusLine.PrepareMikvah(prepare), friday.lines.last())
    }

    @Test
    fun aDayOfTheSevenWithNoBedikahIsAQuestion() {
        val entries = hefsekAndDay1.dropLast(1)
        // After sunset on day 1, Friday Dec 4, with no bedikah recorded.
        val v = view(entries, Instant.parse("2026-12-05T15:00:00Z"))
        assertEquals(StatusLine.BedikahMissing(1), v.lines[1])
    }

    @Test
    fun pregnancyPausesPredictions() {
        val v = view(listOf(entry(EntryType.PREGNANCY, sightingAt)), sightingAt + 1.hours)
        assertEquals(Ring.Countdown(1f), v.ring)
        assertEquals(listOf(StatusLine.PredictionsPaused), v.lines)
    }

    @Test
    fun fractionStaysBetweenZeroAndOne() {
        val a = Instant.parse("2026-12-01T00:00:00Z")
        assertEquals(1f, fractionRemaining(a, a + 10.days, a - 1.days))
        assertEquals(0.5f, fractionRemaining(a, a + 10.days, a + 5.days))
        assertEquals(0f, fractionRemaining(a, a + 10.days, a + 11.days))
        assertEquals(0f, fractionRemaining(a, a, a))
    }

    @Test
    fun linesThatNameADayAheadPointToIt() {
        val tz = brooklyn.timeZone
        val v = view(listOf(entry(EntryType.SIGHTING, sightingAt)), sightingAt + 2.days)
        // "Separated, day 3" is about now; the earliest hefsek names its day.
        assertNull(v.lines[0].day(tz))
        assertEquals(LocalDate(2026, 12, 3), v.lines[1].day(tz))
        assertEquals(LocalDate(2026, 12, 20), StatusLine.NextOnah(Onah.NIGHT, LocalDate(2026, 12, 20)).day(tz))
        // 9 PM in Brooklyn on 3 December is 02:00 the next morning in UTC: the day is Brooklyn's.
        assertEquals(LocalDate(2026, 12, 3), StatusLine.MikvahNight(Instant.parse("2026-12-04T02:00:00Z")).day(tz))
        assertNull(StatusLine.MikvahTonight.day(tz))
    }
}
