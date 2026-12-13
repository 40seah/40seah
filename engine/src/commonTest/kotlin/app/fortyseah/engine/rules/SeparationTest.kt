package app.fortyseah.engine.rules

import app.fortyseah.engine.time.HalachicClock
import app.fortyseah.testing.TestPlaces
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Niddah days, hefsek, the seven days and the mikvah. Sunday 3 January 2027 starts most histories. */
class SeparationTest {
    private val clock = HalachicClock()
    private val brooklyn = TestPlaces.brooklyn

    private fun Timeline.kinds() = periods.map { it.kind }

    private fun Timeline.flagKinds() = flags.map { it.kind }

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
        assertEquals(clock.boundaries(LocalDate(2027, 1, 14), brooklyn).nightfall, c.mikvahNight)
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
        assertEquals(clock.boundaries(LocalDate(2027, 1, 8), brooklyn).candleLighting, c.earliestHefsekDeadline)
    }

    @Test
    fun aHefsekBetweenCandleLightingAndSunsetIsFlaggedButCounts() {
        val h = History()
        h.sighting("2027-01-04T10:00")
        val b = clock.boundaries(LocalDate(2027, 1, 8), brooklyn)
        val between = b.candleLighting + (b.sunset - b.candleLighting) / 2
        h.entries += Entry("h", EntryType.HEFSEK, between, brooklyn)
        val t = h.timeline("2027-01-01", "2027-01-20")
        assertEquals(listOf(FlagKind.HEFSEK_AFTER_CANDLE_LIGHTING), t.flagKinds())
        assertEquals(
            LocalDate(2027, 1, 9),
            t.cycles
                .single()
                .sevenDays
                .first(),
        )
    }

    @Test
    fun aHefsekAfterSunsetCountsForTheNextDay() {
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.hefsek("2027-01-07T19:00")
        val t = h.timeline("2027-01-01", "2027-01-20")
        assertEquals(listOf(FlagKind.HEFSEK_AFTER_DEADLINE), t.flagKinds())
        assertEquals(
            LocalDate(2027, 1, 9),
            t.cycles
                .single()
                .sevenDays
                .first(),
        )
    }

    @Test
    fun aHefsekBeforeTheMinimumDaysIsFlaggedAndDoesNotStartTheCount() {
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.hefsek("2027-01-06T15:00")
        val t = h.timeline("2027-01-01", "2027-01-20")
        assertEquals(listOf(FlagKind.HEFSEK_TOO_EARLY), t.flagKinds())
        assertEquals(listOf(PeriodKind.PERMITTED, PeriodKind.NIDDAH), t.kinds())
    }

    @Test
    fun theMinimumDaysAreASetting() {
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.hefsek("2027-01-06T15:00")
        val four = customSeparation { it.copy(minimumDaysBeforeHefsek = 4) }
        val t = h.timeline("2027-01-01", "2027-01-20", four)
        assertTrue(t.flags.isEmpty())
        assertEquals(
            LocalDate(2027, 1, 7),
            t.cycles
                .single()
                .sevenDays
                .first(),
        )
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
    fun anEarlyMikvahIsTakenAsEnteredAndFlagged() {
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.hefsek("2027-01-07T15:00")
        h.mikvah("2027-01-13T20:00")
        val t = h.timeline("2027-01-01", "2027-01-20")
        assertEquals(listOf(FlagKind.MIKVAH_EARLY), t.flagKinds())
        assertEquals(PeriodKind.PERMITTED, t.periods.last().kind)
    }

    @Test
    fun bedikahEntriesChangeNothing() {
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.hefsek("2027-01-07T15:00")
        val before = h.timeline("2027-01-01", "2027-03-01")
        h.add(EntryType.BEDIKAH, "2027-01-08T08:00")
        h.add(EntryType.BEDIKAH, "2027-01-08T17:00")
        assertEquals(before, h.timeline("2027-01-01", "2027-03-01"))
    }

    @Test
    fun deletedEntriesAreSkipped() {
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.entries += Entry("gone", EntryType.SIGHTING, h.at("2027-01-20T10:00"), brooklyn, deleted = true)
        assertEquals(1, h.timeline("2027-01-01", "2027-02-01").cycles.size)
    }

    @Test
    fun mikvahNightOnYomKippurCanBeFlaggedInstead() {
        // Yom Kippur 5788 begins the evening of Sunday 10 October 2027. Day 7 must be that Sunday: hefsek on 3 Oct.
        val h = History()
        h.sighting("2027-09-29T10:00")
        h.hefsek("2027-10-03T15:00")
        val flag = customSeparation { it.copy(mikvahNightOnFast = MikvahNightOnFast.FLAG) }
        val t = h.timeline("2027-09-25", "2027-10-15", flag)
        assertEquals(
            LocalDate(2027, 10, 10),
            t.cycles
                .single()
                .sevenDays
                .last(),
        )
        assertTrue(FlagKind.MIKVAH_NIGHT_YOM_KIPPUR in t.flagKinds())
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
            t.cycles
                .single()
                .sevenDays
                .last(),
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
        assertEquals(clock.boundaries(LocalDate(2027, 1, 17), brooklyn).nightfall, cycle.mikvahNight)
        assertTrue(FlagKind.MIKVAH_NIGHT_MOVED in t.flagKinds())
        assertNull(cycle.preparation)
    }

    @Test
    fun aMissingBedikahOnDayOneOrSevenIsWarnedOf() {
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.hefsek("2027-01-07T15:00")
        // Day 1 is Friday 8 January: nothing to say on the day, then, the day after, a question for a rav.
        assertNull(h.status("2027-01-08T12:00").missingBedikahDay)
        assertEquals(1, h.status("2027-01-09T12:00").missingBedikahDay)
        assertNull(h.status("2027-01-10T12:00").missingBedikahDay, "only the day after")
        val quiet = customSeparation { it.copy(warnMissingBedikah = false) }
        assertNull(h.status("2027-01-09T12:00", quiet).missingBedikahDay)
        assertNull(h.status("2027-01-09T12:00", customSeparation { it.copy(bedikosPerDay = 0) }).missingBedikahDay)
        // A shailah about the day's bedikah is already a question for a rav.
        h.add(EntryType.SHAILAH, "2027-01-08T09:00", aboutBedikah = true)
        assertNull(h.status("2027-01-09T12:00").missingBedikahDay)
        // Day 7 is Thursday 14 January. A bedikah after sunset counts for the next day.
        h.add(EntryType.BEDIKAH, "2027-01-14T20:00")
        assertEquals(7, h.status("2027-01-15T12:00").missingBedikahDay)
        h.add(EntryType.BEDIKAH, "2027-01-14T15:00")
        assertNull(h.status("2027-01-15T12:00").missingBedikahDay)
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
        assertEquals(clock.boundaries(LocalDate(2027, 10, 9), brooklyn).nightfall, cycle.mikvahNight)
        assertEquals(MikvahPreparation(LocalDate(2027, 10, 8), yomTov = false, after = true), cycle.preparation)
    }

    @Test
    fun aShailahWhilePermittedKeepsHerSeparatedUntilAnswered() {
        val h = History()
        h.cycle("2027-01-03T10:00")
        h.shailah("2027-01-20T12:00")
        val shailah = assertIs<NextEntry.Shailah>(h.status("2027-01-20T13:00").next)
        assertTrue(shailah.separates, "separated by default (Code of Jewish Family Purity, p. 24)")
        val neutral = customSeparation { it.copy(separatedWhileShailahPending = false) }
        assertFalse(assertIs<NextEntry.Shailah>(h.status("2027-01-20T13:00", neutral).next).separates)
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

    @Test
    fun aBeinHashmashosSightingIsFlagged() {
        val h = History()
        val sunset = clock.boundaries(LocalDate(2027, 1, 3), brooklyn).sunset
        h.entries += Entry("s", EntryType.SIGHTING, sunset + kotlin.time.Duration.parse("10m"), brooklyn)
        val t = h.timeline("2027-01-01", "2027-03-01")
        assertEquals(FlagKind.BEIN_HASHMASHOS_SIGHTING, t.flags.first().kind)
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

        h.hefsek("2027-01-07T15:00")
        val seven = h.status("2027-01-10T12:00")
        assertEquals(3, seven.sevenDaysDay)
        assertIs<NextEntry.Mikvah>(seven.next)
        assertEquals(PeriodKind.BEFORE_MIKVAH, h.status("2027-01-14T23:30").kind)

        h.mikvah("2027-01-14T20:00")
        val permitted = h.status("2027-01-20T12:00")
        assertIs<NextEntry.Sighting>(permitted.next)
        assertEquals("night of 2027-01-31", permitted.nextOnah?.slot.toString())
    }
}
