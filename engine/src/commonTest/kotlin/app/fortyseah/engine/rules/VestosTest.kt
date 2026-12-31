package app.fortyseah.engine.rules

import app.fortyseah.testing.History
import app.fortyseah.testing.TestPlaces
import app.fortyseah.testing.askedEachTime
import app.fortyseah.testing.at
import app.fortyseah.testing.customVestos
import app.fortyseah.testing.flagKinds
import app.fortyseah.testing.kinds
import app.fortyseah.testing.mikvahNightDate
import app.fortyseah.testing.onah
import app.fortyseah.testing.sampleCycle
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.testing.slots
import app.fortyseah.testing.startingClock
import app.fortyseah.testing.uprootedByPasses
import app.fortyseah.zmanim.plusDays
import app.fortyseah.zmanim.plusHebrewMonths
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Onah beinonis, haflagah, yom hachodesh, Or Zarua and simple vest kavua. */
class VestosTest {
    private val brooklyn = TestPlaces.brooklyn

    @Test
    fun oneSightingGivesTheWholeOfDays30And31WithYomHachodeshMergedIntoOneOnah() {
        val h = History()
        h.sighting("2027-01-03T10:00") // day onah, 24 Teves; 24 Shevat is 1 February
        val t = h.timeline("2027-01-04", "2027-02-28")
        assertEquals(
            listOf("night of 2027-01-31", "day of 2027-02-01", "night of 2027-02-01", "day of 2027-02-02"),
            t.slots(),
        )
        assertEquals(listOf("beinonis30", "or-zarua"), t.onahs[0].kinds())
        assertEquals(listOf("beinonis30", "hachodesh"), t.onahs[1].kinds())
        assertEquals(listOf("beinonis31"), t.onahs[2].kinds())
        assertEquals(listOf("beinonis31"), t.onahs[3].kinds())
        assertEquals(
            startingClock.onahWindow(LocalDate(2027, 2, 1), t.onahs[1].slot.onah, brooklyn).start,
            t.onahs[1].start,
        )
    }

    @Test
    fun aNightSightingKeepsTheWholeOfDays30And31() {
        val h = History()
        h.sighting("2027-01-03T21:00") // night of 25 Teves (day date 4 January); day 30 is 2 February
        val t = h.timeline("2027-01-04", "2027-02-28")
        assertEquals(
            listOf(
                "day of 2027-02-01",
                "night of 2027-02-01",
                "day of 2027-02-02",
                "night of 2027-02-02",
                "day of 2027-02-03",
            ),
            t.slots(),
        )
        // Yom hachodesh's Or Zarua, and not day 29's (NG Niddah 91:7, p. תתכ). Asked of her rav each time, day 29's
        // too, with no question here: yom hachodesh's keeps that onah anyway.
        assertEquals(listOf("or-zarua"), t.kinds("day of 2027-02-01"))
        val asked = h.timeline("2027-01-03", "2027-02-28", askedEachTime(RavQuestion.ONAH_BEFORE_BEINONIS))
        assertEquals(listOf("or-zarua", "or-zarua"), asked.kinds("day of 2027-02-01"))
        assertEquals(emptyList(), asked.ravQuestions())
        assertEquals(listOf("beinonis30", "hachodesh"), t.kinds("night of 2027-02-01"))
        assertEquals(listOf("beinonis31"), t.kinds("day of 2027-02-03"))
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
    }

    /** Synthetic: a haflagah of 28 set on 25 March 2027, then periods 31, 32 and 32 days apart, past three of its onahs. */
    private fun haflagahOf28ThenThreeMisses() =
        History().apply {
            listOf("2027-01-03", "2027-01-30", "2027-02-26", "2027-03-25", "2027-04-25", "2027-05-26", "2027-06-27")
                .forEach { sighting("${it}T10:00") }
        }

    private fun Timeline.keepsAFixedInterval(): Boolean =
        onahs.flatMap { it.reasons }.any { it is Reason.Kavua && it.pattern.kind == KavuaKind.HAFLAGAH }

    @Test
    fun aFixedIntervalIsUprootedAfterThreeMisses() {
        val h = haflagahOf28ThenThreeMisses()
        val t = h.timeline("2027-06-28", "2027-08-31", Presets.of(PresetId.CHASSIDISH).uprootedByPasses())
        assertFalse(t.keepsAFixedInterval())
        assertTrue(t.onahs.flatMap { it.reasons }.any { it is Reason.OnahBeinonis }, "beinonis returns")
        // By the Chassidish default, a pass counts only with a bedikah during it (BB 11:9 n. יח).
        val unchecked = h.timeline("2027-04-01", "2027-08-31")
        assertTrue(unchecked.keepsAFixedInterval(), "still in effect")
        // While whether it still stands is in doubt, onah beinonis is kept beside it, as are both sides.
        assertTrue(unchecked.onahs.flatMap { it.reasons }.any { it is Reason.OnahBeinonis }, "beinonis kept too")
        // It is a question only where her rav is asked each time.
        assertEquals(emptyList(), unchecked.ravQuestions())
        assertEquals(
            setOf(RavQuestion.UPROOTING_WITHOUT_BEDIKAH),
            h
                .timeline("2027-04-01", "2027-08-31", askedEachTime(RavQuestion.UPROOTING_WITHOUT_BEDIKAH))
                .ravQuestions()
                .toSet(),
        )
    }

    @Test
    fun aKavuaOnahPassedWithNoBedikahLeavesItInDoubtBeforeTheNextPeriodOnlyByTheSetting() {
        // Synthetic: the haflagah of 28's onah is 21 April; she checks only that night, after it (BB 11:9 n. כ).
        val h = History()
        h.sightings("10:00", "2027-01-03", "2027-01-30", "2027-02-26", "2027-03-25")
        h.bedikah("2027-04-21T21:00")

        fun day30(preset: PresetId) =
            h.timeline("2027-04-21", "2027-04-30", Presets.of(preset)).kinds("day of 2027-04-23")
        assertTrue("beinonis30" in day30(PresetId.CHASSIDISH), "onah beinonis is kept beside it")
        assertFalse("beinonis30" in day30(PresetId.OVADIA_YOSEF), "it stands as it did (THK 16:9, 16:11)")
    }

    @Test
    fun aPassWithNoBedikahStartsTheMissesAgain() {
        // Checked on the first and the last two onahs, not the second: she may have seen on it, so only two count.
        val h = haflagahOf28ThenThreeMisses()
        listOf("2027-04-21", "2027-06-22").forEach { h.bedikah("${it}T12:00") }
        h.sighting("2027-07-28T10:00")
        h.bedikah("2027-07-24T12:00")
        val kavua = h.timeline("2027-04-01", "2027-07-27").kavuahs.single { it.pattern.kind == KavuaKind.HAFLAGAH }
        val from = kavua.uprootedFrom
        assertTrue(from == null || from > h.at("2027-07-28T10:00"), "not uprooted by 24 July: $from")
    }

    @Test
    fun aBedikahCountsInTheOnahWhereItWasRecordedAfterTravel() {
        // Checked in Jerusalem during each onah; the timeline is worked out in Brooklyn.
        val h = haflagahOf28ThenThreeMisses()
        listOf("2027-04-21", "2027-05-22", "2027-06-22").forEach {
            val at = TestPlaces.jerusalem.at("${it}T08:00")
            h.add(EntryType.BEDIKAH, at, where = TestPlaces.jerusalem)
        }
        val t =
            h.timeline(
                Presets.of(PresetId.CHASSIDISH),
                LocalDate(2027, 6, 28),
                LocalDate(2027, 8, 31),
                TestPlaces.brooklyn,
            )
        assertFalse(t.keepsAFixedInterval())
    }

    @Test
    fun aPassWithABedikahDuringItCountsTowardUprooting() {
        // A haflagah of 28 set on 25 March; she checks during each of its next three onahs, with no period on them.
        val h = haflagahOf28ThenThreeMisses()
        listOf("2027-04-21", "2027-05-22", "2027-06-22").forEach { h.bedikah("${it}T12:00") }
        val t = h.timeline("2027-06-28", "2027-08-31")
        assertFalse(t.keepsAFixedInterval())
        // A bedikah only after each onah, that night, does not count (BB 11:9 n. כ).
        val after = haflagahOf28ThenThreeMisses()
        listOf("2027-04-21", "2027-05-22", "2027-06-22").forEach { after.bedikah("${it}T21:00") }
        val late = after.timeline("2027-04-01", "2027-08-31")
        assertTrue(late.keepsAFixedInterval())
    }

    @Test
    fun threeMonthsOnOneDateFixAVesesForEveryMonth() {
        val h = History()
        val first = LocalDate(2027, 1, 3)
        (0..2).forEach { h.sighting("${first.plusHebrewMonths(it)}T10:00") }
        val fourth = first.plusHebrewMonths(3)
        val fifth = first.plusHebrewMonths(4)
        val t = h.timeline(fourth.toString(), fifth.toString())
        assertTrue("kavua-hachodesh${startingClock.hebrewDate(first).dayOfMonth}" in t.onah("day of $fourth")!!.kinds())
        assertTrue("kavua-hachodesh${startingClock.hebrewDate(first).dayOfMonth}" in t.onah("day of $fifth")!!.kinds())
        assertTrue(t.onahs.flatMap { it.reasons }.none { it is Reason.OnahBeinonis })
    }

    @Test
    fun aBeinHashmashosSightingCountsFromTheNight() {
        // Bneh Beisecha 9:2 and Chochmas Adam 108:4; keeping vestos from both onahs is a setting.
        val h = History().apply { sightingAfterSunset(LocalDate(2027, 1, 3), 10) }
        val night = h.timeline("2027-01-30", "2027-02-03")
        assertTrue("beinonis30" in night.kinds("night of 2027-02-01"))
        assertTrue("beinonis30" !in night.kinds("day of 2027-02-01"))
        val both =
            h.timeline(
                "2027-01-30",
                "2027-02-03",
                customVestos { it.copy(beinHashmashosSighting = BeinHashmashosSighting.BOTH_ONAHS) },
            )
        assertTrue("beinonis30" in both.kinds("day of 2027-02-01"))
        assertTrue("beinonis30" in both.kinds("night of 2027-02-01"))
    }

    @Test
    fun pregnancyPausesVestosUntil24MonthsAfterTheBirth() {
        // With no mikvah entered, vestos stop from the pregnancy entry (Code of Jewish Family Purity, p. 75).
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.add(EntryType.PREGNANCY, "2027-01-20T10:00")
        val paused = h.timeline("2027-01-20", "2027-03-31")
        assertTrue(paused.onahs.isEmpty())
        assertEquals(EntryType.PREGNANCY, paused.vestosPaused?.by)
        assertEquals(EntryType.PREGNANCY, h.status("2027-02-01T12:00").vestosPausedBy)

        h.add(EntryType.BIRTH, "2027-09-20T10:00")
        val afterBirth = h.timeline("2027-09-20", "2027-12-31")
        assertTrue(afterBirth.onahs.isEmpty())
        assertEquals(EntryType.BIRTH, afterBirth.vestosPaused?.by)
        assertEquals(
            PeriodKind.NIDDAH,
            h
                .timeline("2027-09-20", "2027-09-21")
                .periods
                .last()
                .kind,
        )

        // Still stopped up to 24 months after the birth: periods 20 days apart then set a vest kavua only lechumra.
        val before = History().apply { entries += h.entries }
        before.sightings("10:00", "2029-07-22", "2029-08-10", "2029-08-29", "2029-09-17")
        val stopped = before.timeline("2029-09-17", "2029-10-31")
        assertEquals(listOf(KavuaKind.HAFLAGAH to true), stopped.kavuahs.map { it.pattern.kind to it.pattern.lechumra })

        // Back after them.
        h.sighting("2029-10-01T10:00")
        val resumed = h.timeline("2029-10-02", "2029-11-30")
        assertNull(resumed.vestosPaused)
        assertTrue(
            resumed.onahs.flatMap { it.reasons }.any { it is Reason.OnahBeinonis && it.sightingId == "sighting-4" },
        )
        assertTrue(resumed.onahs.flatMap { it.reasons }.none { it is Reason.Haflagah }, "no interval across the birth")
    }

    @Test
    fun aVestOnMikvahNightMovesItToTheNextNight() {
        // Mikvah night of a 3 January night sighting is the night of 16 January (Hebrew day date). A night sighting
        // on the same Hebrew date a month earlier puts its yom hachodesh on that night (Bneh Beisecha 18:5).
        val mikvahNightDay = LocalDate(2027, 1, 16)
        var earlier = LocalDate(2026, 12, 10)
        while (startingClock.hebrewDate(earlier).dayOfMonth !=
            startingClock.hebrewDate(mikvahNightDay).dayOfMonth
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
        assertTrue(FlagKind.MIKVAH_NIGHT_MOVED_FOR_ONAH in t.flagKinds())
        assertEquals(LocalDate(2027, 1, 16), t.mikvahNightDate())
    }

    @Test
    fun aFlowAfterANiddahStainOrASightingThatDoesNotCountSetsItsOwnVestos() {
        // A shailah never sets a vest; the flow that follows it does (Code of Jewish Family Purity, p. 66).
        for (start in listOf<History.() -> Unit>(
            { shailah("2027-01-03T10:00", ShailahOutcome.NIDDAH) },
            { sighting("2027-01-03T10:00", countsForVestos = false) },
        )) {
            val h = History().apply(start)
            h.sighting("2027-01-05T10:00")
            val t = h.timeline("2027-01-01", "2027-03-01")
            assertEquals(1, t.cycles.size)
            assertTrue("beinonis30" in t.kinds("day of 2027-02-03"), "day 30 from the flow")
            assertTrue(t.kinds("day of 2027-02-01").isEmpty(), "nothing from the stain")
        }
    }

    @Test
    fun theIntervalFromASightingInThe24MonthsToTheFirstAfterThemCounts() {
        // A sighting while vestos are stopped is an irregular period for what follows (p. 75).
        val h = History()
        h.add(EntryType.BIRTH, "2027-01-03T10:00")
        h.sighting("2028-11-20T10:00")
        h.sighting("2029-01-02T10:00")
        val t = h.timeline("2029-01-02", "2029-03-31")
        assertTrue("haflagah44" in t.kinds("day of 2029-02-14"), "${t.onahs.map { it.slot to it.kinds() }}")
    }

    @Test
    fun noIntervalCountsFromASightingInPregnancyAcrossABirthOrMiscarriage() {
        for (end in listOf(EntryType.BIRTH, EntryType.MISCARRIAGE)) {
            val h = History()
            h.add(EntryType.PREGNANCY, "2026-06-01T12:00")
            h.sighting("2026-09-01T10:00")
            h.add(end, "2027-01-03T10:00")
            h.sighting("2029-01-02T10:00")
            val t = h.timeline("2029-01-02", "2031-12-31")
            assertTrue(t.onahs.none { o -> o.kinds().any { it.startsWith("haflagah") } }, "$end")
        }
    }

    @Test
    fun theDayCountGoesFromTheLastPeriodThatSetVestos() {
        val counts = sampleCycle().apply { sighting("2026-12-27T10:00") }.timeline("2026-11-01", "2027-01-10")
        val more = assertNotNull(counts.dayCounts(LocalDate(2026, 12, 29), INTERVALS))
        assertEquals(3, more.sinceSighting)
        assertEquals(LocalDate(2026, 12, 27), more.sightingDate)
        // Both days counted, as the engine counts a haflagah (p. 65).
        assertEquals(listOf(29), more.intervals)

        // A stain answered niddah begins a period, but the count stays with the sighting, as onah beinonis does.
        val stain = sampleCycle().apply { shailah("2026-12-20T10:00", ShailahOutcome.NIDDAH) }
        val counted = stain.timeline("2026-11-01", "2026-12-31").dayCounts(LocalDate(2026, 12, 22), INTERVALS)
        assertEquals(LocalDate(2026, 11, 29), assertNotNull(counted).sightingDate)

        // A sighting in the seven days starts a period of its own for vestos.
        val restart = sampleSeparation().apply { sighting("2026-12-06T10:00") }.timeline("2026-11-01", "2026-12-10")
        assertEquals(listOf(8), assertNotNull(restart.dayCounts(LocalDate(2026, 12, 7), INTERVALS)).intervals)
    }

    private companion object {
        /** As many intervals as a day card lists. */
        const val INTERVALS = 3
    }
}
