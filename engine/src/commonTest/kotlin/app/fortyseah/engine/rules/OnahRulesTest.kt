package app.fortyseah.engine.rules

import app.fortyseah.engine.time.DayOnahEnd
import app.fortyseah.engine.time.DayOnahStart
import app.fortyseah.engine.time.HalachicClock
import app.fortyseah.engine.time.NightOnahEnd
import app.fortyseah.engine.time.Onah
import app.fortyseah.engine.time.plusDays
import app.fortyseah.testing.TestPlaces
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

/** The onah settings from the rabbinic review research: each changes one thing, and only when set. */
class OnahRulesTest {
    private val brooklyn = TestPlaces.brooklyn

    /** One sighting by day on 3 January 2027 (24 Teves); 24 Shevat is 1 February, day 30. */
    private fun one() = History().apply { sighting("2027-01-03T10:00") }

    private fun Timeline.kinds(slot: String) = onah(slot)?.kinds().orEmpty()

    @Test
    fun onahBeinonisDaysAreEachASetting() {
        val no30 = one().timeline("2027-01-04", "2027-02-28", customVestos { it.copy(onahBeinonisDay30 = false) })
        assertEquals(listOf("hachodesh"), no30.kinds("day of 2027-02-01"))
        assertEquals(listOf("beinonis31"), no30.kinds("day of 2027-02-02"))
        // The Shach: the same date next month, here the 1st of February (day 30).
        val onDate = one().timeline("2027-01-04", "2027-02-28", customVestos { it.copy(onahBeinonisOnDate = true) })
        assertEquals(listOf("beinonis30", "beinonis-date", "hachodesh"), onDate.kinds("day of 2027-02-01"))
    }

    @Test
    fun day31AndYomHachodeshCanBeKeptForTheFullDay() {
        val full31 =
            one().timeline(
                "2027-01-04",
                "2027-02-28",
                customVestos { it.copy(onahBeinonisDay31Span = OnahBeinonisSpan.FULL_DAY) },
            )
        assertEquals(listOf("beinonis31"), full31.kinds("night of 2027-02-01"))
        assertEquals(listOf("beinonis31"), full31.kinds("day of 2027-02-02"))
        val fullHachodesh =
            one().timeline(
                "2027-01-04",
                "2027-02-28",
                customVestos { it.copy(yomHachodeshSpan = OnahBeinonisSpan.FULL_DAY, onahBeinonis = false) },
            )
        assertEquals(listOf("hachodesh"), fullHachodesh.kinds("night of 2027-01-31"))
        assertEquals(listOf("or-zarua"), fullHachodesh.kinds("day of 2027-01-31"))
    }

    @Test
    fun orZaruaCanBeLimitedToKavuaOrLeaveOutOnahBeinonis() {
        val noBeinonis =
            one().timeline("2027-01-04", "2027-02-28", customVestos { it.copy(orZaruaBeforeBeinonis = false) })
        assertEquals(listOf("or-zarua"), noBeinonis.kinds("night of 2027-01-31"), "only yom hachodesh's")
        val kavuaOnly =
            one().timeline("2027-01-04", "2027-02-28", customVestos { it.copy(orZaruaFor = OrZaruaFor.KAVUA_ONLY) })
        assertNull(kavuaOnly.onah("night of 2027-01-31"))
    }

    @Test
    fun aMissingThirtiethCanMoveToThe29thOrBoth() {
        val d = thirtiethBeforeAShortMonth(LocalDate(2027, 1, 1))
        val h = History().apply { sighting("${d}T10:00") }

        fun hachodesh(rule: MissingMonthDay) =
            h
                .timeline(
                    "$d",
                    "${d.plusDays(40)}",
                    customVestos { it.copy(yomHachodeshMissingDay = rule, onahBeinonis = false) },
                ).onahs
                .filter { "hachodesh-moved" in it.kinds() }
                .map { it.slot.dayDate }
        assertEquals(listOf(d.plusDays(30)), hachodesh(MissingMonthDay.FIRST_OF_FOLLOWING_MONTH))
        assertEquals(listOf(d.plusDays(29)), hachodesh(MissingMonthDay.LAST_OF_MONTH))
        assertEquals(listOf(d.plusDays(29), d.plusDays(30)), hachodesh(MissingMonthDay.BOTH))
        assertEquals(emptyList(), hachodesh(MissingMonthDay.SKIP))
    }

    @Test
    fun aYomHachodeshDuringALaterFlowCanBeCarriedAMonth() {
        // 3 January (24 Teves), then a period on 28 January lasting past 1 February (24 Shevat).
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.sighting("2027-01-28T10:00")
        h.hefsek("2027-02-02T15:00")
        val carried =
            h.timeline(
                "2027-02-01",
                "2027-03-31",
                customVestos { it.copy(yomHachodeshDuringFlow = HachodeshDuringFlow.CARRIED) },
            )
        val again = monthsLater(LocalDate(2027, 2, 1), 1)
        assertTrue("hachodesh-carried" in carried.kinds("day of $again"))
        assertTrue("hachodesh-carried" !in h.timeline("2027-02-01", "2027-03-31").kinds("day of $again"))
    }

    @Test
    fun haflagahCanBeCountedInOnahsFromTheHefsek() {
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.hefsek("2027-01-07T15:00") // the count starts with the night of 8 January (night of 7th)
        h.mikvah("2027-01-14T21:00")
        h.sighting("2027-01-30T10:00") // day of 30 January
        h.hefsek("2027-02-03T15:00")
        val t =
            h.timeline(
                "2027-02-04",
                "2027-03-31",
                customVestos {
                    it.copy(haflagahCount = HaflagahCount.ONAHS_HEFSEK_TO_ONSET)
                },
            )
        // From night of 8 Jan to day of 30 Jan: 23 nights and 23 days, 46 onahs; again from the night of 4 Feb.
        val start = OnahSlot(LocalDate(2027, 1, 8), Onah.NIGHT)
        val n = (OnahSlot(LocalDate(2027, 1, 30), Onah.DAY).index - start.index + 1).toInt()
        assertEquals(46, n)
        val expected = OnahSlot(LocalDate(2027, 2, 4), Onah.NIGHT).plusOnahs(n - 1)
        assertEquals(listOf("haflagah46-onahs"), t.onah(expected.toString())!!.kinds())
    }

    @Test
    fun longCyclesCanBeExemptFromOnahBeinonis() {
        val h = History().apply { sightings("10:00", "2027-01-03", "2027-02-07", "2027-03-15", "2027-04-18") }
        val rule = customVestos { it.copy(onahBeinonisLongCycles = LongCycles.AFTER_THREE_LONG) }
        val beinonis = { s: HalachicSettings ->
            h.timeline("2027-05-01", "2027-05-31", s).onahs.filter { o -> o.kinds().any { it.startsWith("beinonis") } }
        }
        assertTrue(beinonis(Presets.standardAshkenazi).isNotEmpty())
        assertTrue(beinonis(rule).isEmpty(), "intervals of 36, 37 and 35 days")
        assertTrue(beinonis(customVestos { it.copy(onahBeinonisLongCycles = LongCycles.TWO_DAYS_AWAY) }).isEmpty())
    }

    @Test
    fun onahsCanBeSkippedInTheDaysAfterAPeriodBegan() {
        // Yom hachodesh of 3 January falls on 1 February, three days after a period on 29 January.
        val h = History().apply { sightings("10:00", "2027-01-03", "2027-01-29") }
        assertTrue("hachodesh" in h.timeline("2027-02-01", "2027-02-01").kinds("day of 2027-02-01"))
        val skipped = h.timeline("2027-02-01", "2027-02-01", customVestos { it.copy(skipDaysAfterSighting = 7) })
        assertNull(skipped.onah("day of 2027-02-01"))
    }

    @Test
    fun aBedikahIsNeededAfterTheOnahUntilRecorded() {
        val reminder = customVestos { it.copy(bedikahOnOnah = BedikahOnOnah.REMINDER_ONLY) }
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.hefsek("2027-01-07T15:00")
        h.mikvah("2027-01-14T21:00")
        val missing = h.status("2027-02-01T20:00").bedikahNeeded
        assertEquals("day of 2027-02-01", missing?.slot.toString())
        assertEquals(BedikahOnOnah.REQUIRED, missing?.bedikah, "needed by default")
        assertEquals(BedikahOnOnah.REMINDER_ONLY, h.status("2027-02-01T20:00", reminder).bedikahNeeded?.bedikah)
        h.add(EntryType.BEDIKAH, "2027-02-01T21:30")
        assertNull(h.status("2027-02-02T08:00").bedikahNeeded)
    }

    @Test
    fun day31AsksForNoBedikahUnlessSet() {
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.hefsek("2027-01-07T15:00")
        h.mikvah("2027-01-14T21:00")
        // Day 31 is 2 February: after day 30 alone (Code of Jewish Family Purity, pp. 68 to 69).
        val day31 = h.timeline("2027-01-30", "2027-02-04").onah("day of 2027-02-02")
        assertNull(day31?.bedikah)
        val set = customVestos { it.copy(bedikahOnDay31 = true) }
        val asked = h.timeline("2027-01-30", "2027-02-04", set).onah("day of 2027-02-02")
        assertEquals(BedikahOnOnah.REQUIRED, asked?.bedikah)
    }

    @Test
    fun anIrregularVestAsksForABedikahReminderForADay() {
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.hefsek("2027-01-07T15:00")
        h.mikvah("2027-01-14T21:00")
        // Yom hachodesh, the same Hebrew date a month later, alone: onah beinonis is off.
        val alone = customVestos { it.copy(onahBeinonis = false) }
        val onah = h.timeline("2027-01-25", "2027-02-10", alone).onahs.single { "hachodesh" in it.kinds() }
        assertEquals(BedikahOnOnah.REMINDER_ONLY, onah.bedikah)
        assertTrue(onah.awaitsBedikah(onah.end))
        // With nothing felt the vest lapses: the reminder is gone a day later.
        assertFalse(onah.awaitsBedikah(onah.end + 1.days))
        val none = customVestos { it.copy(onahBeinonis = false, bedikahOnIrregular = BedikahOnOnah.NONE) }
        val off = h.timeline("2027-01-25", "2027-02-10", none).onahs
        assertNull(off.single { "hachodesh" in it.kinds() }.bedikah)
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
        h.add(EntryType.BEDIKAH, "2027-02-01T21:30")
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
    fun mikvahNightOnYomKippurCanMoveToTheNextNight() {
        // Yom Kippur 5788 is 11 October 2027; day 7 is 10 October.
        val h = History()
        h.sighting("2027-09-28T10:00")
        h.hefsek("2027-10-03T15:00")
        val flag = customSeparation { it.copy(mikvahNightOnFast = MikvahNightOnFast.FLAG) }
        val flagged = h.timeline("2027-10-01", "2027-10-15", flag)
        assertTrue(FlagKind.MIKVAH_NIGHT_YOM_KIPPUR in flagged.flags.map { it.kind })
        val moved = h.timeline("2027-10-01", "2027-10-15")
        assertTrue(FlagKind.MIKVAH_NIGHT_MOVED in moved.flags.map { it.kind })
        val night = moved.cycles.last().mikvahNight!!
        val expected = HalachicClock().boundaries(LocalDate(2027, 10, 11), brooklyn).nightfall
        assertEquals(expected, night)
    }

    @Test
    fun anOrZaruaOnMikvahNightCanGiveWay() {
        // Mikvah night on the night before yom hachodesh's day onah.
        val h = History()
        h.sighting("2027-01-03T10:00")
        val waive = customVestos { it.copy(orZaruaWaivedOnMikvahNight = true, onahBeinonis = false) }
        // Hefsek so that mikvah night is the night of 1 February (begins 31 January).
        h.sighting("2027-01-20T10:00")
        h.hefsek("2027-01-24T15:00")
        val plain = h.timeline("2027-01-30", "2027-02-02", customVestos { it.copy(onahBeinonis = false) })
        assertTrue(FlagKind.ONAH_ON_MIKVAH_NIGHT in plain.flags.map { it.kind })
        val waived = h.timeline("2027-01-30", "2027-02-02", waive)
        assertTrue(FlagKind.ONAH_ON_MIKVAH_NIGHT !in waived.flags.map { it.kind })
        assertNull(waived.onah("night of 2027-01-31"))
    }

    @Test
    fun pregnancyCanStopVestosOnlyFromThreeMonths() {
        val h = History()
        h.cycle("2027-01-03T10:00")
        h.add(EntryType.PREGNANCY, "2027-02-10T12:00")
        val now = h.timeline("2027-02-01", "2027-02-28")
        assertTrue(now.onahs.none { it.slot.dayDate > LocalDate(2027, 2, 10) })
        val later =
            h.timeline(
                "2027-02-01",
                "2027-02-28",
                customVestos {
                    it.copy(pregnancyStops = PregnancyStops.AT_THREE_MONTHS)
                },
            )
        assertTrue(later.onahs.isNotEmpty(), "within three months of the mikvah, vestos are still kept")
    }

    @Test
    fun nursingCanKeepVestosPausedFor24Months() {
        val h = History()
        h.add(EntryType.BIRTH, "2027-01-03T10:00")
        h.sighting("2027-06-01T10:00")
        assertTrue(h.timeline("2027-06-02", "2027-07-31").onahs.isNotEmpty())
        val nursing =
            h.timeline(
                "2027-06-02",
                "2027-07-31",
                customVestos { it.copy(afterBirth = AfterBirth.EXEMPT_24_MONTHS) },
            )
        assertTrue(nursing.onahs.isEmpty())
    }

    @Test
    fun theOnahsEdgesCanBeWidened() {
        val t = one().timeline("2027-02-01", "2027-02-01")
        val plain = t.onah("day of 2027-02-01")!!
        val clock = HalachicClock()
        val day = clock.boundaries(LocalDate(2027, 2, 1), brooklyn)
        val wide =
            one()
                .timeline(
                    "2027-02-01",
                    "2027-02-01",
                    customTime { it.copy(dayOnahStarts = DayOnahStart.DAWN, dayOnahEnds = DayOnahEnd.NIGHTFALL) },
                ).onah("day of 2027-02-01")!!
        assertEquals(day.dawn, wide.start)
        assertEquals(day.nightfall, wide.end)
        assertTrue(wide.start < plain.start && wide.end > plain.end)
        val night =
            one()
                .timeline("2027-01-31", "2027-02-01", customTime { it.copy(nightOnahEnds = NightOnahEnd.DAWN) })
                .onah("night of 2027-01-31")!!
        assertEquals(day.dawn, night.end)
        val twelve = one().timeline("2027-02-01", "2027-02-01", customTime { it.copy(twelveHourOnah = true) })
        val o = assertNotNull(twelve.onah("day of 2027-02-01"))
        assertEquals(12.hours, o.end - o.start, "a winter day onah widened to twelve hours")
    }
}
