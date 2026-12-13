package app.fortyseah.engine.rules

import app.fortyseah.engine.time.HalachicClock
import app.fortyseah.engine.time.plusDays
import app.fortyseah.testing.TestPlaces
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/** Onah beinonis, haflagah, yom hachodesh, or zarua and simple veses kavua. */
class VestosTest {
    private val clock = HalachicClock()
    private val brooklyn = TestPlaces.brooklyn

    @Test
    fun oneSightingGivesDay30WithOrZaruaDay31AndYomHachodeshMergedIntoOneOnah() {
        val h = History()
        h.sighting("2027-01-03T10:00") // day onah, 24 Teves; 24 Shevat is 1 February
        val t = h.timeline("2027-01-04", "2027-02-28")
        assertEquals(
            listOf("night of 2027-01-31", "day of 2027-02-01", "night of 2027-02-01", "day of 2027-02-02"),
            t.slots(),
        )
        assertEquals(listOf("or-zarua", "or-zarua"), t.onahs[0].kinds())
        assertEquals(listOf("beinonis30", "hachodesh"), t.onahs[1].kinds())
        assertEquals(listOf("or-zarua"), t.onahs[2].kinds())
        assertEquals(listOf("beinonis31"), t.onahs[3].kinds())
        assertEquals(clock.onahWindow(LocalDate(2027, 2, 1), t.onahs[1].slot.onah, brooklyn).start, t.onahs[1].start)
    }

    @Test
    fun eachBeinonisRuleIsASetting() {
        val h = History()
        h.sighting("2027-01-03T10:00")
        val noDay31 = h.timeline("2027-01-04", "2027-02-28", customVestos { it.copy(onahBeinonisDay31 = false) })
        assertNull(noDay31.onah("day of 2027-02-02"))
        val noOrZarua = h.timeline("2027-01-04", "2027-02-28", customVestos { it.copy(orZarua = false) })
        assertNull(noOrZarua.onah("night of 2027-01-31"))
        val noOrZarua31 = h.timeline("2027-01-04", "2027-02-28", customVestos { it.copy(orZaruaOnDay31 = false) })
        assertNull(noOrZarua31.onah("night of 2027-02-01"))
        assertEquals(listOf("or-zarua"), h.timeline("2027-01-04", "2027-02-28").onah("night of 2027-02-01")!!.kinds())
        val fullDay =
            h.timeline(
                "2027-01-04",
                "2027-02-28",
                customVestos { it.copy(onahBeinonisSpan = OnahBeinonisSpan.FULL_DAY) },
            )
        assertEquals(listOf("beinonis30", "or-zarua"), fullDay.onah("night of 2027-01-31")!!.kinds())
        val none =
            h.timeline(
                "2027-01-04",
                "2027-02-28",
                customVestos { it.copy(onahBeinonis = false, yomHachodesh = false) },
            )
        assertTrue(none.onahs.isEmpty())
    }

    @Test
    fun aNightSightingGivesNightOnahs() {
        val h = History()
        h.sighting("2027-01-03T21:00") // night of 25 Teves (day date 4 January)
        val t = h.timeline("2027-01-04", "2027-02-28")
        assertEquals(
            listOf("day of 2027-02-01", "night of 2027-02-01", "day of 2027-02-02", "night of 2027-02-02"),
            t.slots(),
        )
    }

    @Test
    fun aNewPeriodEndsTheOldBeinonisButNotItsYomHachodesh() {
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.sighting("2027-01-29T10:00") // before day 30 of the first
        val t = h.timeline("2027-01-04", "2027-02-10")
        assertTrue(t.onahs.flatMap { it.reasons }.none { it is Reason.OnahBeinonis && it.sightingId == "sighting-1" })
        assertEquals(listOf("hachodesh"), t.onah("day of 2027-02-01")!!.kinds())
    }

    @Test
    fun haflagahKeepsALongerIntervalUntilItPasses() {
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.sighting("2027-02-01T10:00") // interval 30
        h.sighting("2027-02-26T10:00") // interval 26
        val t = h.timeline("2027-03-01", "2027-04-30")
        assertEquals(listOf("haflagah26"), t.onah("day of 2027-03-23")!!.kinds())
        assertTrue(t.onah("day of 2027-03-27")!!.kinds().containsAll(listOf("haflagah30", "beinonis30")))

        val last =
            h.timeline(
                "2027-03-01",
                "2027-04-30",
                customVestos { it.copy(haflagahKept = HaflagahKept.LAST_INTERVAL) },
            )
        assertTrue(last.onah("day of 2027-03-27")!!.kinds().none { it == "haflagah30" })
    }

    @Test
    fun threeEqualIntervalsFixAVesesThatReplacesBeinonis() {
        val h = History()
        // Interval 28 three times: each sighting 27 days after the last.
        listOf("2027-01-03", "2027-01-30", "2027-02-26", "2027-03-25").forEach { h.sighting("${it}T10:00") }
        val t = h.timeline("2027-03-26", "2027-05-31")
        val fixed = assertNotNull(t.onah("day of 2027-04-21"))
        assertTrue("kavua-haflagah28" in fixed.kinds())
        assertTrue(t.onahs.flatMap { it.reasons }.none { it is Reason.OnahBeinonis })

        val keepBeinonis =
            h.timeline(
                "2027-03-26",
                "2027-05-31",
                customVestos { it.copy(onahBeinonisWithKavua = true) },
            )
        assertNotNull(keepBeinonis.onah("day of 2027-04-23"))
    }

    @Test
    fun aFixedIntervalIsUprootedAfterThreeMisses() {
        val h = History()
        listOf("2027-01-03", "2027-01-30", "2027-02-26", "2027-03-25", "2027-04-25", "2027-05-26", "2027-06-27")
            .forEach { h.sighting("${it}T10:00") }
        val t = h.timeline("2027-06-28", "2027-08-31")
        assertTrue(t.onahs.flatMap { it.reasons }.none { it is Reason.KavuaHaflagah })
        assertTrue(t.onahs.flatMap { it.reasons }.any { it is Reason.OnahBeinonis }, "beinonis returns")
    }

    @Test
    fun threeMonthsOnOneDateFixAVesesForEveryMonth() {
        val h = History()
        val first = LocalDate(2027, 1, 3)
        (0..2).forEach { h.sighting("${monthsLater(first, it)}T10:00") }
        val fourth = monthsLater(first, 3)
        val fifth = monthsLater(first, 4)
        val t = h.timeline(fourth.toString(), fifth.toString())
        assertTrue("kavua-hachodesh${clock.hebrewDate(first).day}" in t.onah("day of $fourth")!!.kinds())
        assertTrue("kavua-hachodesh${clock.hebrewDate(first).day}" in t.onah("day of $fifth")!!.kinds())
        assertTrue(t.onahs.flatMap { it.reasons }.none { it is Reason.OnahBeinonis })
    }

    @Test
    fun yomHachodeshFromThe30thBeforeA29DayMonthIsASetting() {
        val date = thirtiethBeforeAShortMonth(LocalDate(2027, 1, 1))
        val h = History()
        h.sighting("${date}T10:00")
        val target = date.plusDays(30)
        val t = h.timeline(date.toString(), target.plusDays(3).toString())
        assertEquals(1, clock.hebrewDate(target).day)
        assertTrue("hachodesh-moved" in t.onah("day of $target")!!.kinds())

        val skip =
            h.timeline(
                date.toString(),
                target.toString(),
                customVestos {
                    it.copy(yomHachodeshMissingDay = MissingMonthDay.SKIP)
                },
            )
        assertTrue(skip.onahs.flatMap { it.reasons }.none { it is Reason.YomHachodesh })
    }

    @Test
    fun aBeinHashmashosSightingKeepsVestosFromBothOnahs() {
        val sunset = clock.boundaries(LocalDate(2027, 1, 3), brooklyn).sunset
        val h = History()
        h.entries += Entry("s", EntryType.SIGHTING, sunset + 10.minutes, brooklyn)
        val both = h.timeline("2027-01-30", "2027-02-03")
        assertTrue(both.onah("day of 2027-02-01")!!.kinds().contains("beinonis30"))
        assertTrue(both.onah("night of 2027-02-01")!!.kinds().contains("beinonis30"))

        val classified =
            h.timeline(
                "2027-01-30",
                "2027-02-03",
                customVestos {
                    it.copy(beinHashmashosSighting = BeinHashmashosSighting.AS_CLASSIFIED)
                },
            )
        assertTrue(classified.onah("day of 2027-02-01")!!.kinds().none { it == "beinonis30" })
    }

    @Test
    fun pregnancyPausesVestosUntilAPeriodAfterTheBirth() {
        // Vestos stopped from the pregnancy entry, and back with the first period after the birth.
        val rules =
            customVestos {
                it.copy(pregnancyStops = PregnancyStops.WHEN_ENTERED, afterBirth = AfterBirth.RESUME_WITH_FIRST_PERIOD)
            }
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.add(EntryType.PREGNANCY, "2027-01-20T10:00")
        val paused = h.timeline("2027-01-20", "2027-03-31", rules)
        assertTrue(paused.onahs.isEmpty())
        assertNotNull(paused.vestosPausedFrom)
        assertTrue(h.status("2027-02-01T12:00", rules).vestosPaused)

        h.add(EntryType.BIRTH, "2027-09-20T10:00")
        assertTrue(h.timeline("2027-09-20", "2027-12-31", rules).onahs.isEmpty())
        assertEquals(
            PeriodKind.NIDDAH,
            h
                .timeline("2027-09-20", "2027-09-21", rules)
                .periods
                .last()
                .kind,
        )

        h.sighting("2028-03-01T10:00")
        val resumed = h.timeline("2028-03-02", "2028-04-30", rules)
        assertNull(resumed.vestosPausedFrom)
        assertTrue(
            resumed.onahs.flatMap { it.reasons }.any { it is Reason.OnahBeinonis && it.sightingId == "sighting-4" },
        )
        assertTrue(resumed.onahs.flatMap { it.reasons }.none { it is Reason.Haflagah }, "no interval across the birth")
    }

    @Test
    fun anOnahOnMikvahNightIsFlagged() {
        // Mikvah night of a 3 January night sighting is the night of 16 January (Hebrew day date). A night sighting
        // on the same Hebrew date a month earlier puts its yom hachodesh on that night.
        val mikvahNightDay = LocalDate(2027, 1, 16)
        var earlier = LocalDate(2026, 12, 10)
        while (clock.hebrewDate(earlier).day !=
            clock.hebrewDate(mikvahNightDay).day
        ) {
            earlier = earlier.plusDays(1)
        }
        val h = History()
        h.sighting("${earlier.plusDays(-1)}T21:00")
        h.hefsek("${earlier.plusDays(4)}T13:00")
        h.mikvah("${earlier.plusDays(11)}T21:00")
        h.sighting("2027-01-03T21:00")
        h.hefsek("2027-01-08T13:00")
        val t = h.timeline("2027-01-01", "2027-01-31")
        assertEquals(
            LocalDate(2027, 1, 15),
            t.cycles
                .last()
                .sevenDays
                .last(),
        )
        assertTrue(FlagKind.ONAH_ON_MIKVAH_NIGHT in t.flags.map { it.kind })
    }
}
