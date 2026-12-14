package app.fortyseah.engine.rules

import app.fortyseah.engine.time.HalachicClock
import app.fortyseah.engine.time.Onah
import app.fortyseah.engine.time.plusDays
import app.fortyseah.engine.time.plusHebrewMonths
import app.fortyseah.testing.History
import app.fortyseah.testing.TestPlaces
import app.fortyseah.testing.customVestos
import app.fortyseah.testing.hebrewDay
import app.fortyseah.testing.kinds
import app.fortyseah.testing.onah
import app.fortyseah.testing.thirtiethBeforeAShortMonth
import app.fortyseah.testing.vestSlots
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days

/** The onah rules of the Code of Jewish Family Purity, each fixed with its page. */
class OnahRulesTest {
    private val brooklyn = TestPlaces.brooklyn

    /** One sighting by day on 3 January 2027 (24 Teves); 24 Shevat is 1 February, day 30. */
    private fun one() = History().apply { sighting("2027-01-03T10:00") }

    @Test
    fun onahBeinonisIsDays30And31InTheOnahOfTheSighting() {
        // Pp. 65 to 66 and 79: day 30 (here also yom hachodesh) and day 31, each in the day onah alone.
        val t = one().timeline("2027-01-04", "2027-02-28")
        assertEquals(listOf("beinonis30", "hachodesh"), t.kinds("day of 2027-02-01"))
        assertEquals(listOf("beinonis31"), t.kinds("day of 2027-02-02"))
        assertTrue("beinonis31" !in t.kinds("night of 2027-02-02"))
    }

    @Test
    fun theOnahBeforeEveryVestIsKeptToo() {
        // P. 63: from the beginning of the night before an onah expected by day; p. 68: regular or irregular alike.
        val t = one().timeline("2027-01-04", "2027-02-28")
        assertEquals(setOf("or-zarua"), t.kinds("night of 2027-01-31").toSet())
        assertEquals(setOf("or-zarua"), t.kinds("night of 2027-02-01").toSet(), "day 31's too")
    }

    @Test
    fun aThirtiethBeforeA29DayMonthKeepsThe29thThe1stAndTheNext30th() {
        // Bnei Beisecha, p. 91: seen on 30 Nissan with a 29-day Iyar, she keeps 29 Iyar, 1 Sivan and 30 Sivan, even
        // after another period in the middle of Iyar. The other readings are settings.
        val d = thirtiethBeforeAShortMonth(LocalDate(2027, 1, 1))
        val h = History().apply { sightings("10:00", "$d", "${d.plusDays(15)}") }
        val next30th = hebrewDay(30, d.plusDays(31))

        fun kept(rule: MissingMonthDay) =
            h
                .timeline("$d", "$next30th", customVestos { it.copy(yomHachodeshMissingDay = rule) })
                .onahs
                .filter { o -> o.reasons.any { it is Reason.YomHachodesh && it.sightingId == "sighting-1" } }
                .map { it.slot.dayDate }
        assertEquals(listOf(d.plusDays(29), d.plusDays(30), next30th), kept(MissingMonthDay.BOTH_AND_NEXT_30TH))
        assertEquals(listOf(d.plusDays(29), d.plusDays(30)), kept(MissingMonthDay.BOTH))
        assertEquals(listOf(d.plusDays(30)), kept(MissingMonthDay.FIRST_OF_FOLLOWING_MONTH))
        assertEquals(listOf(d.plusDays(29)), kept(MissingMonthDay.LAST_OF_MONTH))
        assertEquals(emptyList(), kept(MissingMonthDay.SKIP))
        val t = h.timeline("$d", "$next30th")
        assertTrue("hachodesh-moved" in t.kinds("day of ${d.plusDays(29)}"))
        assertTrue("hachodesh-moved" in t.kinds("day of ${d.plusDays(30)}"))
        assertTrue("hachodesh" in t.kinds("day of $next30th"))
    }

    @Test
    fun aYomHachodeshDuringALaterFlowIsCarriedAMonth() {
        // 3 January (24 Teves), then a period on 28 January lasting past 1 February (24 Shevat): pp. 85 and 91.
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.sighting("2027-01-28T10:00")
        h.hefsek("2027-02-02T15:00")
        val again = LocalDate(2027, 2, 1).plusHebrewMonths(1)
        assertTrue("hachodesh-carried" in h.timeline("2027-02-01", "2027-03-31").kinds("day of $again"))
    }

    @Test
    fun aYomHachodeshAfterTheFlowStoppedIsNotCarried() {
        // The same, with the later period's hefsek on 29 January, before 24 Shevat: p. 85 (the sample chart).
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.sighting("2027-01-25T10:00")
        h.hefsek("2027-01-29T15:00")
        val t = h.timeline("2027-02-01", "2027-03-31")
        assertTrue("hachodesh" in t.kinds("day of 2027-02-01"))
        assertTrue("hachodesh-carried" !in t.kinds("day of ${LocalDate(2027, 2, 1).plusHebrewMonths(1)}"))
    }

    @Test
    fun onahBeinonisIsKeptHoweverLongTheCycles() {
        // Intervals of 36, 37 and 35 days: the Median Rule still applies with no vest kavua (p. 79).
        val h = History().apply { sightings("10:00", "2027-01-03", "2027-02-07", "2027-03-15", "2027-04-18") }
        val onahs = h.timeline("2027-05-01", "2027-05-31").onahs
        assertTrue(onahs.any { o -> o.kinds().any { it.startsWith("beinonis") } })
    }

    @Test
    fun anOnahIsKeptInTheDaysAfterAPeriodBegan() {
        // Yom hachodesh of 3 January falls on 1 February, three days after a period on 29 January. She keeps it even
        // while niddah, to see whether it comes (p. 82).
        val h = History().apply { sightings("10:00", "2027-01-03", "2027-01-29") }
        assertTrue("hachodesh" in h.timeline("2027-02-01", "2027-02-01").kinds("day of 2027-02-01"))
    }

    @Test
    fun aBedikahIsNeededAfterTheOnahUntilRecorded() {
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.hefsek("2027-01-07T15:00")
        h.mikvah("2027-01-14T21:00")
        val missing = h.status("2027-02-01T20:00").bedikahNeeded
        assertEquals("day of 2027-02-01", missing?.slot.toString())
        assertEquals(BedikahOnOnah.REQUIRED, missing?.bedikah)
        h.bedikah("2027-02-01T21:30")
        assertNull(h.status("2027-02-02T08:00").bedikahNeeded)
    }

    @Test
    fun day31AsksForNoBedikah() {
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.hefsek("2027-01-07T15:00")
        h.mikvah("2027-01-14T21:00")
        // Day 31 is 2 February: after day 30 alone (Code of Jewish Family Purity, pp. 68 to 69).
        val day31 = h.timeline("2027-01-30", "2027-02-04").onah("day of 2027-02-02")
        assertNotNull(day31)
        assertNull(day31.bedikah)
    }

    @Test
    fun anIrregularVestAsksForABedikahReminderForADay() {
        // A haflagah of 20 days, from 3 and 22 January, falls on 10 February, apart from any day 30.
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.cycle("2027-01-22T10:00")
        val onah = h.timeline("2027-02-05", "2027-02-15").onahs.single { "haflagah20" in it.kinds() }
        assertEquals(BedikahOnOnah.REMINDER_ONLY, onah.bedikah)
        assertTrue(onah.awaitsBedikah(onah.end))
        // With nothing felt the vest lapses: the reminder is gone a day later (p. 69).
        assertFalse(onah.awaitsBedikah(onah.end + 1.days))
    }

    @Test
    fun aShailahAboutTheBedikahAnsweredOkIsTheBedikah() {
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.hefsek("2027-01-07T15:00")
        h.mikvah("2027-01-14T21:00")
        h.add(EntryType.SHAILAH, "2027-02-01T21:30", ShailahOutcome.CONTINUE, aboutBedikah = true)
        assertNull(h.status("2027-02-02T08:00").bedikahNeeded)
    }

    @Test
    fun anOnahAwaitingItsBedikahReachesIntoALaterRange() {
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.hefsek("2027-01-07T15:00")
        h.mikvah("2027-01-14T21:00")
        // A range that starts after the onah of 1 February still has it, since she is separated until the bedikah.
        val held = h.timeline("2027-02-10", "2027-02-20").onahs.first()
        assertEquals("day of 2027-02-01", held.slot.toString())
        assertNull(held.heldUntil)
        h.bedikah("2027-02-01T21:30")
        assertTrue(h.timeline("2027-02-10", "2027-02-20").onahs.none { it.slot.toString() == "day of 2027-02-01" })
        val done = h.timeline("2027-01-30", "2027-02-02").onahs.single { it.slot.toString() == "day of 2027-02-01" }
        assertTrue(done.heldUntil!! > done.end, "held until the bedikah, after the onah ends")
    }

    @Test
    fun anOnahWhileSeparatedNeedsNoBedikahAfterIt() {
        // Onah beinonis on 1 February falls in the seven days of a later period.
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.hefsek("2027-01-07T15:00")
        h.mikvah("2027-01-14T21:00")
        h.sighting("2027-01-27T10:00")
        h.hefsek("2027-01-31T15:00")
        val onah = h.timeline("2027-01-30", "2027-02-03").onahs.first { it.slot.toString() == "day of 2027-02-01" }
        assertNull(onah.bedikah)
    }

    @Test
    fun mikvahNightOnYomKippurMovesToTheNextNight() {
        // Yom Kippur 5788 is 11 October 2027; day 7 is 10 October (p. 49).
        val h = History()
        h.sighting("2027-09-28T10:00")
        h.hefsek("2027-10-03T15:00")
        val moved = h.timeline("2027-10-01", "2027-10-15")
        assertTrue(FlagKind.MIKVAH_NIGHT_MOVED in moved.flags.map { it.kind })
        val night = moved.cycles.last().mikvahNight!!
        val expected = HalachicClock().boundaries(LocalDate(2027, 10, 11), brooklyn).nightfall
        assertEquals(expected, night)
        // Day 7 lasts until its nightfall; then the seven days are over, waiting for the moved night.
        assertEquals(7, h.status("2027-10-10T18:00").sevenDaysDay)
        val waiting = h.status("2027-10-11T12:00")
        assertEquals(PeriodKind.SEVEN_DAYS, waiting.kind)
        assertNull(waiting.sevenDaysDay)
    }

    @Test
    fun anOnahOnMikvahNightIsFlagged() {
        // Hefsek so that mikvah night is the night before yom hachodesh's day onah: its or zarua falls on it.
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.sighting("2027-01-20T10:00")
        h.hefsek("2027-01-24T15:00")
        val t = h.timeline("2027-01-30", "2027-02-02")
        assertTrue(FlagKind.ONAH_ON_MIKVAH_NIGHT in t.flags.map { it.kind })
        assertNotNull(t.onah("night of 2027-01-31"))
    }

    @Test
    fun pregnancyStopsVestosOnlyFromThreeMonths() {
        val h = History()
        h.cycle("2027-01-03T10:00")
        h.add(EntryType.PREGNANCY, "2027-02-10T12:00")
        val later = h.timeline("2027-02-01", "2027-02-28")
        assertTrue(later.onahs.isNotEmpty(), "within three months of the mikvah, vestos are still kept (p. 75)")
        // They stop from the night three Hebrew months after the mikvah.
        val mikvahDay =
            h
                .timeline("2027-01-01", "2027-01-31")
                .cycles
                .single()
                .sevenDays
                .last()
                .plusDays(1)
        val paused = HalachicClock(Presets.chassidish.time).classify(later.vestosPausedFrom!!, h.place)
        assertEquals(OnahSlot(mikvahDay.plusHebrewMonths(3), Onah.NIGHT), OnahSlot(paused.dayDate, paused.onah))
        assertTrue(h.status("2027-05-01T12:00").vestosPaused)
    }

    @Test
    fun aSightingWhileVestosAreStoppedSetsIrregularVestosOnly() {
        // Code of Jewish Family Purity, p. 75: niddah as usual, and "only an irregular period" for what follows.
        val h = History()
        h.add(EntryType.BIRTH, "2027-01-03T10:00")
        h.sightings("10:00", "2027-06-01", "2027-06-20", "2027-07-09", "2027-07-28") // 20 days apart, nursing
        val t = h.timeline("2027-07-28", "2027-08-31")
        assertEquals(PeriodKind.NIDDAH, t.periods.first().kind)
        assertTrue("haflagah20" in t.kinds("day of 2027-08-16"))
        assertTrue("beinonis30" in t.kinds("day of 2027-08-26"))
        assertTrue(t.kavuahs.isEmpty() && t.kavuaSuggestions.isEmpty(), "never toward a vest kavua")
        assertTrue(t.flags.none { it.kind == FlagKind.KAVUA_MIXED_ONAHS })
        // Today shows them as any vest, not as paused.
        val now = h.status("2027-08-01T12:00")
        assertFalse(now.vestosPaused)
        assertNotNull(now.nextOnah)
    }

    @Test
    fun aKavuaOfADateIsKeptAgainWhenThe24MonthsEnd() {
        // A kavua on the 1st of the month (1 Sivan, 1 Tammuz and 1 Av 5787), then a pregnancy and a birth. With no
        // mikvah entered, vestos stop from the pregnancy entry, so no date passes before it (pp. 75 to 76).
        val h = History()
        h.sightings("10:00", "2027-06-06", "2027-07-06", "2027-08-04")
        h.add(EntryType.PREGNANCY, "2027-08-20T12:00")
        h.add(EntryType.BIRTH, "2028-05-01T10:00")
        // The 24 Hebrew months end on 5 Nissan 5790 (8 April 2030): 1 Nissan is not kept, 1 Iyar is, with no period yet.
        val t = h.timeline("2030-04-01", "2030-05-10")
        assertEquals(listOf("kavua-hachodesh1"), t.kinds("day of 2030-05-04"))
        assertTrue(t.kinds("day of 2030-04-04").isEmpty())
        assertEquals(listOf("day of 2030-05-04"), t.vestSlots())
    }

    @Test
    fun aKavuaOfAnIntervalIsKeptAgainOnceAPeriodComesAfterThe24Months() {
        val h = History()
        h.sightings("10:00", "2027-01-03", "2027-01-22", "2027-02-10", "2027-03-01") // a kavua of 20 days
        h.add(EntryType.PREGNANCY, "2027-03-10T12:00")
        h.add(EntryType.BIRTH, "2027-11-01T10:00")
        assertTrue(h.timeline("2029-10-01", "2029-12-31").onahs.isEmpty(), "nothing until a period comes")
        h.sighting("2029-12-02T10:00")
        val t = h.timeline("2029-12-03", "2030-01-31")
        assertTrue("kavua-haflagah20" in t.kinds("day of 2029-12-21"))
        assertTrue(t.onahs.flatMap { it.reasons }.none { it is Reason.OnahBeinonis }, "the kavua is in effect")
    }

    @Test
    fun theOnahsRunFromSunriseToSunsetAndSunsetToSunrise() {
        // P. 63: "for this purpose, the day is considered from sunrise to sunset".
        val t = one().timeline("2027-01-31", "2027-02-01")
        val clock = HalachicClock()
        val eve = clock.boundaries(LocalDate(2027, 1, 31), brooklyn)
        val day = clock.boundaries(LocalDate(2027, 2, 1), brooklyn)
        val onah = t.onah("day of 2027-02-01")!!
        assertEquals(day.sunrise, onah.start)
        assertEquals(day.sunset, onah.end)
        val night = t.onah("night of 2027-01-31")!!
        assertEquals(eve.sunset, night.start)
        assertEquals(day.sunrise, night.end)
    }
}
