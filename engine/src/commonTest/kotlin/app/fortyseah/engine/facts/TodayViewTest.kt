package app.fortyseah.engine.facts

import app.fortyseah.engine.rules.Day31OnMikvahNight
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.Flag
import app.fortyseah.engine.rules.FlagKind
import app.fortyseah.engine.rules.MikvahPreparation
import app.fortyseah.engine.rules.MissingBedikah
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.VestOnahOnMikvahNight
import app.fortyseah.engine.rules.hefsekDeadline
import app.fortyseah.testing.EVERY_BEDIKAH
import app.fortyseah.testing.History
import app.fortyseah.testing.REMINDED
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.askedEachTime
import app.fortyseah.testing.chassidishClock
import app.fortyseah.testing.customSeparation
import app.fortyseah.testing.sampleCycle
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.testing.sampleSighting
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.plusDays
import app.fortyseah.zmanim.roundedEarlier
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

class TodayViewTest {
    /** The sample separation, its seven days from Friday 4 December 2026, checked days 1 to 6: no note is due. */
    private fun checkedThroughDay6() = sampleSeparation().apply { (4..9).forEach { bedikah("2026-12-0${it}T09:00") } }

    @Test
    fun noEntriesIsPermittedWithTheSightingButton() {
        val v = History().todayView("2026-11-29T10:00")
        assertEquals(Action.SIGHTING, v.action)
        assertEquals(Tone.PERMITTED, v.tone)
        assertIs<Ring.Countdown>(v.ring)
    }

    @Test
    fun niddahCountsDaysTowardTheEarliestHefsek() {
        val v = sampleSighting().todayView("2026-12-01T10:00")
        assertEquals(Action.HEFSEK, v.action)
        assertEquals(Ring.Segments(Tone.NIDDAH, 5, 3), v.ring)
        assertEquals(Tone.NIDDAH, v.tone)
        assertNull(v.permittedDays)
        assertEquals(StatusLine.Separated(3), v.lines[0])
        assertEquals(StatusLine.EarliestHefsek(LocalDate(2026, 12, 3)), v.lines[1])
    }

    @Test
    fun onTheEarliestDayTheHefsekDeadlineShows() {
        val v = sampleSighting().todayView("2026-12-03T10:00")
        assertEquals(Ring.Segments(Tone.NIDDAH, 5, 5), v.ring)
        assertEquals(StatusLine.HefsekToday, v.lines[0])
        assertIs<StatusLine.HefsekBy>(v.lines[1])
    }

    @Test
    fun sevenDaysCountUpAndNameMikvahNight() {
        val v = checkedThroughDay6().todayView("2026-12-06T10:00")
        assertEquals(Action.MIKVAH, v.action)
        // Day 1 is Friday 2026-12-04, so Sunday is day 3.
        assertEquals(Ring.Segments(Tone.SEVEN_DAYS, 7, 3), v.ring)
        assertEquals(StatusLine.DayOfSeven(3), v.lines[0])
        assertIs<StatusLine.MikvahNight>(v.lines[1])
    }

    @Test
    fun mikvahNightDaySaysTonight() {
        // Day 7 is Thursday 2026-12-10; mikvah night is that evening.
        val v = checkedThroughDay6().todayView("2026-12-10T10:00")
        assertEquals(Ring.Segments(Tone.SEVEN_DAYS, 7, 7), v.ring)
        assertEquals(StatusLine.MikvahTonight, v.lines[0])
        assertIs<StatusLine.AfterNightfall>(v.lines[1])
    }

    @Test
    fun onMikvahNightTheQuestionAndACautionAboutThatNightBothShow() {
        // Synthetic: a second hefsek, a caution all week not about mikvah night; no bedikah on day 7, 14 January.
        val again = History().apply { sighting("2027-01-03T10:00") }
        again.hefsek("2027-01-07T15:00")
        again.hefsek("2027-01-07T16:00")
        again.bedikah("2027-01-08T10:00")
        val night = again.todayView("2027-01-14T19:00", REMINDED).lines
        assertTrue(night.any { it is StatusLine.BedikahMissing && it.missing.asked }, "$night")
        // Mikvah night moved onto the night of day 31, with day 31 left to her rav: a caution about that night, shown
        // with day 1's question when that is open too.
        val day31 =
            customSeparation {
                it.copy(
                    day31OnMikvahNight = Day31OnMikvahNight.ASK_RAV,
                )
            }.copy(bedikos = EVERY_BEDIKAH)
        val moved = History().apply { sighting("2027-01-03T10:00") }
        moved.hefsek("2027-01-24T15:00")
        val both = moved.todayView("2027-02-01T19:00", day31).lines
        assertIs<StatusLine.BedikahMissing>(both[0])
        assertTrue((both[1] as StatusLine.Cautioned).caution.onMikvahNight, "$both")
    }

    @Test
    fun dayOneSheIsAskedAboutOutranksACautionForTheWholeCycle() {
        // Synthetic: a hefsek after sunset on Thursday, a caution all seven days; no bedikah on Shabbos, day 1.
        val h = History().apply { sighting("2027-01-03T10:00") }
        h.hefsek("2027-01-07T19:00")
        assertNotNull(Caution.of(h.status("2027-01-10T12:00").warnings), "the caution stands")
        val lines = h.todayView("2027-01-10T12:00", REMINDED).lines
        assertTrue(lines.any { it is StatusLine.BedikahMissing && it.missing.asked }, "$lines")
    }

    @Test
    fun aLineThatSendsHerToHerRavOutranksOneThatOnlyTells() {
        // Synthetic: a hefsek after sunset, and mikvah night on the night of day 30, which she asks about by her Custom.
        val asks = customSeparation { it.copy(vestOnahOnMikvahNight = VestOnahOnMikvahNight.ASK_RAV) }
        val late = History().apply { sighting("2027-01-09T21:00") }
        late.hefsek("2027-01-30T19:00")
        val warnings = late.status("2027-02-03T12:00", asks).warnings
        assertTrue(warnings.any { it.kind == FlagKind.HEFSEK_AFTER_SUNSET }, "$warnings")
        assertEquals(Caution.VEST_ON_MIKVAH_NIGHT_ASK_RAV, Caution.of(warnings))
    }

    @Test
    fun ofTwoLinesTheOneThatAsksComesFirstButAHefsekThatDidNotCountBeforeBoth() {
        fun first(vararg kinds: FlagKind) = Caution.of(kinds.map { Flag(it, flaggedAt) })
        assertEquals(
            Caution.VEST_ON_MIKVAH_NIGHT_ASK_RAV,
            first(FlagKind.OR_ZARUA_ON_MIKVAH_NIGHT_BEDIKAH, FlagKind.VEST_ON_MIKVAH_NIGHT_ASK_RAV),
        )
        // A second hefsek, made after sunset: that it counts only for the next day says more than that there was one.
        assertEquals(Caution.HEFSEK_LATE, first(FlagKind.HEFSEK_AGAIN, FlagKind.HEFSEK_AFTER_SUNSET))
        // Neither hides what she has to do on mikvah night.
        listOf(FlagKind.HEFSEK_AGAIN, FlagKind.HEFSEK_AFTER_SUNSET).forEach {
            assertEquals(Caution.OR_ZARUA_BEDIKAH, first(it, FlagKind.OR_ZARUA_ON_MIKVAH_NIGHT_BEDIKAH))
            assertEquals(Caution.VEST_ON_MIKVAH_NIGHT, first(it, FlagKind.VEST_ON_MIKVAH_NIGHT))
        }
        assertEquals(
            Caution.HEFSEK_TOO_EARLY,
            first(FlagKind.VEST_ON_MIKVAH_NIGHT_ASK_RAV, FlagKind.HEFSEK_TOO_EARLY),
        )
        assertEquals(
            Caution.HEFSEK_NOT_CLEAN,
            first(FlagKind.VEST_ON_MIKVAH_NIGHT_ASK_RAV, FlagKind.HEFSEK_NOT_CLEAN),
        )
    }

    @Test
    fun aHefsekAfterSunsetHidesNothingAboutMikvahNightAndNoEarlyMikvah() {
        // Synthetic, General Ashkenazi: made on 30 January after sunset, so mikvah night is the night of day 30, 7 February.
        val general = Presets.of(PresetId.GENERAL_ASHKENAZI)
        val h = History().apply { sighting("2027-01-09T21:00") }
        h.hefsek("2027-01-30T19:00")

        fun cautionAt(at: String) =
            h
                .todayView(at, general)
                .lines
                .filterIsInstance<StatusLine.Cautioned>()
                .map { it.caution }
        listOf("2027-01-30T20:00", "2027-02-07T21:00", "2027-02-08T01:00").forEach {
            assertEquals(listOf(Caution.VEST_ON_MIKVAH_NIGHT), cautionAt(it), it)
        }
        h.mikvah("2027-02-06T20:00")
        assertEquals(listOf(Caution.MIKVAH_EARLY), cautionAt("2027-02-07T12:00"))
    }

    @Test
    fun aQuestionForHerRavIsAMarkThatNeverHidesALine() {
        // Synthetic: a night sighting in Shevat 5787, whose day 29 is asked about each time.
        val h = History().apply { sighting("2027-01-09T21:00") }
        val asked = askedEachTime(RavQuestion.ONAH_BEFORE_BEINONIS)
        val hefsekDay = h.todayView("2027-01-14T10:00", asked)
        assertTrue(hefsekDay.askRav)
        assertIs<StatusLine.HefsekBy>(hefsekDay.lines[1])
        h.hefsek("2027-01-14T15:00")
        h.bedikah("2027-01-15T09:00")
        val sevenDays = h.todayView("2027-01-16T10:00", asked)
        assertTrue(sevenDays.askRav)
        assertIs<StatusLine.MikvahNight>(sevenDays.lines[1])
        assertIs<StatusLine.AfterNightfall>(h.todayView("2027-01-21T10:00", asked).lines[1])
    }

    @Test
    fun afterMikvahThePermittedRingCountsDownToTheNextOnah() {
        val v = sampleCycle().todayView("2026-12-14T10:00")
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
        // Day 30 from Sunday 2026-11-29 (day 1) is Monday 2026-12-28; the sighting was in the day onah.
        val v = sampleCycle().todayView("2026-12-28T12:00")
        assertEquals(Ring.Solid(Tone.ONAH), v.ring)
        assertEquals(StatusLine.OnahNow(Onah.DAY), v.lines[0])
        val times = assertIs<StatusLine.OnahTimes>(v.lines[1])
        assertEquals(OnahReason.ONAH_BEINONIS, times.reason)
    }

    @Test
    fun aPendingShailahTakesTheSecondLineAndTheButtonStaysOnTheNextEntry() {
        val v = sampleSeparation().apply { shailah("2026-12-05T10:00") }.todayView("2026-12-05T11:00")
        assertEquals(Action.MIKVAH, v.action)
        assertEquals(
            listOf(StatusLine.DayOfSeven(2), StatusLine.ShailahPending("shailah-3", LocalDate(2026, 12, 5))),
            v.lines,
        )
    }

    @Test
    fun aHefsekThatWasCancelledSaysWhyAndWhenTheNextIs() {
        val history = sampleSeparation().apply { bloodOnBedikah("2026-12-03T21:00") }
        val why = StatusLine.Cautioned(Caution.HEFSEK_NOT_CLEAN)
        val evening = history.todayView("2026-12-03T21:30").lines
        assertEquals(why, evening.first())
        assertEquals(LocalDate(2026, 12, 4), assertIs<StatusLine.NextHefsek>(evening.last()).date)
        // Before that first day's sunset too, when she is not yet said to be waiting.
        val afternoon = sampleSeparation().apply { bloodOnBedikah("2026-12-03T15:15") }
        assertEquals(
            listOf(why, StatusLine.EarliestHefsek(LocalDate(2026, 12, 4))),
            afternoon.todayView("2026-12-03T15:30").lines,
        )
        // Nor does one entered too early the day before hide it.
        history.hefsek("2026-12-02T15:00")
        assertEquals(evening, history.todayView("2026-12-03T21:30").lines)
        val friday = history.todayView("2026-12-04T10:00").lines
        assertEquals(why, friday.first())
        assertIs<StatusLine.HefsekBy>(friday.last())
        // Once the next one counts, nothing is left to say.
        history.hefsek("2026-12-04T15:00")
        assertTrue(history.todayView("2026-12-04T15:30").lines.none { it is StatusLine.Cautioned })
    }

    @Test
    fun anEarlyMikvahOrASecondHefsekShowsWhyOnTheSecondLine() {
        val early = checkedThroughDay6().apply { mikvah("2026-12-06T20:00") }.todayView("2026-12-06T21:00")
        assertEquals(Action.MIKVAH, early.action)
        assertEquals(StatusLine.Cautioned(Caution.MIKVAH_EARLY), early.lines[1])
        val again = checkedThroughDay6().apply { hefsek("2026-12-05T15:00") }.todayView("2026-12-06T10:00")
        assertEquals(StatusLine.DayOfSeven(1), again.lines[0])
        assertEquals(StatusLine.Cautioned(Caution.HEFSEK_AGAIN), again.lines[1])
        // With no hefsek that counts it is for her rav, and in place of why that hefsek was cancelled.
        val cancelled =
            sampleSeparation().apply {
                bloodOnBedikah(
                    "2026-12-03T21:00",
                ).also { mikvah("2026-12-10T21:00") }
            }
        assertEquals(StatusLine.Cautioned(Caution.MIKVAH_EARLY), cancelled.todayView("2026-12-10T21:30").lines[1])
        // Once she is permitted the period's cautions are gone.
        val later =
            checkedThroughDay6()
                .apply {
                    mikvah("2026-12-06T20:00")
                    mikvah("2026-12-10T20:00")
                }.todayView("2026-12-12T10:00")
        assertTrue(later.lines.none { it is StatusLine.Cautioned })
    }

    /** Synthetic: flags of a second hefsek after travel. */
    private val flaggedAt = Instant.parse("2026-12-06T02:00:00Z")
    private val soonerAfterTravel =
        listOf(Flag(FlagKind.HEFSEK_AGAIN, flaggedAt), Flag(FlagKind.SEVEN_DAYS_END_SOONER_HERE, flaggedAt))

    @Test
    fun theCautionMostNeedingARavIsNamedWhateverItsTime() {
        val at = flaggedAt
        val flags = listOf(Flag(FlagKind.MIKVAH_EARLY, at), Flag(FlagKind.ONAH_ON_MIKVAH_NIGHT, at + 5.days))
        assertEquals(Caution.MIKVAH_EARLY, Caution.of(flags))
        assertNull(Caution.of(listOf(Flag(FlagKind.MIKVAH_NIGHT_MOVED, at))))
        // Moved for an onah onto the night of day 31: one line says both.
        val moved = Flag(FlagKind.MIKVAH_NIGHT_MOVED_FOR_ONAH, at)
        assertEquals(Caution.MOVED_FOR_ONAH, Caution.of(listOf(moved)))
        val day31 = Flag(FlagKind.DAY_31_ON_MIKVAH_NIGHT, at)
        assertEquals(Caution.MOVED_ONTO_DAY_31, Caution.of(listOf(moved, day31)))
        assertEquals(Caution.DAY_31_ON_MIKVAH_NIGHT, Caution.of(listOf(day31)))
        // A second hefsek after travel: the question for her rav comes before "another hefsek".
        assertEquals(Caution.SEVEN_DAYS_END_SOONER_HERE, Caution.of(soonerAfterTravel))
    }

    @Test
    fun theSevenDaysEndingSoonerIsAboutMikvahNightOnlyWhereItWasNotMoved() {
        assertEquals(Caution.SEVEN_DAYS_END_SOONER_HERE, Caution.aboutTonight(soonerAfterTravel, night = flaggedAt))
        assertNull(Caution.aboutTonight(soonerAfterTravel, night = flaggedAt + 1.days))
    }

    @Test
    fun aShailahAskedWhilePermittedKeepsHerSeparated() {
        val asked =
            checkedThroughDay6().apply {
                mikvah("2026-12-10T20:00")
                shailah("2026-12-15T10:00")
            }
        val v = asked.todayView("2026-12-15T11:00")
        assertEquals(Action.SIGHTING, v.action)
        // The word says separated, so the line says why.
        assertEquals(Ring.Solid(Tone.SHAILAH_HELD), v.ring)
        assertEquals(
            listOf<StatusLine>(StatusLine.ShailahPending(asked.entries.last().id, LocalDate(2026, 12, 15))),
            v.lines,
        )
    }

    @Test
    fun theWeekdayBeforeAMikvahNightOnShabbosSaysToPrepare() {
        // A hefsek on Friday Dec 4 puts mikvah night on Friday night Dec 11: she prepares on Friday, before Shabbos.
        val history = sampleSeparation("2026-12-04T14:00").apply { bedikah("2026-12-05T10:00") }
        val friday = history.todayView("2026-12-11T10:00")
        val prepare = MikvahPreparation(LocalDate(2026, 12, 11), yomTov = false)
        // It takes the first line, so tonight's time stays.
        assertEquals(StatusLine.PrepareMikvah(prepare), friday.lines.first())
        assertIs<StatusLine.AfterNightfall>(friday.lines.last())
        val thursday = history.todayView("2026-12-10T11:00")
        assertTrue(thursday.lines.none { it is StatusLine.PrepareMikvah })
    }

    @Test
    fun theFridayBeforeAMikvahNightAfterShabbosSaysToPrepare() {
        // A hefsek on Shabbos Dec 5 puts mikvah night on Motzei Shabbos Dec 12: she prepares on Friday in daylight.
        val history = sampleSeparation("2026-12-05T14:00").apply { bedikah("2026-12-06T10:00") }
        val friday = history.todayView("2026-12-11T10:00")
        val prepare = MikvahPreparation(LocalDate(2026, 12, 11), yomTov = false, after = true)
        assertEquals(StatusLine.PrepareMikvah(prepare), friday.lines.last())
    }

    @Test
    fun aDayOfTheSevenWithNoBedikahIsAQuestion() {
        // After sunset on day 1, Friday Dec 4, with no bedikah recorded.
        val v = sampleSeparation().todayView("2026-12-05T10:00", REMINDED)
        assertEquals(StatusLine.BedikahMissing(MissingBedikah(1, asked = true, LocalDate(2026, 12, 4))), v.lines[1])
        // On mikvah night, between sunset and nightfall, the time of nightfall stays.
        val night = checkedThroughDay6().todayView("2026-12-10T17:00", REMINDED)
        assertEquals(
            StatusLine.BedikahMissing(MissingBedikah(7, asked = true, LocalDate(2026, 12, 10))),
            night.lines.first(),
        )
        assertIs<StatusLine.AfterNightfall>(night.lines.last())
        assertEquals(Ring.Segments(Tone.SEVEN_DAYS, 7, 7), night.ring)
    }

    @Test
    fun theSevenDaysBeginAtSunsetAfterTheHefsek() {
        val v = sampleSeparation().todayView("2026-12-03T16:00")
        assertEquals(StatusLine.SevenDaysBegin, v.lines.first())
        assertEquals(Ring.Segments(Tone.SEVEN_DAYS, 7, 0), v.ring)
        assertEquals(StatusLine.DayOfSeven(1), sampleSeparation().todayView("2026-12-03T19:00").lines.first())
    }

    @Test
    fun afterTheFirstDaysSunsetTheHefsekIsAwaited() {
        val history = sampleSighting()
        // Friday's hefsek is by candle lighting.
        val friday = LocalDate(2026, 12, 4)
        val lines =
            listOf(
                StatusLine.AwaitingHefsek,
                StatusLine.NextHefsek(chassidishClock.hefsekDeadline(friday, brooklyn).roundedEarlier(), friday),
            )
        assertEquals(lines, history.todayView("2026-12-03T19:00").lines)
        assertEquals(StatusLine.HefsekToday, history.todayView("2026-12-04T10:00").lines.first())
        // A caution about anything but a bedikah that was not clean stands under it.
        history.hefsek("2026-12-02T15:00")
        assertEquals(
            listOf(StatusLine.AwaitingHefsek, StatusLine.Cautioned(Caution.HEFSEK_TOO_EARLY)),
            history.todayView("2026-12-03T19:00").lines,
        )
    }

    @Test
    fun aDayGoneByWithoutItsHefsekWasOneOfTheWait() {
        // The hefsek on Sunday, Dec 6, looked at on the day after.
        val history = sampleSeparation("2026-12-06T15:00")
        val snapshot = history.snapshot(history.at("2026-12-07T12:00"))

        fun standing(day: Int) = snapshot.day(LocalDate(2026, 12, day)).standing
        assertIs<StatusLine.Separated>(standing(2))
        listOf(3, 4, 5).forEach { assertEquals(StatusLine.AwaitingHefsek, standing(it), "Dec $it") }
        assertEquals(StatusLine.HefsekToday, standing(6))
    }

    @Test
    fun aDayWithAHefsekWasNoWaitWhereverSheIsNowAndWhateverCameAfterIt() {
        val thursday = LocalDate(2026, 12, 3)
        val history = sampleSeparation().apply { sighting("2026-12-03T16:00") }
        assertEquals(StatusLine.HefsekToday, history.snapshot(history.at("2026-12-06T12:00")).day(thursday).standing)
        // The sample's entries on a phone now in Jerusalem, where the sun had set before the hefsek.
        val abroad = History(jerusalem).apply { entries += sampleSeparation().entries }
        assertEquals(StatusLine.HefsekToday, abroad.snapshot(abroad.at("2026-12-06T12:00")).day(thursday).standing)
    }

    @Test
    fun pregnancyPausesPredictions() {
        val v = History().apply { add(EntryType.PREGNANCY, "2026-11-29T10:00") }.todayView("2026-11-29T11:00")
        assertEquals(Ring.Countdown(1f), v.ring)
        assertEquals(listOf(StatusLine.PredictionsPaused(EntryType.PREGNANCY)), v.lines)
    }

    @Test
    fun aBirthAndAMiscarriageEachSayWhatPausedPredictions() {
        listOf(EntryType.BIRTH, EntryType.MISCARRIAGE).forEach { type ->
            val h = History().apply { add(type, "2026-11-29T10:00") }
            h.hefsek("2026-12-10T15:00")
            h.mikvah("2026-12-17T21:00")
            assertEquals(listOf(StatusLine.PredictionsPaused(type)), h.todayView("2026-12-20T11:00").lines)
        }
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
        val v = sampleSighting().todayView("2026-12-01T10:00")
        // "Niddah · day 3" is about now; the earliest hefsek names its day.
        assertNull(v.lines[0].day)
        assertEquals(LocalDate(2026, 12, 3), v.lines[1].day)
        // Mikvah night names the evening it begins on, as the engine gives it.
        val mikvahNight = checkedThroughDay6().todayView("2026-12-08T10:00").lines.last()
        assertEquals(LocalDate(2026, 12, 10), mikvahNight.day)
        assertNull(StatusLine.MikvahTonight.day)
    }
}
