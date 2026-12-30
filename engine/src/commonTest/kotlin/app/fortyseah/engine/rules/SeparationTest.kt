package app.fortyseah.engine.rules

import app.fortyseah.engine.Engine
import app.fortyseah.engine.facts.StatusLine
import app.fortyseah.places.Place
import app.fortyseah.testing.EVERY_BEDIKAH
import app.fortyseah.testing.History
import app.fortyseah.testing.REMINDED
import app.fortyseah.testing.TestPlaces
import app.fortyseah.testing.askedEachTime
import app.fortyseah.testing.customSeparation
import app.fortyseah.testing.days147
import app.fortyseah.testing.flagKinds
import app.fortyseah.testing.kinds
import app.fortyseah.testing.lateSunsetSeparation
import app.fortyseah.testing.mikvahAhead
import app.fortyseah.testing.mikvahDue
import app.fortyseah.testing.nightfall
import app.fortyseah.testing.postponedSeparation
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.testing.sampleSighting
import app.fortyseah.testing.sevenDaysCheckedOn
import app.fortyseah.testing.startingClock
import app.fortyseah.testing.sunset
import app.fortyseah.zmanim.Dawn
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.TimeRules
import app.fortyseah.zmanim.plusDays
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.JewishCalendar
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** Niddah days, hefsek, the seven days and the mikvah. Sunday 3 January 2027 starts most histories. */
class SeparationTest {
    private val brooklyn = TestPlaces.brooklyn

    /** Synthetic: seven days from Friday 8 January 2027, day 1's only bedikah at [time], by default before sunrise. */
    private fun earlyDayOne(time: String = "07:00") =
        mikvahDue(LocalDate(2027, 1, 14)).apply { bedikah("2027-01-08T$time") }

    /** The dawn in Brooklyn of [date] by [dawn]. */
    private fun dawnOf(
        date: LocalDate,
        dawn: Dawn,
    ) = HalachicClock(TimeRules(dawn = dawn)).boundaries(date, brooklyn).dawn

    /** The lenient option: a missed day 1 or 7 is a question for a rav. */
    private val askRav = customSeparation { it.copy(missedBedikahDay = MissedBedikahDay.ASK_RAV) }

    /** The stricter option: a bedikah before sunrise counts for no day. */
    private val fromSunrise = customSeparation { it.copy(bedikahFrom = BedikahFrom.SUNRISE) }

    private fun Timeline.kinds() = periods.map { it.kind }

    private fun Timeline.dayOne() = cycles.single().sevenDays.first()

    private fun Timeline.lastOfSeven() = cycles.single().sevenDays.last()

    /** The seven days of this history's one cycle, which is in January 2027. */
    private fun History.sevenDays(settings: HalachicSettings = Presets.of(PresetId.CHASSIDISH)) =
        timeline("2027-01-01", "2027-01-31", settings).cycles.single().sevenDays

    @Test
    fun aWholeCycleRunsNiddahSevenDaysBeforeMikvahAndPermitted() {
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.hefsek("2027-01-07T15:00")
        h.mikvah("2027-01-14T20:00")
        val t = h.timeline("2027-01-01", "2027-01-20")

        assertEquals(
            listOf(
                PeriodKind.PERMITTED,
                PeriodKind.NIDDAH,
                PeriodKind.SEVEN_DAYS,
                PeriodKind.BEFORE_MIKVAH,
                PeriodKind.PERMITTED,
            ),
            t.kinds(),
        )
        val c = t.cycles.single()
        assertEquals(LocalDate(2027, 1, 7), c.earliestHefsekDate, "day 5, counting Sunday as day 1")
        assertEquals((8..14).map { LocalDate(2027, 1, it) }, c.sevenDays)
        assertEquals(nightfall(LocalDate(2027, 1, 14)), c.mikvahNight)
        assertEquals(c.mikvahNight, t.periods[3].start)
        assertEquals(h.at("2027-01-14T20:00"), t.periods[3].end)
        assertTrue(t.flags.isEmpty())
    }

    @Test
    fun periodsTileTimeWithNoGaps() {
        val h = History()
        h.cycle("2027-01-03T10:00")
        h.cycle("2027-02-01T21:00")
        val t = h.timeline("2026-12-01", "2027-04-01")
        for ((a, b) in t.periods.zipWithNext()) assertEquals(a.end, b.start)
        assertNull(t.periods.last().end)
    }

    @Test
    fun aSightingAfterSunsetCountsFromTheNextDay() {
        val h = History()
        h.sighting("2027-01-03T19:00")
        val c = h.timeline("2027-01-01", "2027-01-10").cycles.single()
        assertEquals(LocalDate(2027, 1, 8), c.earliestHefsekDate)
        assertEquals("night of 2027-01-03", c.startSlot.toString())
    }

    @Test
    fun theFridayHefsekDeadlineIsCandleLighting() {
        val h = History()
        h.sighting("2027-01-04T10:00") // Monday: day 5 is Friday 8 January
        val c = h.timeline("2027-01-01", "2027-01-10").cycles.single()
        assertEquals(LocalDate(2027, 1, 8), c.earliestHefsekDate)
        assertEquals(startingClock.boundaries(LocalDate(2027, 1, 8), brooklyn).candleLighting, c.earliestHefsekDeadline)
    }

    @Test
    fun aHefsekBetweenCandleLightingAndSunsetCountsWithNoNotice() {
        // After the fact it counts (BB 15:12; SSH p. תכה; KDT 4:7; Pischei Taharah p. תמה; TH 2, 13:2; DT p. קלא).
        val h = History()
        h.sighting("2027-01-04T10:00")
        val b = startingClock.boundaries(LocalDate(2027, 1, 8), brooklyn)
        val between = b.candleLighting + (b.sunset - b.candleLighting) / 2
        h.entries += Entry("h", EntryType.HEFSEK, between, brooklyn)
        PresetId.bases.forEach { preset ->
            val t = h.timeline("2027-01-01", "2027-01-20", Presets.of(preset))
            assertEquals(emptyList(), t.flagKinds(), preset.key)
            assertEquals(
                LocalDate(2027, 1, 9),
                t.dayOne(),
                preset.key,
            )
        }
    }

    @Test
    fun aHefsekLongAfterSunsetCountsForTheNextDayInEveryMinhagWithNothingToAsk() {
        // Berachas Yehudah 17:25, p. רעג; SSH 196:1:10; KDT 4:5; Pischei Taharah p. תלב; DT p. קלא.
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.hefsek("2027-01-07T19:00")
        PresetId.bases.forEach { preset ->
            val t = h.timeline("2027-01-01", "2027-01-20", Presets.of(preset))
            assertEquals(listOf(FlagKind.HEFSEK_AFTER_SUNSET), t.flagKinds(), preset.key)
            assertEquals(
                LocalDate(2027, 1, 9),
                t.dayOne(),
                preset.key,
            )
        }
    }

    @Test
    fun forROvadiaYosefAHefsekJustAfterSunsetCountsForTheDayThatEnded() {
        // TH 2, p. רפז: up to 13.5 seasonal minutes, "שתספור שבעה נקיים החל מיום המחרת". Synthetic.
        val roy = Presets.of(PresetId.OVADIA_YOSEF)
        val thursday = LocalDate(2027, 1, 7)
        val last = checkNotNull(startingClock.seasonalMinutesAfterSunset(13.5, thursday, brooklyn))

        fun madeAt(
            at: Instant,
            settings: HalachicSettings = roy,
        ): Timeline {
            val h = History().apply { sighting("2027-01-03T10:00") }
            h.entries += Entry("h", EntryType.HEFSEK, at, brooklyn)
            val snapshot = Engine.snapshot(h.entries, settings, brooklyn, at)
            val t = h.timeline("2027-01-01", "2027-01-20", settings)
            val counts = t.cycles.single().hefsekDate
            if (counts != null) assertEquals(counts, snapshot.entryDate(EntryType.HEFSEK, at, brooklyn), "$at")
            return t
        }

        for (at in listOf(sunset(thursday) + 1.minutes, last)) {
            val counted = madeAt(at)
            assertEquals(LocalDate(2027, 1, 8), counted.dayOne(), "$at")
            assertEquals(emptyList(), counted.flagKinds(), "$at")
        }
        val late = madeAt(last + 1.seconds)
        assertEquals(LocalDate(2027, 1, 9), late.dayOne())
        assertEquals(listOf(FlagKind.HEFSEK_AFTER_SUNSET), late.flagKinds(), "with nothing to ask")
        assertEquals(LocalDate(2027, 1, 9), madeAt(last, Presets.of(PresetId.SHULCHAN_ARUCH)).dayOne())
        // Of the day before the earliest it would be too early, though a little later it is of the earliest: so it is.
        val onTheEarliest = madeAt(sunset(LocalDate(2027, 1, 5)) + 5.minutes)
        assertEquals(LocalDate(2027, 1, 7), onTheEarliest.dayOne())
        assertEquals(listOf(FlagKind.HEFSEK_AFTER_SUNSET), onTheEarliest.flagKinds())
        val tooEarly = madeAt(sunset(LocalDate(2027, 1, 4)) + 5.minutes)
        assertEquals(listOf(FlagKind.HEFSEK_TOO_EARLY), tooEarly.flagKinds())
    }

    @Test
    fun aHefsekBeforeTheMinimumDaysIsFlaggedAndDoesNotStartTheCount() {
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.hefsek("2027-01-06T15:00")
        val t = h.timeline("2027-01-01", "2027-01-20")
        assertEquals(listOf(FlagKind.HEFSEK_TOO_EARLY), t.flagKinds())
        assertEquals(listOf(PeriodKind.PERMITTED, PeriodKind.NIDDAH), t.kinds())
        // After sunset too it is only too early: there is nothing to ask about it.
        val late = History().apply { sighting("2027-01-03T10:00") }
        late.hefsek("2027-01-05T19:00")
        assertEquals(listOf(FlagKind.HEFSEK_TOO_EARLY), late.timeline("2027-01-01", "2027-01-20").flagKinds())
    }

    @Test
    fun aSightingInTheSevenDaysRestartsWithAHefsekTheSameDay() {
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.hefsek("2027-01-07T15:00")
        h.sighting("2027-01-10T09:00")
        h.hefsek("2027-01-10T15:00")
        val t = h.timeline("2027-01-01", "2027-01-31")
        assertEquals(2, t.cycles.size)
        assertTrue(t.cycles[0].endedBySighting)
        val restart = t.cycles[1]
        assertTrue(restart.isRestart)
        assertEquals(LocalDate(2027, 1, 10), restart.earliestHefsekDate)
        assertEquals(LocalDate(2027, 1, 11), restart.sevenDays.first())
        assertEquals(
            listOf(
                PeriodKind.PERMITTED,
                PeriodKind.NIDDAH,
                PeriodKind.SEVEN_DAYS,
                PeriodKind.NIDDAH,
                PeriodKind.SEVEN_DAYS,
                PeriodKind.BEFORE_MIKVAH,
            ),
            t.kinds(),
        )
    }

    @Test
    fun aSightingDuringTheNiddahDaysIsTheSameFlow() {
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.sighting("2027-01-05T10:00")
        val t = h.timeline("2027-01-01", "2027-01-20")
        assertEquals(1, t.cycles.size)
        assertEquals(LocalDate(2027, 1, 7), t.cycles.single().earliestHefsekDate)
    }

    @Test
    fun sightingsAloneFromPastPeriodsAreSeparatePeriods() {
        val h = History()
        h.sighting("2026-11-05T10:00")
        h.sighting("2026-12-03T10:00")
        val t = h.timeline("2026-11-01", "2026-12-31")
        assertEquals(2, t.cycles.size)
        assertEquals(listOf(FlagKind.MISSING_ENTRIES), t.flagKinds())
    }

    @Test
    fun anEarlyMikvahOrOneWithNoHefsekChangesNothingAndIsFlagged() {
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.hefsek("2027-01-07T15:00")
        h.mikvah("2027-01-10T20:00") // day 3 of 7: a mis-tap
        val t = h.timeline("2027-01-01", "2027-01-20")
        assertEquals(listOf(FlagKind.MIKVAH_EARLY), t.flagKinds())
        assertEquals(PeriodKind.BEFORE_MIKVAH, t.periods.last().kind)
        assertEquals(PeriodKind.SEVEN_DAYS, h.status("2027-01-10T21:00").kind)
        assertEquals(
            FlagKind.MIKVAH_EARLY,
            h
                .status("2027-01-10T21:00")
                .warnings
                .single()
                .kind,
        )

        val noHefsek = History()
        noHefsek.sighting("2027-01-03T10:00")
        noHefsek.mikvah("2027-01-14T20:00")
        assertEquals(
            PeriodKind.NIDDAH,
            noHefsek
                .timeline("2027-01-01", "2027-01-20")
                .periods
                .last()
                .kind,
        )

        // From nightfall after day 7 it counts.
        h.mikvah("2027-01-14T20:00")
        assertEquals(
            PeriodKind.PERMITTED,
            h
                .timeline("2027-01-01", "2027-01-20")
                .periods
                .last()
                .kind,
        )

        // On Yom Kippur night, before the night it moved to (11 October 2027), it counts and is asked about.
        val fast = postponedSeparation().apply { mikvah("2027-10-10T21:00") }
        val moved = fast.timeline("2027-09-25", "2027-10-15")
        assertEquals(PeriodKind.PERMITTED, moved.periods.last().kind)
        assertTrue(FlagKind.MIKVAH_EARLY in moved.flagKinds())
    }

    @Test
    fun aMikvahSecondsBeforeNightfallIsAtNightfall() {
        // Synthetic: saved at the nightfall of an earlier version of the app, seconds before the one worked out now.
        val nightfall = nightfall(LocalDate(2026, 12, 10))
        for ((before, counts) in listOf(8.seconds to true, 1.minutes to false)) {
            val history = sampleSeparation().apply { add(EntryType.MIKVAH, nightfall - before) }
            val timeline = history.timeline("2026-12-01", "2026-12-20")
            assertEquals(counts, timeline.periods.last().kind == PeriodKind.PERMITTED, "$before before nightfall")
            assertEquals(!counts, FlagKind.MIKVAH_EARLY in timeline.flagKinds(), "$before before nightfall")
        }
    }

    @Test
    fun bedikahEntriesChangeNothing() {
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.hefsek("2027-01-07T15:00")
        val before = h.timeline("2027-01-01", "2027-03-01")
        h.bedikah("2027-01-08T08:00")
        h.bedikah("2027-01-08T17:00")
        // Only the bedikos' own days are added.
        assertEquals(before, h.timeline("2027-01-01", "2027-03-01").copy(bedikahDates = emptyMap()))
    }

    @Test
    fun deletedEntriesAreSkipped() {
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.entries += Entry("gone", EntryType.SIGHTING, h.at("2027-01-20T10:00"), brooklyn, deleted = true)
        assertEquals(1, h.timeline("2027-01-01", "2027-02-01").cycles.size)
    }

    @Test
    fun mikvahNightOnYomTovStaysWithADayToPrepare() {
        // First night of Succos 5788: the evening of Friday 15 October 2027.
        val h = History()
        h.sighting("2027-10-04T10:00")
        h.hefsek("2027-10-08T15:00")
        val t = h.timeline("2027-10-01", "2027-10-20")
        assertEquals(
            LocalDate(2027, 10, 15),
            t.lastOfSeven(),
        )
        // Tevilah in its time is done on Yom Tov (YD 197:2): no flag, and she prepares on Friday, its eve.
        assertTrue(t.flagKinds().none { it.name.startsWith("MIKVAH_NIGHT") })
        assertEquals(MikvahPreparation(LocalDate(2027, 10, 15), yomTov = true), t.cycles.single().preparation)
    }

    @Test
    fun mikvahNightOnTheSecondDayOfYomTovIsPreparedForBeforeTheFirst() {
        // Shavuos 5787 outside Israel: Friday 11 and Shabbos 12 June 2027. Day 7 is the first day, so mikvah night
        // is the second, and she prepares on Thursday.
        val h = History()
        h.sighting("2027-05-31T10:00")
        h.hefsek("2027-06-04T15:00")
        val cycle = h.timeline("2027-05-25", "2027-06-20").cycles.single()
        assertEquals(LocalDate(2027, 6, 11), cycle.sevenDays.last())
        assertEquals(MikvahPreparation(LocalDate(2027, 6, 10), yomTov = true), cycle.preparation)
        // In Israel the second day is Shabbos, not Yom Tov: a visitor asks only where her rav is asked each time.
        val question = RavQuestion.YOM_TOV_FOR_A_VISITOR

        fun asked(
            settings: HalachicSettings,
            place: Place,
        ) = h.timeline(settings, LocalDate(2027, 5, 25), LocalDate(2027, 6, 20), place).ravQuestions()
        assertEquals(emptyList(), asked(askedEachTime(question), brooklyn))
        assertEquals(listOf(question), asked(askedEachTime(question), TestPlaces.jerusalem))
        PresetId.bases.forEach { assertEquals(emptyList(), asked(Presets.of(it), TestPlaces.jerusalem), it.key) }
    }

    @Test
    fun anOrdinaryMikvahNightRaisesNoVisitorsQuestion() {
        val h = mikvahDue(LocalDate(2027, 1, 14))
        val asked = askedEachTime(RavQuestion.YOM_TOV_FOR_A_VISITOR)
        val there = h.timeline(asked, LocalDate(2027, 1, 1), LocalDate(2027, 1, 20), TestPlaces.jerusalem)
        assertEquals(emptyList(), there.ravQuestions())
    }

    @Test
    fun mikvahNightAfterShabbosIsPreparedForOnFriday() {
        // A hefsek on Shabbos 9 January 2027 puts day 7 on Shabbos 16 January and mikvah night on Motzei Shabbos.
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.hefsek("2027-01-09T15:00")
        val cycle = h.timeline("2027-01-01", "2027-01-20").cycles.single()
        assertEquals(LocalDate(2027, 1, 16), cycle.sevenDays.last())
        // She prepares on Friday in daylight (Code of Jewish Family Purity, p. 41).
        assertEquals(MikvahPreparation(LocalDate(2027, 1, 15), yomTov = false, after = true), cycle.preparation)
    }

    @Test
    fun mikvahNightAfterShabbosCanMoveToTheNextNight() {
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.hefsek("2027-01-09T15:00")
        val next = customSeparation { it.copy(mikvahNightAfterRestDay = MikvahNightAfterRestDay.NEXT_NIGHT) }
        val t = h.timeline("2027-01-01", "2027-01-20", next)
        val cycle = t.cycles.single()
        assertEquals(nightfall(LocalDate(2027, 1, 17)), cycle.mikvahNight)
        assertTrue(FlagKind.MIKVAH_NIGHT_MOVED in t.flagKinds())
        assertNull(cycle.preparation)
    }

    @Test
    fun aDayOfTheSevenWithNoBedikahIsAskedAboutTheDayAfter() {
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.hefsek("2027-01-07T15:00")
        // Day 1 is Friday 8 January: nothing to say on the day; the day after, she is asked.
        assertNull(h.status("2027-01-08T12:00", REMINDED).missingBedikah)
        assertEquals(
            MissingBedikah(1, asked = true, LocalDate(2027, 1, 8)),
            h.status("2027-01-09T12:00", REMINDED).missingBedikah,
        )
        // By the lenient option, it is a question for a rav.
        assertEquals(
            MissingBedikah(1, asked = false, LocalDate(2027, 1, 8), forRav = true),
            h.status("2027-01-09T12:00", askRav.copy(bedikos = EVERY_BEDIKAH)).missingBedikah,
        )
        // That question goes before day 2, a day later, which is only said to have none.
        assertEquals(
            MissingBedikah(1, asked = false, LocalDate(2027, 1, 8), forRav = true),
            h.status("2027-01-10T12:00", askRav.copy(bedikos = EVERY_BEDIKAH)).missingBedikah,
        )
        // Until she answers, she is still asked about day 1 on the days after.
        assertEquals(
            MissingBedikah(1, asked = true, LocalDate(2027, 1, 8)),
            h.status("2027-01-10T12:00", REMINDED).missingBedikah,
        )
        // A shailah about the day's bedikah is already a question for a rav.
        h.add(EntryType.SHAILAH, "2027-01-08T09:00", aboutBedikah = true)
        assertNull(h.status("2027-01-09T12:00", REMINDED).missingBedikah)
        // A day between: only said to have none, the day after, whatever the preset (ADR 0103).
        assertEquals(
            MissingBedikah(2, asked = false, LocalDate(2027, 1, 9)),
            h.status("2027-01-10T12:00", REMINDED).missingBedikah,
        )
        assertEquals(
            MissingBedikah(2, asked = false, LocalDate(2027, 1, 9), countedUntil = h.at("2027-01-09T16:57")),
            h
                .status(
                    "2027-01-10T12:00",
                    Presets.of(PresetId.SHULCHAN_ARUCH).copy(bedikos = EVERY_BEDIKAH),
                ).missingBedikah,
        )
        // Day 7 is Thursday 14 January. A bedikah after its sunset is too late for it, and is itself on the next Hebrew
        // day, so day 7 is over: it counts as missed, with none between, and seven new days start; one in time puts it back.
        h.bedikah("2027-01-14T20:00")
        assertEquals(
            LocalDate(2027, 1, 21),
            h
                .timeline("2027-01-01", "2027-01-31")
                .lastOfSeven(),
        )
        h.bedikah("2027-01-14T15:00")
        assertEquals(
            LocalDate(2027, 1, 14),
            h
                .timeline("2027-01-01", "2027-01-31")
                .lastOfSeven(),
        )
        // The days between with no bedikah are said until mikvah night, the latest first.
        assertEquals(
            MissingBedikah(6, asked = false, LocalDate(2027, 1, 13)),
            h.status("2027-01-15T12:00", REMINDED).missingBedikah,
        )
    }

    @Test
    fun onlyADaySheKeepsABedikahOnIsAskedAboutButEveryRecordedOneCounts() {
        // Synthetic: days 1, 4 and 7, as a rav may tell a woman with sensitive skin (ADR 0088); day 1 is 8 January.
        val keeps147 = Presets.of(PresetId.CHASSIDISH).copy(bedikos = days147())
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.hefsek("2027-01-07T15:00")
        h.bedikah("2027-01-08T09:00")
        // Days 2 and 3 have none and she keeps none on them: nothing is said.
        assertNull(h.status("2027-01-11T12:00", keeps147).missingBedikah)
        // Day 4, 11 January, kept and missed: said to have none.
        assertEquals(
            MissingBedikah(4, asked = false, LocalDate(2027, 1, 11)),
            h.status("2027-01-12T12:00", keeps147).missingBedikah,
        )
        // Keeping none, as on every phone until she asks, she is asked about nothing, day 1 and day 7 included.
        val none = Presets.of(PresetId.CHASSIDISH)
        h.bedikah("2027-01-11T09:00")
        assertNull(h.status("2027-01-15T12:00", none).missingBedikah)
        // One she recorded that does not count still has its note, kept or not: day 6 after its sunset.
        h.bedikah("2027-01-13T17:05")
        assertEquals(
            MissingBedikah(6, asked = false, LocalDate(2027, 1, 13), recorded = true),
            h.status("2027-01-14T12:00", none).missingBedikah,
        )
    }

    @Test
    fun aRecordedBedikahThatDidNotCountStillMovesMikvahNightOnADayNotTicked() {
        // Synthetic: day 1's only bedikah before sunrise, nothing ticked, with the Chassidish add-a-day (ADR 0088).
        val h = earlyDayOne().apply { bedikah("2027-01-09T09:00") }
        val cycle = h.timeline("2027-01-01", "2027-01-31", fromSunrise).cycles.single()
        // Day 1 counts as missed: the seven days start on 9 January, and mikvah night moves a night later.
        assertEquals(LocalDate(2027, 1, 9), cycle.sevenDays.first())
        assertEquals(LocalDate(2027, 1, 15), cycle.mikvahNightDate)
        assertEquals(
            MissingBedikah(
                1,
                asked = false,
                LocalDate(2027, 1, 8),
                recorded = true,
                countedAsMissed = true,
            ),
            h.status("2027-01-10T12:00", fromSunrise).missingBedikah,
        )
    }

    @Test
    fun aBedikahAfterSunsetCountsForNoDayUnderTheChassidishPreset() {
        // Synthetic. Checked off on day 6 at 5:05 PM, after its sunset: too late for day 6, and not day 7's either.
        val h =
            History().apply {
                sighting("2027-01-03T10:00")
                hefsek("2027-01-07T15:00")
                bedikah("2027-01-08T09:00")
                bedikah("2027-01-13T17:05")
            }
        assertEquals(
            MissingBedikah(7, asked = true, LocalDate(2027, 1, 14), startsAgain = true, byOtherDays = true),
            h.status("2027-01-15T12:00", REMINDED).missingBedikah,
        )
    }

    @Test
    fun aHefsekIsDueTodayFromItsFirstDayUntilThatDaysSunset() {
        // Synthetic. In Fairbanks the sun sets at about 12:43 AM, and the earliest hefsek is on 14 June.
        val h = History(TestPlaces.fairbanks).apply { sighting("2026-06-10T10:00") }

        fun due(at: String) = assertIs<NextEntry.Hefsek>(h.status(at).next).deadlineToday
        assertNull(due("2026-06-14T00:20"), "still 13 June")
        val sunset = sunset(LocalDate(2026, 6, 14), h.place)
        assertEquals(sunset, due("2026-06-14T12:00"))
        assertEquals(sunset, due("2026-06-15T00:20"), "still 14 June")
        // Synthetic. In Naryan-Mar the sun rises for 28 May before 12 AM.
        val early = History(TestPlaces.naryanMar).apply { sighting("2026-05-20T10:00") }
        assertNotNull(assertIs<NextEntry.Hefsek>(early.status("2026-05-27T23:50").next).deadlineToday)
    }

    @Test
    fun aBedikahBeforeASunsetAfterMidnightIsForTheDayGoingOut() {
        val h = lateSunsetSeparation()
        val inTime = h.bedikah("2026-06-18T00:30")
        val afterSunset = h.bedikah("2026-06-19T00:55")
        val dates = h.timeline("2026-06-01", "2026-06-30").bedikahDates
        assertEquals(BedikahDate(LocalDate(2026, 6, 17), tooLate = false, tooEarly = null), dates[inTime.id])
        val early = BedikahDate(LocalDate(2026, 6, 19), tooLate = false, tooEarly = BedikahFrom.DAWN)
        assertEquals(early, dates[afterSunset.id])
    }

    @Test
    fun aBedikahFromDawnCountsInEveryMinhag() {
        // Synthetic. Day 1, Friday 8 January 2027, checked at 7:00 AM: after dawn, before sunrise (7:20 AM).
        // SA YD 196:4 with NG Niddah 58:8; SSH 196:4:4; KDT 5:5; DT p. קמב.
        val h = earlyDayOne().apply { bedikah("2027-01-09T09:00") }
        // At night it counts for no day.
        val night = earlyDayOne("03:00")
        PresetId.bases.map { Presets.of(it).copy(bedikos = EVERY_BEDIKAH) }.forEach { settings ->
            assertNull(h.status("2027-01-08T12:00", settings).missingBedikah, settings.preset.key)
            assertEquals(LocalDate(2027, 1, 8), h.sevenDays(settings).first(), settings.preset.key)
            val missing = assertNotNull(night.status("2027-01-09T12:00", settings).missingBedikah, settings.preset.key)
            assertEquals(1, missing.day)
        }
    }

    @Test
    fun aBedikahCountsFromTheLaterDawnWhereTheSeferNamesNoMeasure() {
        // Synthetic. Yisroel Vehazmanim 1:6, p. ב: what has to be done by day goes by the later dawn, and only what
        // has to end by dawn, as mikvah night does, by the earlier.
        listOf(PresetId.CHASSIDISH, PresetId.GENERAL_ASHKENAZI, PresetId.MORDECHAI_WILLIG).forEach {
            val settings = Presets.of(it)
            assertFalse(countsOnDay1(settings, Dawn.DEGREES_19_8, 1.minutes), it.key)
            assertFalse(countsOnDay1(settings, Dawn.DEGREES_16_1, -1.minutes), it.key)
            assertTrue(countsOnDay1(settings, Dawn.DEGREES_16_1, 1.minutes), it.key)
        }
    }

    @Test
    fun askedEachTimeAboutDawnABedikahCountsNoSoonerThanByHerMinhag() {
        PresetId.bases.forEach { preset ->
            val own = Presets.of(preset)
            val each = askedEachTime(RavQuestion.EARLY_DAWN, own)
            Dawn.entries.forEach { dawn ->
                val ofHerMinhag = countsOnDay1(own, dawn, 1.minutes)
                assertTrue(ofHerMinhag || !countsOnDay1(each, dawn, 1.minutes), "${preset.key}, $dawn")
            }
        }
    }

    /** Whether a bedikah [after] that [dawn] of day 1, 8 January 2027, counts by [settings]. */
    private fun countsOnDay1(
        settings: HalachicSettings,
        dawn: Dawn,
        after: Duration,
    ): Boolean {
        val day1 = LocalDate(2027, 1, 8)
        val h = mikvahDue(LocalDate(2027, 1, 14))
        val bedikah = h.add(EntryType.BEDIKAH, dawnOf(day1, dawn) + after)
        return h
            .timeline("$day1", "$day1", settings)
            .bedikahDates
            .getValue(bedikah.id)
            .counts
    }

    @Test
    fun aBedikahRecordedTooEarlyOnDayOneIsForHerRavOnlyWhereHeIsAskedEachTime() {
        val h = earlyDayOne("03:00")

        fun forRav(settings: HalachicSettings) =
            assertNotNull(h.status("2027-01-09T12:00", settings).missingBedikah, settings.base.key).forRav
        PresetId.bases.forEach { preset ->
            assertFalse(forRav(Presets.of(preset)), preset.key)
            assertTrue(forRav(askedEachTime(RavQuestion.MISSED_BEDIKAH_DAY, preset)), preset.key)
        }
    }

    @Test
    fun aBedikahBeforeSunriseCountsForNoDayByTheStricterOption() {
        // Synthetic, as above. Day 1's only bedikah counts for no day, so once it is over day 1 is missed and the count
        // starts a day later, both on the stricter side.
        val h = earlyDayOne().apply { bedikah("2027-01-09T09:00") }
        assertEquals(
            LocalDate(2027, 1, 9),
            h
                .timeline("2027-01-01", "2027-01-31", fromSunrise)
                .dayOne(),
        )
        assertEquals(
            MissingBedikah(
                1,
                asked = false,
                LocalDate(2027, 1, 8),
                recorded = true,
                countedAsMissed = true,
            ),
            h.status("2027-01-09T12:00", fromSunrise).missingBedikah,
        )
        // Where her rav is asked each time, one recorded but too early is a question for him, unless another counts.
        val asked = askedEachTime(RavQuestion.BEDIKAH_BEFORE_SUNRISE)
        val later = History().apply { cycle("2027-01-03T10:00") }
        later.bedikah("2027-01-08T07:00")
        later.bedikah("2027-01-08T12:00")
        assertEquals(emptyList(), later.timeline("2027-01-08", "2027-01-08", asked).ravQuestions())
        assertEquals(
            listOf(RavQuestion.BEDIKAH_BEFORE_SUNRISE),
            h.timeline("2027-01-08", "2027-01-08", asked).ravQuestions(),
        )
        // On a day between the count does not need it, so it is no question, only noted (ADR 0103).
        val between = History().apply { cycle("2027-01-03T10:00") }
        between.bedikah("2027-01-08T12:00")
        between.bedikah("2027-01-10T07:00")
        assertEquals(emptyList(), between.timeline("2027-01-10", "2027-01-10", asked).ravQuestions())
        assertEquals(
            MissingBedikah(3, asked = false, LocalDate(2027, 1, 10), recorded = true),
            between.status("2027-01-11T12:00", asked).missingBedikah,
        )
    }

    @Test
    fun aMissedFirstOrLastDayAddsADayToTheSeven() {
        // Synthetic. A hefsek on 7 January: the seven days are 8 to 14 January, mikvah night after the 14th.
        val h =
            History().apply {
                sighting("2027-01-03T10:00")
                hefsek("2027-01-07T15:00")
            }
        // She says she missed day 1: the count starts a day later (BB 16:1).
        h.add(EntryType.MISSED_BEDIKAH, "2027-01-08T12:00")
        assertEquals((LocalDate(2027, 1, 9)..LocalDate(2027, 1, 15)).toList(), h.sevenDays())
        // And day 7, with none between: seven new days (BB 16, Shaar Habayis s.k. ד*, p. קצח).
        h.add(EntryType.MISSED_BEDIKAH, "2027-01-15T12:00")
        val anew = (LocalDate(2027, 1, 16)..LocalDate(2027, 1, 22)).toList()
        assertEquals(anew, h.sevenDays())
        // With one between, one more day, its last (BB 16:2).
        h.bedikah("2027-01-11T09:00")
        // The missed day 7 is made up for by 16 January, and is not one of the seven.
        val oneMore = (LocalDate(2027, 1, 9)..LocalDate(2027, 1, 14)).toList() + LocalDate(2027, 1, 16)
        assertEquals(oneMore, h.sevenDays())
        // So the day she makes it up on is day 7 of 7, not day 8.
        assertEquals(7, h.status("2027-01-16T12:00").sevenDaysDay)
        // The same by Chabad (TK 17:11), the Sephardi presets (Pischei Taharah, pp. תפב to תפג) and R. Ovadia (THK 13:40).
        listOf(PresetId.CHABAD, PresetId.SHULCHAN_ARUCH, PresetId.OVADIA_YOSEF).forEach {
            assertEquals(oneMore, h.sevenDays(Presets.of(it)), it.key)
        }
        // By the stricter option of Custom a missed day 7 starts the seven days again whatever was between.
        assertEquals(anew, h.sevenDays(customSeparation { it.copy(missedBedikahDay = MissedBedikahDay.RECOUNT) }))
        // By the lenient option her answer changes nothing.
        assertEquals((LocalDate(2027, 1, 8)..LocalDate(2027, 1, 14)).toList(), h.sevenDays(askRav))
    }

    @Test
    fun moreThanFiveDaysWithNoBedikahStartTheSevenDaysAgain() {
        // TK 17:12, p. שט, and BB 16, Shaar Habayis s.k. ד*: days 1, 3 and 9 join; 1, 2 and 9 do not, nor 1, 3 and 10.
        // Synthetic: day 1 is 9 January 2027, and she says she missed each day from day 7 to the one before the last.
        fun day(number: Int) = LocalDate(2027, 1, 8 + number)

        fun sevenDays(
            between: Int,
            next: Int,
            settings: HalachicSettings,
        ): List<LocalDate> {
            val h = sevenDaysCheckedOn("${day(1)}", "${day(between)}", "${day(next)}")
            (7..<next).forEach { h.add(EntryType.MISSED_BEDIKAH, "${day(it)}T12:00") }
            return h.sevenDays(settings)
        }

        fun joined(next: Int) = (day(1)..day(6)).toList() + day(next)

        fun anew(next: Int) = (day(next)..day(next + 6)).toList()
        listOf(PresetId.CHASSIDISH, PresetId.CHABAD, PresetId.SHULCHAN_ARUCH, PresetId.OVADIA_YOSEF).forEach {
            val settings = Presets.of(it)
            assertEquals(joined(8), sevenDays(2, 8, settings), it.key)
            assertEquals(joined(9), sevenDays(3, 9, settings), it.key)
            assertEquals(anew(9), sevenDays(2, 9, settings), it.key)
            assertEquals(anew(10), sevenDays(3, 10, settings), it.key)
        }
        // SSH 196 s.k. ח, p. רפה: day 7 is needed for itself and not for the days that pass, so for him they join.
        assertEquals(joined(10), sevenDays(3, 10, Presets.of(PresetId.GENERAL_ASHKENAZI)))
    }

    @Test
    fun aBedikahAfterSunsetCountsForTheDayThatEndedAsLongAsHerSeferSays() {
        // Synthetic: day 7, 15 January 2027. Pischei Taharah 196:5, p. תפ; THK 13:37, p. קצו.
        val daySeven = LocalDate(2027, 1, 15)
        val minutes =
            mapOf(
                PresetId.CHASSIDISH to null,
                PresetId.GENERAL_ASHKENAZI to null,
                PresetId.CHABAD to null,
                PresetId.SHULCHAN_ARUCH to 13.5,
                PresetId.OVADIA_YOSEF to 60.0,
                PresetId.MORDECHAI_ELIYAHU to null,
            )
        for ((preset, after) in minutes) {
            val settings = Presets.of(preset)
            val end =
                after?.let { startingClock.seasonalMinutesAfterSunset(it, daySeven, brooklyn)!! } ?: sunset(daySeven)
            for ((at, counts) in listOf(end - 1.seconds to true, end to false)) {
                val h = sevenDaysCheckedOn("2027-01-09")
                val late = h.add(EntryType.BEDIKAH, at)
                val date = h.timeline("2027-01-01", "2027-01-31", settings).bedikahDates.getValue(late.id)
                assertEquals(BedikahDate(daySeven, tooLate = !counts, tooEarly = null), date, "${preset.key} at $at")
                // What she is told when she taps it then goes by the same.
                val snapshot = Engine.snapshot(h.entries, settings, brooklyn, at)
                assertEquals(!counts, snapshot.bedikahOver(daySeven), "${preset.key} at $at")
            }
        }
    }

    @Test
    fun aBedikahOfDayOneAfterSunsetCountsOnlyWhereHerSeferSaysSoOfEveryDay() {
        // Synthetic: day 1, 9 January 2027, checked in bein hashmashos alone, and day 7 by day. Toras Hataharah p. רסג
        // is lenient on day 7 where day 1 was checked in its time; THK 13:37 is on every day.
        val dayOne = LocalDate(2027, 1, 9)
        val h = sevenDaysCheckedOn("2027-01-15").apply { add(EntryType.BEDIKAH, sunset(dayOne) + 5.minutes) }
        val firstDays = PresetId.bases.filter { h.sevenDays(Presets.of(it)).first() == dayOne }
        assertEquals(listOf(PresetId.OVADIA_YOSEF), firstDays)
        // The day after is day 1 then, and one in its bein hashmashos counts for it no more than for the first.
        h.add(EntryType.BEDIKAH, sunset(dayOne.plusDays(1)) + 5.minutes)
        assertEquals(dayOne.plusDays(2), h.sevenDays(Presets.of(PresetId.SHULCHAN_ARUCH)).first())
    }

    @Test
    fun noDayIsAskedAboutWhileItsBedikahStillCounts() {
        // Synthetic: day 7, 15 January 2027, with none so far.
        val daySeven = LocalDate(2027, 1, 15)
        val h = sevenDaysCheckedOn("2027-01-09")
        for ((preset, minutes) in mapOf(PresetId.SHULCHAN_ARUCH to 13.5, PresetId.OVADIA_YOSEF to 60.0)) {
            val settings = Presets.of(preset).copy(bedikos = EVERY_BEDIKAH)
            val end = startingClock.seasonalMinutesAfterSunset(minutes, daySeven, brooklyn)!!

            fun asked(at: Instant) = h.status(at, settings).missingBedikos.lastOrNull { it.date == daySeven }
            assertNull(asked(sunset(daySeven) + 2.minutes), preset.key)
            assertNull(asked(end - 1.seconds), preset.key)
            val until = assertNotNull(asked(end), preset.key).countedUntil
            assertTrue(until != null && until <= end && until > end - 1.minutes, preset.key)
        }
        val asked = h.status(sunset(daySeven), REMINDED).missingBedikos.last()
        assertEquals(daySeven to null, asked.date to asked.countedUntil)
    }

    @Test
    fun aDayIsNotCountedAsMissedWhileItsBedikahStillCounts() {
        // Synthetic, R. Ovadia Yosef: day 7's only bedikah is at 3 AM, then a stain is asked about after its sunset.
        val daySeven = LocalDate(2027, 1, 15)
        for ((after, last) in listOf(10.minutes to daySeven, 60.minutes to daySeven.plusDays(1))) {
            val h = sevenDaysCheckedOn("2027-01-09", "2027-01-12").apply { bedikah("2027-01-15T03:00") }
            h.add(EntryType.SHAILAH, sunset(daySeven) + after)
            assertEquals(last, h.sevenDays(Presets.of(PresetId.OVADIA_YOSEF)).last(), "$after")
        }
    }

    @Test
    fun aMikvahEndsTheDaysBeforeItThoughABedikahCouldStillCount() {
        // Synthetic, R. Ovadia Yosef in June, when his hour after sunset is longer than the 72 minutes to nightfall: day
        // 7's only bedikah is at 2 AM, and the mikvah at nightfall is a night early at once, not only by a later entry.
        val daySeven = LocalDate(2026, 6, 22)
        val h =
            History().apply {
                sighting("2026-06-10T10:00")
                hefsek("2026-06-15T15:00")
                listOf("2026-06-16T09:00", "2026-06-18T09:00", "2026-06-22T02:00").forEach { bedikah(it) }
                mikvahAhead(daySeven)
            }
        val timeline = h.timeline("2026-06-01", "2026-06-30", Presets.of(PresetId.OVADIA_YOSEF))
        assertEquals(daySeven.plusDays(1), timeline.lastOfSeven())
        assertTrue(FlagKind.MIKVAH_EARLY in timeline.flagKinds())
    }

    @Test
    fun aBedikahThatCountsOutweighsHerAnswerThatSheMissedTheDay() {
        // Synthetic: she says that afternoon that she missed day 7, then checks in its time.
        val h = sevenDaysCheckedOn("2027-01-09", "2027-01-12")
        h.add(EntryType.MISSED_BEDIKAH, "2027-01-15T14:00")
        val dayAdded = PresetId.bases.filter { h.sevenDays(Presets.of(it)).last() != LocalDate(2027, 1, 15) }
        assertTrue(dayAdded.isNotEmpty())
        h.bedikah("2027-01-15T15:00")
        for (preset in dayAdded) {
            assertEquals(LocalDate(2027, 1, 15), h.sevenDays(Presets.of(preset)).last(), preset.key)
        }
    }

    @Test
    fun noBedikahAfterTheNextDaysMayBeginIsOfTheDayBeforeIt() {
        // Synthetic. In Naryan-Mar the sun rises for 28 May 2026 before 12 AM, well within an hour of its setting.
        val h =
            History(TestPlaces.naryanMar).apply {
                sighting("2026-05-19T10:00")
                hefsek("2026-05-24T15:00")
            }
        val early = h.bedikah("2026-05-28T00:10")
        val dates = h.timeline("2026-05-15", "2026-06-10", Presets.of(PresetId.OVADIA_YOSEF)).bedikahDates
        assertEquals(BedikahDate(LocalDate(2026, 5, 28), tooLate = false, tooEarly = null), dates[early.id])
        // Nor is she told so: in Fairbanks the next dawn is minutes after the sunset of day 2, at 12:45 AM.
        val settings = Presets.of(PresetId.OVADIA_YOSEF).copy(bedikos = EVERY_BEDIKAH)
        val asked = lateSunsetSeparation().status("2026-06-18T12:00", settings).missingBedikos
        val until = assertNotNull(asked.single { it.date == LocalDate(2026, 6, 17) }.countedUntil)
        assertTrue(until < startingClock.boundaries(LocalDate(2026, 6, 18), TestPlaces.fairbanks).sunrise - 1.hours)
    }

    @Test
    fun aBedikahAfterMidnightThatStillCountsIsOfTheDayBeforeIt() {
        // Synthetic. In Fairbanks the sun sets on 17 June 2026 at about 12:45 AM.
        val h = lateSunsetSeparation()
        val late = h.bedikah("2026-06-18T01:10")
        val anHour = customSeparation { it.copy(bedikahAfterSunset = BedikahAfterSunset.COUNTS_FOR_AN_HOUR) }
        val dates = h.timeline("2026-06-01", "2026-06-30", anHour).bedikahDates
        assertEquals(BedikahDate(LocalDate(2026, 6, 17), tooLate = false, tooEarly = null), dates[late.id])
    }

    @Test
    fun daysCountedAsMissedAreJudgedOnlyByRealEntriesAndTheLatestIsNamed() {
        // Synthetic: day 1's only bedikah before sunrise; an estimated mikvah ahead does not make the day over.
        val h = earlyDayOne()
        val estimate = Entry("estimate", EntryType.MIKVAH, h.at("2027-01-14T19:00"), brooklyn, estimated = true)
        h.entries += estimate
        val withEstimate = h.timeline("2027-01-01", "2027-01-31", fromSunrise)
        h.entries -= estimate
        assertEquals(
            LocalDate(2027, 1, 8),
            withEstimate.dayOne(),
        )
        // Day 1 then counts as missed, and the new day 7, 15 January, has only a bedikah after sunset: Today names it.
        h.bedikah("2027-01-09T09:00")
        h.bedikah("2027-01-15T20:00")
        assertEquals(
            MissingBedikah(
                7,
                asked = false,
                LocalDate(2027, 1, 15),
                recorded = true,
                countedAsMissed = true,
                byOtherDays = true,
            ),
            h.status("2027-01-16T12:00", fromSunrise).missingBedikah,
        )
    }

    @Test
    fun aCountASightingCancelledRaisesNoQuestionAboutItsBedikos() {
        // Synthetic: day 1's bedikah before sunrise, then a sighting on 10 January ends the count.
        val h = earlyDayOne().apply { sighting("2027-01-10T10:00") }
        val asked = askedEachTime(RavQuestion.BEDIKAH_BEFORE_SUNRISE)
        assertEquals(emptyList(), h.timeline("2027-01-08", "2027-01-08", asked).ravQuestions())
    }

    @Test
    fun aMissedDayOneLeavesTheHaflagahCountedFromTheHefsek() {
        // Synthetic, Chabad: onahs of the haflagah are counted from the night after the hefsek (KDT 8:9), missed day or
        // not, so a missed day 1 changes no vest.
        fun history(missed: Boolean) =
            History().apply {
                sighting("2027-01-03T10:00")
                hefsek("2027-01-07T15:00")
                if (missed) add(EntryType.MISSED_BEDIKAH, "2027-01-08T12:00")
                mikvah("2027-01-15T20:00")
                sighting("2027-02-01T10:00")
                hefsek("2027-02-05T15:00")
            }

        fun haflagah(missed: Boolean) =
            history(missed)
                .timeline(Presets.of(PresetId.CHABAD), LocalDate(2027, 2, 2), LocalDate(2027, 3, 31))
                .onahs
                .filter { o -> o.reasons.any { it is Reason.Haflagah } }
                .map { it.slot }
        assertTrue(haflagah(missed = false).isNotEmpty())
        assertEquals(haflagah(missed = false), haflagah(missed = true))
    }

    @Test
    fun aMissedDayOneStartsTheSevenDaysADayLaterEvenWhenTheyStartAgain() {
        // Synthetic: day 1 missed; by R. Ovadia Yosef's preset too, the count starts on the day after it.
        val h =
            History().apply {
                sighting("2027-01-03T10:00")
                hefsek("2027-01-07T15:00")
                add(EntryType.MISSED_BEDIKAH, "2027-01-08T12:00")
            }
        val recount = h.timeline(Presets.of(PresetId.OVADIA_YOSEF), LocalDate(2027, 1, 1), LocalDate(2027, 1, 31))
        assertEquals((LocalDate(2027, 1, 9)..LocalDate(2027, 1, 15)).toList(), recount.cycles.single().sevenDays)
    }

    /** R. Mordechai Eliyahu's, for a woman reminded of day 7 alone, as a day between is said after it. */
    private val rme =
        Presets.of(PresetId.MORDECHAI_ELIYAHU).copy(bedikos = BedikahPlan(mapOf(7 to setOf(BedikahTime.MORNING))))

    private fun lastDayOf(h: History) = h.timeline("2027-01-01", "2027-01-31", rme).lastOfSeven()

    /** "כיון שלא עבר בין בדיקה לבדיקה יותר מחמישה ימים": DTH 14, question א, p. 191 [187]. */
    @Test
    fun forRMordechaiEliyahuAMissedDaySevenIsMadeUpThatNightWhenSheCheckedWithinFiveDays() {
        val h = sevenDaysCheckedOn("2027-01-09", "2027-01-11")

        fun missing(at: String) = h.status(at, rme).missingBedikah
        val checkFirst = MissingBedikah(7, asked = false, LocalDate(2027, 1, 15), checkFirst = true)
        assertEquals(checkFirst, missing("2027-01-15T20:00"))
        assertTrue(StatusLine.BedikahMissing(checkFirst) in h.todayView("2027-01-15T20:00", rme).lines)
        // It outranks a caution for the whole cycle, of a hefsek after sunset, which put day 7 a day later.
        val cautioned =
            sevenDaysCheckedOn(
                "2027-01-10",
                "2027-01-12",
                hefsekAt = "19:00",
            ).todayView("2027-01-17T12:00", rme)
        assertTrue(cautioned.lines.any { it is StatusLine.BedikahMissing && it.missing.checkFirst }, "$cautioned")
        assertEquals(LocalDate(2027, 1, 15), lastDayOf(h))
        // Made that night, before midnight or after it, nothing is missing, also after the day after it.
        listOf("2027-01-15T19:00", "2027-01-16T01:00").forEach { night ->
            val made = h.bedikah(night)
            assertNull(missing("2027-01-16T02:00"), night)
            assertNull(missing("2027-01-16T20:00"), night)
            assertEquals(LocalDate(2027, 1, 15), lastDayOf(h))
            h.entries -= made
        }
    }

    @Test
    fun forRMordechaiEliyahuAMissedDaySevenNotMadeUpIsAskedAboutAndStartsTheSevenDaysAgain() {
        // Synthetic: the day after day 7, 16 January, is over with no bedikah, so it is more than he permits.
        val h = sevenDaysCheckedOn("2027-01-09", "2027-01-11")
        assertEquals(
            MissingBedikah(7, asked = true, LocalDate(2027, 1, 15), startsAgain = true, byOtherDays = true),
            h.status("2027-01-16T20:00", rme).missingBedikah,
        )
        // Until she answers, mikvah night stays, also with one on day 7 that was too early, of which she is told.
        assertEquals(LocalDate(2027, 1, 15), lastDayOf(h))
        val tooEarly = listOf(h.bedikah("2027-01-15T04:00"), h.bedikah("2027-01-17T09:00"))
        assertEquals(LocalDate(2027, 1, 15), lastDayOf(h))
        assertEquals(
            MissingBedikah(7, asked = false, LocalDate(2027, 1, 15), recorded = true),
            h.status("2027-01-17T12:00", rme).missingBedikah,
        )
        h.entries -= tooEarly
        h.add(EntryType.MISSED_BEDIKAH, "2027-01-15T12:00")
        assertEquals(LocalDate(2027, 1, 22), lastDayOf(h))
        // One made after the sunset of the 16th is too late to make up for it, and for the 16th, which counts as missed.
        val late = h.bedikah("2027-01-16T20:00")
        assertEquals(LocalDate(2027, 1, 23), lastDayOf(h))
        h.entries -= late
        // Nor does one on day 7 that was too early take her answer back, once a later day has an entry.
        val early = listOf(h.bedikah("2027-01-15T04:00"), h.bedikah("2027-01-17T09:00"))
        assertEquals(LocalDate(2027, 1, 22), lastDayOf(h))
        h.entries -= early
        // One she did make that night, entered after her answer, leaves it as it was.
        h.bedikah("2027-01-15T19:00")
        assertEquals(LocalDate(2027, 1, 15), lastDayOf(h))
    }

    @Test
    fun theCheckBeforeTheMikvahIsSaidBeforeADayOneCountedAsMissedAndBesideACautionAboutTheNight() {
        // Synthetic: day 1's bedikah came before dawn, so the seven days began a day later, and day 7 is the 16th.
        val early = sevenDaysCheckedOn("2027-01-10", "2027-01-12").apply { bedikah("2027-01-09T03:00") }
        val dayOneToo =
            rme.copy(bedikos = BedikahPlan(listOf(1, 7).associateWith { setOf(BedikahTime.MORNING) }))
        assertEquals(
            MissingBedikah(7, asked = false, LocalDate(2027, 1, 16), checkFirst = true),
            early.status("2027-01-16T20:00", dayOneToo).missingBedikah,
        )
        // Tisha B'Av 5789 is put off to the night after Shabbos, 21 July 2029; by this option mikvah night stays.
        val stays = rme.copy(separation = rme.separation.copy(tishaBavPutOff = TishaBavPutOff.ASK_RAV))
        val fast =
            History().apply {
                sighting("2029-07-09T10:00")
                hefsek("2029-07-14T15:00")
                listOf("2029-07-15", "2029-07-17").forEach { bedikah("${it}T09:00") }
            }
        val (first, second) = fast.todayView("2029-07-21T22:00", stays).lines
        assertTrue((first as StatusLine.BedikahMissing).missing.checkFirst)
        assertTrue((second as StatusLine.Cautioned).caution.onMikvahNight)
    }

    @Test
    fun forRMordechaiEliyahuTheSevenDaysStartAgainAfterALongerGapOrAMissedDayOne() {
        val sixDays = sevenDaysCheckedOn("2027-01-09", "2027-01-10")
        assertEquals(
            MissingBedikah(7, asked = true, LocalDate(2027, 1, 15), startsAgain = true, byOtherDays = true),
            sixDays.status("2027-01-15T20:00", rme).missingBedikah,
        )
        sixDays.add(EntryType.MISSED_BEDIKAH, "2027-01-15T12:00")
        assertEquals(LocalDate(2027, 1, 22), lastDayOf(sixDays))
        val dayOne = sevenDaysCheckedOn("2027-01-11").apply { add(EntryType.MISSED_BEDIKAH, "2027-01-09T12:00") }
        assertEquals(LocalDate(2027, 1, 16), lastDayOf(dayOne))
    }

    @Test
    fun aMissedLastDayIsAnsweredButAMissedDayBetweenIsStillSaid() {
        // Synthetic: bedikos on days 1, 2, 4, 5 and 6; she says she missed days 3 and 7.
        val h =
            History().apply {
                sighting("2027-01-03T10:00")
                hefsek("2027-01-07T15:00")
                listOf(8, 9, 11, 12, 13).forEach { bedikah("2027-01-${it.toString().padStart(2, '0')}T09:00") }
                add(EntryType.MISSED_BEDIKAH, "2027-01-10T12:00")
                add(EntryType.MISSED_BEDIKAH, "2027-01-14T12:00")
            }
        // Day 7 missed added a day; it is not asked about again. Day 3 missed is still one of the seven.
        assertEquals(
            MissingBedikah(3, asked = false, LocalDate(2027, 1, 10)),
            h.status("2027-01-15T12:00", REMINDED).missingBedikah,
        )
        val days = (LocalDate(2027, 1, 8)..LocalDate(2027, 1, 13)).toList() + LocalDate(2027, 1, 15)
        assertEquals(days, h.sevenDays())
        assertEquals(
            MissingBedikah(3, asked = false, LocalDate(2027, 1, 10)),
            h.status("2027-01-11T12:00", REMINDED).missingBedikah,
        )
    }

    @Test
    fun mikvahNightEndsAtTheEarlierDawn() {
        // Synthetic: mikvah night after 14 January 2027 ends at dawn on 15 January, at 19.8° (Yisroel Vehazmanim 1:6).
        val end =
            assertNotNull(
                mikvahDue(LocalDate(2027, 1, 14))
                    .timeline("2027-01-01", "2027-01-20")
                    .cycles
                    .single()
                    .mikvahNightEnd,
            )
        val morning = LocalDate(2027, 1, 15)
        assertEquals(dawnOf(morning, Dawn.DEGREES_19_8), end)
        assertTrue(end < dawnOf(morning, Dawn.DEGREES_16_1))
    }

    @Test
    fun aMikvahNightAfterShabbosStaysWhenTheNextNightIsYomKippur() {
        // The seven days end on Shabbos 9 October 2027; Yom Kippur begins the next evening, Sunday 10 October.
        val h = History()
        h.sighting("2027-09-27T10:00")
        h.hefsek("2027-10-02T15:00")
        val next = customSeparation { it.copy(mikvahNightAfterRestDay = MikvahNightAfterRestDay.NEXT_NIGHT) }
        val cycle = h.timeline("2027-09-25", "2027-10-15", next).cycles.single()
        assertEquals(LocalDate(2027, 10, 9), cycle.sevenDays.last())
        assertEquals(nightfall(LocalDate(2027, 10, 9)), cycle.mikvahNight)
        assertEquals(MikvahPreparation(LocalDate(2027, 10, 8), yomTov = false, after = true), cycle.preparation)
    }

    @Test
    fun aShailahWhilePermittedIsPendingUntilAnsweredAndEntriesGoOn() {
        val h = History()
        h.cycle("2027-01-03T10:00")
        h.shailah("2027-01-20T12:00")
        // She stays apart until it is answered (Code of Jewish Family Purity, p. 24): Today shows it as Apart
        // (TodayViewTest). A sighting can still be entered meanwhile.
        val pending = h.status("2027-01-20T13:00")
        assertEquals("shailah-4", pending.pendingShailah?.entryId)
        assertIs<NextEntry.Sighting>(pending.next)
        val answered = History().apply { cycle("2027-01-03T10:00") }
        answered.shailah("2027-01-20T12:00", ShailahOutcome.CONTINUE)
        assertEquals(null, answered.status("2027-01-20T13:00").pendingShailah)
    }

    @Test
    fun aWeekdayMikvahNightNeedsNoPreparationDay() {
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.hefsek("2027-01-07T15:00")
        assertNull(
            h
                .timeline("2027-01-01", "2027-01-20")
                .cycles
                .single()
                .preparation,
        )
    }

    /** The earliest hefsek date and the flags of a sighting [minutes] after sunset on [date]. */
    private fun afterSunset(
        minutes: Int,
        settings: HalachicSettings = Presets.of(PresetId.CHASSIDISH),
        h: History = History(),
        date: LocalDate = LocalDate(2027, 1, 3),
    ): Pair<LocalDate, List<FlagKind>> {
        h.sightingAfterSunset(date, minutes)
        val t = h.timeline(settings, date.plusDays(-1), date.plusDays(20))
        return t.cycles.last().earliestHefsekDate to t.flagKinds()
    }

    @Test
    fun aSightingAfterSunsetCountsTheDayBeforeUntilRabbeinuTamsBeinHashmashos() {
        // BB 14:3: until Rabbeinu Tam's bein hashmashos, 58.5 minutes after sunset, it counts as Sunday; in it, Monday
        // counts (Berachas Yehudah 16:7, p. רס).
        assertEquals(LocalDate(2027, 1, 7) to emptyList(), afterSunset(50))
        assertEquals(LocalDate(2027, 1, 8) to listOf(FlagKind.BEIN_HASHMASHOS_SIGHTING), afterSunset(65))
        assertEquals(LocalDate(2027, 1, 8) to emptyList(), afterSunset(80))
        // The later day from sunset, noted until nightfall.
        val later = customSeparation { it.copy(sightingAfterSunset = SightingAfterSunset.LATER_DAY) }
        assertEquals(LocalDate(2027, 1, 8) to listOf(FlagKind.BEIN_HASHMASHOS_SIGHTING), afterSunset(10, later))
        // But where both onahs are kept for its vestos, it does not count as the night alone.
        val both = later.copy(vestos = later.vestos.copy(beinHashmashosSighting = BeinHashmashosSighting.BOTH_ONAHS))
        assertEquals(LocalDate(2027, 1, 8) to emptyList(), afterSunset(10, both))
        // Where her rav is asked each time, his question too, of the minutes her minhag has in doubt.
        val asked = listOf(FlagKind.BEIN_HASHMASHOS_SIGHTING, FlagKind.STRICTER_DEFAULT)
        val question = RavQuestion.SIGHTING_AFTER_SUNSET
        assertEquals(asked, afterSunset(10, askedEachTime(question, PresetId.SHULCHAN_ARUCH)).second)
        assertEquals(asked, afterSunset(65, askedEachTime(question)).second)
        assertEquals(emptyList(), afterSunset(50, askedEachTime(question)).second)
    }

    @Test
    fun theDayBeforeIsDayOneOfTheNiddahDays() {
        val h = History().apply { sightingAfterSunset(LocalDate(2027, 1, 3), 30) }
        assertEquals(2, h.status("2027-01-04T12:00").niddahDay)
    }

    @Test
    fun aSightingAfterSunsetInTheSevenDaysKeepsItsOwnDay() {
        // No five days after a sighting in the seven days (BB 14:4): the hefsek from the next day, which is day 1.
        val h = History().apply { sighting("2026-12-20T10:00").also { hefsek("2026-12-24T15:00") } }
        assertEquals(LocalDate(2026, 12, 28), afterSunset(30, h = h, date = LocalDate(2026, 12, 27)).first)
        assertEquals(1, h.status("2026-12-28T12:00").niddahDay)
    }

    @Test
    fun onAGuessedSunsetTheDayAfterCounts() {
        // Midsummer in Tromsø: the sun does not set, so sunset is the 18:00 fallback.
        val h = History(TestPlaces.tromso)
        val (earliest, flags) = afterSunset(30, h = h, date = LocalDate(2027, 6, 20))
        assertEquals(LocalDate(2027, 6, 25), earliest)
        assertEquals(listOf(FlagKind.BEIN_HASHMASHOS_SIGHTING), flags)
    }

    @Test
    fun todayCountsTheDayASightingNowWouldCountAs() {
        // Synthetic: seen 10 minutes after sunset on Sunday Jan 3, it counts as Sunday (BB 14:3), and so does now.
        val sunday = LocalDate(2027, 1, 3)
        val h = History().apply { sightingAfterSunset(sunday, 10) }
        val sunset = sunset(sunday)
        val soon = h.status(sunset + 15.minutes)
        assertEquals(1, soon.niddahDay)
        assertEquals(LocalDate(2027, 1, 7), assertIs<NextEntry.Hefsek>(soon.next).earliestDate)
        // From Rabbeinu Tam's bein hashmashos, 58.5 minutes after sunset, Monday has begun.
        val later = h.status(sunset + 65.minutes)
        assertEquals(2, later.niddahDay)
        // With the later day from sunset, the sighting is Monday's, and so is now: day 1.
        val atSunset = customSeparation { it.copy(sightingAfterSunset = SightingAfterSunset.LATER_DAY) }
        assertEquals(1, h.status(sunset + 15.minutes, atSunset).niddahDay)
    }

    @Test
    fun everyEveningOfTheNiddahDaysCountsAsADaySightingThenWould() {
        // Synthetic: a daytime sighting on Sunday Jan 3; on Tuesday the count moves on at Rabbeinu Tam's bein
        // hashmashos, as the day a sighting then would count as (BB 14:3), not at sunset.
        val h = History().apply { sighting("2027-01-03T10:00") }
        val sunset = sunset(LocalDate(2027, 1, 5))
        assertEquals(3, h.status(sunset + 15.minutes).niddahDay)
        assertEquals(4, h.status(sunset + 65.minutes).niddahDay)
    }

    @Test
    fun aSightingInTheSevenDaysCountsFromSunsetOnToday() {
        // Synthetic. BB 14:4: a sighting in the seven days has no five days, so it and Today go by sunset.
        val day3 = LocalDate(2026, 12, 6)
        val h = sampleSeparation().apply { sightingAfterSunset(day3, 10) }
        val now = h.status(sunset(day3) + 15.minutes)
        assertEquals(1, now.niddahDay)
    }

    @Test
    fun theButtonFollowsTheCycle() {
        val h = History()
        assertIs<NextEntry.Sighting>(h.status("2027-01-02T12:00").next)
        h.sighting("2027-01-03T10:00")
        val niddah = h.status("2027-01-05T12:00")
        assertEquals(3, niddah.niddahDay)
        val hefsek = assertIs<NextEntry.Hefsek>(niddah.next)
        assertEquals(LocalDate(2027, 1, 7), hefsek.earliestDate)
        assertNull(hefsek.deadlineToday)
        assertIs<NextEntry.Hefsek>(h.status("2027-01-08T12:00").next).also { assertTrue(it.deadlineToday != null) }
        // After sunset the day of the hefsek has passed.
        assertIs<NextEntry.Hefsek>(h.status("2027-01-08T19:00").next).also { assertNull(it.deadlineToday) }

        h.hefsek("2027-01-07T15:00")
        val seven = h.status("2027-01-10T12:00")
        assertEquals(3, seven.sevenDaysDay)
        // Day 1 begins at sunset after the hefsek; day 7 lasts until nightfall.
        assertEquals(0, h.status("2027-01-07T16:00").sevenDaysDay)
        assertEquals(1, h.status("2027-01-07T19:00").sevenDaysDay)
        assertEquals(7, h.status("2027-01-14T17:00").sevenDaysDay)
        assertIs<NextEntry.Mikvah>(seven.next)
        assertEquals(PeriodKind.BEFORE_MIKVAH, h.status("2027-01-14T23:30").kind)

        h.mikvah("2027-01-14T20:00")
        val permitted = h.status("2027-01-20T12:00")
        assertIs<NextEntry.Sighting>(permitted.next)
        assertEquals("night of 2027-01-31", permitted.nextOnah?.slot.toString())
    }

    @Test
    fun onAYomTovBeforeShabbosTheHefsekIsByCandleLighting() {
        // Pesach 2027 in Brooklyn: Thursday and Friday 22 and 23 April are Yom Tov, then Shabbos (pp. 26 to 27).
        fun times(day: Int) = startingClock.boundaries(LocalDate(2027, 4, day), brooklyn)

        fun deadline(day: Int) = startingClock.hefsekDeadline(LocalDate(2027, 4, day), brooklyn)
        assertEquals(times(21).candleLighting, deadline(21))
        assertEquals(times(22).sunset, deadline(22))
        assertEquals(times(23).candleLighting, deadline(23))

        // Once Friday's candles are lit, the next hefsek is on Shabbos.
        val h = History().apply { sighting("2027-04-15T10:00") }
        val friday = assertIs<NextEntry.Hefsek>(h.status("2027-04-23T12:00").next)
        assertEquals(times(23).candleLighting, friday.deadlineToday)
        assertTrue(h.at("2027-04-23T19:30") in times(23).candleLighting..times(23).sunset)
        val lit = assertIs<NextEntry.Hefsek>(h.status("2027-04-23T19:30").next)
        assertNull(lit.deadlineToday)
        assertEquals(LocalDate(2027, 4, 24), lit.nextDate)

        // Shabbos 19 May 2029, the eve of Shavuos: candles are lit after nightfall, so the hefsek is by sunset.
        val shabbos = LocalDate(2029, 5, 19)
        assertFalse(startingClock.calendarDay(shabbos, brooklyn).isYomTov)
        assertEquals(JewishCalendar.SHAVUOS, startingClock.calendarDay(shabbos.plusDays(1), brooklyn).holiday)
        assertEquals(
            sunset(shabbos),
            startingClock.hefsekDeadline(shabbos, brooklyn),
        )
    }

    @Test
    fun aSightingWeeksAfterMikvahNightWithNoMikvahIsANewPeriodNotARestart() {
        // Most likely a mikvah not entered: the full minimum days, not a hefsek the same day.
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.hefsek("2027-01-07T15:00")
        h.sighting("2027-02-01T10:00")
        val t = h.timeline("2027-01-01", "2027-02-10")
        val next = t.cycles.last()
        assertEquals(false, next.isRestart)
        assertEquals(LocalDate(2027, 2, 5), next.earliestHefsekDate)
        assertTrue(FlagKind.MISSING_ENTRIES in t.flagKinds())
        // Days after mikvah night, before any mikvah, it is still a sighting before the mikvah.
        val soon = History()
        soon.sighting("2027-01-03T10:00")
        soon.hefsek("2027-01-07T15:00")
        soon.sighting("2027-01-17T10:00")
        assertTrue(
            soon
                .timeline("2027-01-01", "2027-01-20")
                .cycles
                .last()
                .isRestart,
        )
    }

    @Test
    fun aSecondHefsekCountsTheSevenDaysAgainFromIt() {
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.hefsek("2027-01-07T15:00")
        h.hefsek("2027-01-09T15:00")
        val t = h.timeline("2027-01-01", "2027-01-20")
        assertEquals(
            LocalDate(2027, 1, 16),
            t.lastOfSeven(),
        )
        assertEquals("hefsek-3", t.cycles.single().hefsekId)
        assertTrue(FlagKind.HEFSEK_AGAIN in t.flagKinds())
        assertEquals(PeriodKind.SEVEN_DAYS, h.status("2027-01-15T12:00").kind)
    }

    @Test
    fun aHefsekTooEarlyIsNoLongerAWarningOnceAHefsekCounts() {
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.hefsek("2027-01-05T15:00")
        assertEquals(listOf(FlagKind.HEFSEK_TOO_EARLY), h.status("2027-01-06T12:00").warnings.map { it.kind })
        h.hefsek("2027-01-07T15:00")
        assertTrue(h.status("2027-01-08T12:00").warnings.isEmpty())
    }

    @Test
    fun aRequiredBedikahIsNotHiddenByALaterReminder() {
        // Day 31 needs a bedikah; a haflagah of 33 two days later only reminds (Bneh Beisecha 11:1).
        val h = History()
        h.cycle("2027-01-03T10:00")
        h.cycle("2027-02-04T10:00")
        val status = h.status("2027-03-08T20:00")
        assertEquals(BedikahOnOnah.REQUIRED, status.bedikahNeeded?.bedikah)
        assertEquals(LocalDate(2027, 3, 6), status.bedikahNeeded?.slot?.dayDate)
    }

    /** What the hefsek to come is at [now]: its next date, and its deadline while that is today. */
    private fun History.nextHefsek(
        now: String,
        settings: HalachicSettings = Presets.of(PresetId.CHASSIDISH),
    ) = assertIs<NextEntry.Hefsek>(status(now, settings).next, now).let { it.nextDate to it.deadlineToday }

    @Test
    fun aBedikahNotCleanMovesTheHefsekToTomorrow() {
        // The first day for a hefsek is Thursday Dec 3. A try at 9 PM, or at 1 AM, is still of Thursday.
        val friday = LocalDate(2026, 12, 4)
        for (failed in listOf("2026-12-03T15:00", "2026-12-03T21:00", "2026-12-04T01:00")) {
            val history = sampleSighting().apply { bloodOnBedikah(failed) }
            assertEquals(friday, history.nextHefsek("2026-12-04T01:30").first, failed)
        }
        val history = sampleSighting().apply { bloodOnBedikah("2026-12-03T15:00") }
        assertEquals(LocalDate(2026, 12, 3), history.nextHefsek("2026-12-03T14:30").first, "before the try")
        for (now in listOf("2026-12-03T15:30", "2026-12-03T21:00")) {
            assertEquals(friday to null, history.nextHefsek(now), now)
        }
        // From 12 AM Friday is today, as on every day of the wait.
        val candles = startingClock.boundaries(friday, brooklyn).candleLighting
        assertEquals(friday to candles, history.nextHefsek("2026-12-04T00:30"))
        assertEquals(
            listOf(FailedTry(history.at("2026-12-03T15:00"), LocalDate(2026, 12, 3))),
            history
                .timeline("2026-12-01", "2026-12-10")
                .cycles
                .single()
                .failedTries,
        )
    }

    @Test
    fun aBedikahNotCleanAfterTheHefsekTheSameDayCancelsIt() {
        val whole = sampleSeparation().timeline("2026-11-29", "2027-02-28")
        assertEquals(
            LocalDate(2026, 12, 4),
            whole.dayOne(),
        )
        // Also one of the very minute of the hefsek.
        for (failed in listOf("2026-12-03T15:00", "2026-12-03T16:00", "2026-12-03T21:00", "2026-12-04T01:00")) {
            val history = sampleSeparation().apply { bloodOnBedikah(failed) }
            val status = history.status("2026-12-04T09:00")
            assertEquals(PeriodKind.NIDDAH, status.kind, failed)
            assertEquals(LocalDate(2026, 12, 4), history.nextHefsek("2026-12-04T09:00").first, failed)
            val t = history.timeline("2026-11-29", "2027-02-28")
            assertNull(t.cycles.single().hefsekId, failed)
            assertNull(t.entryDays.getValue("hefsek-2"), failed)
            assertEquals(listOf(FlagKind.HEFSEK_NOT_CLEAN), t.flagKinds(), failed)
            assertEquals(whole.vestStarts, t.vestStarts, failed)
            assertEquals(whole.onahs, t.onahs, failed)
        }
    }

    @Test
    fun aHefsekBeforeTheEarliestDayIsOnlyTooEarly() {
        val history = sampleSeparation("2026-12-02T15:00").apply { bloodOnBedikah("2026-12-02T21:00") }
        assertEquals(listOf(FlagKind.HEFSEK_TOO_EARLY), history.timeline("2026-11-29", "2026-12-20").flagKinds())
    }

    @Test
    fun aHefsekAfterSunsetIsOfTheSameDayAsABedikahOfThatMinute() {
        val late = "2026-12-03T17:00"
        val orders =
            listOf<History.() -> Unit>(
                { hefsek(late).also { bloodOnBedikah(late) } },
                // By the ids the bedikah is first.
                { hefsek(late).also { entries += bloodOnBedikah(late).also(entries::remove).copy(id = "a") } },
            )
        for (enter in orders) {
            val t =
                sampleSighting().apply(enter).timeline("2026-11-29", "2026-12-20", Presets.of(PresetId.CHABAD))
            assertNull(t.cycles.single().hefsekId)
            assertEquals(listOf(FlagKind.HEFSEK_NOT_CLEAN), t.flagKinds())
            // The bleeding had stopped, so the bedikah sets a vest of its own.
            assertEquals(2, t.vestStarts.size)
        }
    }

    @Test
    fun aSightingBetweenAHefsekAndTheBedikahThatCancelsItIsOfTheSameWait() {
        // Weeks into the wait, as after a birth: no entry is missing, and the next hefsek is the next day.
        val history =
            History().apply {
                add(EntryType.BIRTH, "2027-01-03T10:00")
                hefsek("2027-01-19T15:00")
                sighting("2027-01-19T20:00")
                bloodOnBedikah("2027-01-19T21:00")
            }
        val t = history.timeline("2027-01-01", "2027-02-20")
        assertEquals(
            LocalDate(2027, 1, 19),
            t.cycles
                .single()
                .failedTries
                .single()
                .day,
        )
        assertFalse(FlagKind.MISSING_ENTRIES in t.flagKinds())
        history.hefsek("2027-01-20T15:00")
        val next = history.timeline("2027-01-01", "2027-02-20").cycles.single()
        assertEquals(LocalDate(2027, 1, 20), next.hefsekDate)
    }

    @Test
    fun aBedikahNotCleanTheNextMorningBeginsAgain() {
        // In the clean days it begins the count again, and a hefsek that same afternoon counts.
        val history =
            sampleSeparation().apply {
                bloodOnBedikah("2026-12-04T10:00")
                hefsek("2026-12-04T15:00")
            }
        val cycles = history.timeline("2026-11-29", "2026-12-20").cycles
        assertEquals(listOf(false, true), cycles.map { it.isRestart })
        assertEquals(listOf("hefsek-2", "hefsek-4"), cycles.map { it.hefsekId })
        assertEquals(LocalDate(2026, 12, 5), cycles.last().sevenDays.first())
        assertTrue(cycles.all { it.failedTries.isEmpty() })
    }

    @Test
    fun aSecondHefsekCancelledInTheCleanDaysMayBeMadeAgainThatDay() {
        val history =
            sampleSeparation().apply {
                hefsek("2026-12-06T14:00")
                bloodOnBedikah("2026-12-06T15:00")
            }
        val begunAgain = history.timeline("2026-11-29", "2026-12-20")
        assertTrue(FlagKind.HEFSEK_NOT_CLEAN in begunAgain.flagKinds())
        assertEquals(LocalDate(2026, 12, 6), begunAgain.cycles.last().earliestHefsekDate)
        history.hefsek("2026-12-06T16:00")
        val last = history.timeline("2026-11-29", "2026-12-20").cycles.last()
        assertEquals(LocalDate(2026, 12, 7), last.sevenDays.first())
    }

    @Test
    fun aHefsekAfterABedikahNotCleanThatDayCounts() {
        val history =
            sampleSighting().apply {
                bloodOnBedikah("2026-12-03T14:00")
                hefsek("2026-12-03T15:00")
            }
        val cycle = history.timeline("2026-11-29", "2026-12-20").cycles.single()
        assertEquals(LocalDate(2026, 12, 4), cycle.sevenDays.first())
        assertEquals(PeriodKind.SEVEN_DAYS, history.status("2026-12-03T15:30").kind)
    }

    @Test
    fun aBedikahNotCleanMovesOrCancelsTheHefsekInEveryPreset() {
        for (id in PresetId.bases) {
            val rules = Presets.of(id)
            val first =
                sampleSighting()
                    .timeline("2026-11-29", "2026-12-01", rules)
                    .cycles
                    .single()
                    .earliestHefsekDate
            val next = first.plusDays(1)
            val tried = sampleSighting().apply { bloodOnBedikah("${first}T15:00") }
            assertEquals(next to null, tried.nextHefsek("${first}T15:30", rules), "$id")
            val cancelled = sampleSeparation("${first}T14:00").apply { bloodOnBedikah("${first}T15:00") }
            assertEquals(next to null, cancelled.nextHefsek("${first}T15:30", rules), "$id")
        }
    }
}
