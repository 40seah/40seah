package app.fortyseah.engine.rules

import app.fortyseah.engine.facts.Occasion
import app.fortyseah.engine.facts.StatusLine
import app.fortyseah.testing.History
import app.fortyseah.testing.TestPlaces
import app.fortyseah.testing.askedEachTime
import app.fortyseah.testing.chassidishClock
import app.fortyseah.testing.customSeparation
import app.fortyseah.testing.customVestos
import app.fortyseah.testing.flagKinds
import app.fortyseah.testing.hebrewDay
import app.fortyseah.testing.kinds
import app.fortyseah.testing.mikvahNightDate
import app.fortyseah.testing.nightfall
import app.fortyseah.testing.onah
import app.fortyseah.testing.postponedSeparation
import app.fortyseah.testing.startingClock
import app.fortyseah.testing.thirtiethBeforeAShortMonth
import app.fortyseah.testing.vestSlots
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.plusDays
import app.fortyseah.zmanim.plusHebrewMonths
import app.fortyseah.zmanim.roundedLater
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

/** The onah rules of the Chassidish preset, each with its source in docs/presets/presets.md, and their options. */
class OnahRulesTest {
    private val brooklyn = TestPlaces.brooklyn

    /** One sighting by day on 3 January 2027 (24 Teves); 24 Shevat is 1 February, day 30. */
    private fun one() = History().apply { sighting("2027-01-03T10:00") }

    /** The same, with its hefsek and mikvah. */
    private fun oneCycle() = History().apply { cycle("2027-01-03T10:00") }

    /** Then a period 20 days on, by day on 22 January, with its hefsek and mikvah. */
    private fun twentyDaysApart() = one().apply { cycle("2027-01-22T10:00") }

    /** Intervals of 36, 37 and 35 days, the last to 18 April. */
    private fun pastDay31() =
        History().apply { sightings("10:00", "2027-01-03", "2027-02-07", "2027-03-15", "2027-04-18") }

    /** Intervals of 27, 28 and 26 days, the last to 22 March. */
    private fun byDay29() =
        History().apply { sightings("10:00", "2027-01-03", "2027-01-29", "2027-02-25", "2027-03-22") }

    /** Whether the yom hachodesh of the period on [date] is kept, where one outside her cycles is or not by [rule]. */
    private fun History.keepsTheDateOf(
        date: String,
        rule: Kept = Kept.NOT_KEPT,
        blood: BedikahBlood = Presets.of(PresetId.CHASSIDISH).vestos.bedikahBlood,
    ): Boolean {
        val on = LocalDate.parse(date).plusHebrewMonths(1)
        val settings = customVestos { it.copy(outsideHerCycles = rule, bedikahBlood = blood) }
        return "hachodesh" in timeline("$on", "$on", settings).kinds("day of $on")
    }

    /** Day 30 alone, with its bedikah best made on day 31. */
    private fun bestOnDay31(change: (VestosRules) -> VestosRules = { it }) =
        customVestos {
            change(
                it.copy(
                    onahBeinonisDays = BeinonisDays.DAY_30,
                    beinonisBedikahDays = BeinonisBedikahDays.DAY_30_BEST_ON_31,
                ),
            )
        }

    /** The notes on a mikvah night that falls in an onah. */
    private val onahNotes =
        setOf(
            FlagKind.ONAH_ON_MIKVAH_NIGHT,
            FlagKind.OR_ZARUA_ON_MIKVAH_NIGHT_BEDIKAH,
            FlagKind.DAY_31_ON_MIKVAH_NIGHT,
            FlagKind.VEST_ON_MIKVAH_NIGHT,
            FlagKind.MIKVAH_NIGHT_MOVED_FOR_ONAH,
            FlagKind.MIKVAH_NIGHT_MOVED_FOR_ONAH_ASK_RAV,
        )

    private fun Timeline.onahNoteKinds() = flagKinds().filter { it in onahNotes }

    /** Each day of onah beinonis kept in the range, with its count. */
    private fun History.beinonis(
        from: String,
        to: String,
        settings: HalachicSettings,
    ) = timeline(from, to, settings)
        .onahs
        .flatMap { o -> o.reasons.filterIsInstance<Reason.OnahBeinonis>().map { it.day to o.slot.dayDate } }
        .toSet()

    /** The onahs kept as the Or Zarua onah of onah beinonis. */
    private fun Timeline.beforeBeinonis() =
        onahs
            .filter { o ->
                o.reasons.any { it is Reason.OrZarua && it.of is Reason.OnahBeinonis }
            }.map { it.slot.toString() }

    @Test
    fun onahBeinonisIsTheNightAndTheDayOfDays30And31() {
        // Bneh Beisecha 9:7: whatever the onah of the sighting. Day 30 is also yom hachodesh here.
        val t = one().timeline("2027-01-04", "2027-02-28")
        assertTrue("beinonis30" in t.kinds("night of 2027-01-31"))
        assertEquals(listOf("beinonis30", "hachodesh"), t.kinds("day of 2027-02-01"))
        assertEquals(listOf("beinonis31"), t.kinds("night of 2027-02-01"))
        assertEquals(listOf("beinonis31"), t.kinds("day of 2027-02-02"))
        assertTrue(t.kinds("night of 2027-02-02").isEmpty())
        // The booklet's reading (pp. 65 to 66 and 79): the onah of the sighting alone.
        val alone =
            one().timeline(
                "2027-01-04",
                "2027-02-28",
                customVestos {
                    it.copy(onahBeinonisSpan = VestSpan.SIGHTING_ONAH)
                },
            )
        assertEquals(listOf("or-zarua"), alone.kinds("night of 2027-01-31"))
        assertTrue(alone.kinds("night of 2027-02-01").isEmpty())
    }

    @Test
    fun whichDaysAreOnahBeinonisIsASetting() {
        // 3 January is 24 Teves, a month of 29 days; 24 Shevat is 1 February, day 30.
        fun days(
            h: History,
            rule: BeinonisDays,
        ) = h.beinonis("2027-01-04", "2027-03-31", customVestos { it.copy(onahBeinonisDays = rule) })
        val d30 = 30 to LocalDate(2027, 2, 1)
        val d31 = 31 to LocalDate(2027, 2, 2)
        assertEquals(setOf(d30, d31), days(one(), BeinonisDays.DAYS_30_AND_31))
        assertEquals(setOf(d30), days(one(), BeinonisDays.DAY_30))
        assertEquals(setOf(d31), days(one(), BeinonisDays.DAY_31))
        assertEquals(setOf(d30, d31), days(one(), BeinonisDays.DAY_31_AND_30_AFTER_SHORT_MONTH))
        assertEquals(setOf(d30), days(one(), BeinonisDays.DATE_ONLY))
        assertEquals(setOf(d30), days(one(), BeinonisDays.DAY_30_AND_DATE))
        // From a 30-day month (Shevat), the date is day 31, and day 30 is kept only where the setting says.
        val shevat = History().apply { sighting("2027-02-03T10:00") }
        val shevatDays = { rule: BeinonisDays -> days(shevat, rule).map { it.first }.toSet() }
        assertEquals(setOf(31), shevatDays(BeinonisDays.DAY_31_AND_30_AFTER_SHORT_MONTH))
        assertEquals(setOf(31), shevatDays(BeinonisDays.DATE_ONLY))
        assertEquals(setOf(30, 31), shevatDays(BeinonisDays.DAY_30_AND_DATE))
    }

    @Test
    fun theDateOfOnahBeinonisIsKeptWhateverYomHachodeshDoesWithAMissing30th() {
        // Seen on a 30th before a 29-day month: the 29th and the 1st, even when yom hachodesh skips that month.
        val d = thirtiethBeforeAShortMonth(LocalDate(2027, 1, 1))
        val h = History().apply { cycle("${d}T10:00") }
        val settings =
            customVestos {
                it.copy(
                    onahBeinonisDays = BeinonisDays.DATE_ONLY,
                    yomHachodeshMissingDay = MissingMonthDay.SKIP,
                    beinonisBedikahDays = BeinonisBedikahDays.DAY_30,
                )
            }
        val t = h.timeline("$d", "${d.plusDays(60)}", settings)
        val kept = t.onahs.filter { o -> o.reasons.any { it is Reason.OnahBeinonis } }
        assertEquals(setOf(d.plusDays(29), d.plusDays(30)), kept.map { it.slot.dayDate }.toSet())
        // The 1st is the date, not day 31 by count: it still asks for its bedikah.
        assertEquals(BedikahOnOnah.REQUIRED, t.onah("day of ${d.plusDays(30)}")?.bedikah)
    }

    @Test
    fun theOnahBeforeEveryVestIsKeptToo() {
        // P. 63: from the beginning of the night before an onah expected by day; p. 68: regular or irregular alike.
        val t = one().timeline("2027-01-04", "2027-02-28")
        assertTrue("or-zarua" in t.kinds("night of 2027-01-31"), "yom hachodesh's")
        // Bneh Beisecha 9:8: none before onah beinonis, which is a whole day of its own.
        assertTrue(t.beforeBeinonis().isEmpty())
    }

    @Test
    fun theOnahBeforeOnahBeinonisIsKeptAsTheSettingSays() {
        // Day 29 by day (Bneh Beisecha 9:8): never (Chassidish), after a night onset, or always (Agurah 189:1).
        fun before(
            at: String,
            rule: OrZaruaBeforeBeinonis,
            span: VestSpan = VestSpan.NIGHT_AND_DAY,
        ) = History()
            .apply { sighting(at) }
            .timeline(
                "2027-02-04",
                "2027-03-31",
                customVestos { it.copy(orZaruaBeforeBeinonis = rule, onahBeinonisSpan = span) },
            ).beforeBeinonis()
        // A night sighting on 2 February is day 1 on 3 February; day 29 is 3 March.
        val night = "2027-02-02T21:00"
        val day = "2027-02-03T10:00"
        val day29 = listOf("day of 2027-03-03")
        assertEquals(emptyList(), before(night, OrZaruaBeforeBeinonis.NEVER))
        assertEquals(day29, before(night, OrZaruaBeforeBeinonis.AFTER_NIGHT_ONSET))
        assertEquals(emptyList(), before(day, OrZaruaBeforeBeinonis.AFTER_NIGHT_ONSET))
        assertEquals(day29, before(night, OrZaruaBeforeBeinonis.ALWAYS))
        assertEquals(day29, before(day, OrZaruaBeforeBeinonis.ALWAYS))
        // With the onah of the sighting alone, the onahs before a day sighting's are the nights of days 30 and 31.
        assertEquals(
            listOf("night of 2027-03-03", "night of 2027-03-04"),
            before(day, OrZaruaBeforeBeinonis.ALWAYS, VestSpan.SIGHTING_ONAH),
        )
    }

    @Test
    fun aThirtiethBeforeA29DayMonthKeepsThe29thThe1stAndTheNext30th() {
        // Bneh Beisecha, p. 91: seen on 30 Nissan with a 29-day Iyar, she keeps 29 Iyar, 1 Sivan and 30 Sivan, even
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
        val t = h.timeline("2027-02-01", "2027-03-31")
        assertTrue("hachodesh-carried" in t.kinds("day of $again"))

        // Its Or Zarua onah too, unless the setting leaves it out (Bneh Beisecha 9:10).
        fun carriedOrZarua(settings: HalachicSettings) =
            h.timeline("2027-02-01", "2027-03-31", settings).onahs.any { o ->
                o.reasons.any { it is Reason.OrZarua && (it.of as? Reason.YomHachodesh)?.carried == true }
            }
        assertTrue(carriedOrZarua(Presets.of(PresetId.CHASSIDISH)))
        assertFalse(carriedOrZarua(customVestos { it.copy(orZaruaCarriedOver = Kept.NOT_KEPT) }))
        val notCarried =
            h.timeline(
                "2027-02-01",
                "2027-03-31",
                customVestos {
                    it.copy(yomHachodeshDuringFlow = Kept.NOT_KEPT)
                },
            )
        assertTrue("hachodesh-carried" !in notCarried.kinds("day of $again"))
    }

    @Test
    fun whichVestosHaveAnOrZaruaOnahIsASetting() {
        // Yom hachodesh is not a vest kavua; three intervals of 28 days are.
        val kavua = History().apply { sightings("10:00", "2027-01-03", "2027-01-30", "2027-02-26", "2027-03-25") }

        fun orZarua(
            h: History,
            rule: OrZaruaFor,
        ) = h
            .timeline("2027-01-04", "2027-05-31", customVestos { it.copy(orZaruaFor = rule) })
            .onahs
            .any { o -> o.reasons.any { it is Reason.OrZarua } }
        assertTrue(orZarua(one(), OrZaruaFor.EVERY_VEST))
        assertFalse(orZarua(one(), OrZaruaFor.KAVUA_ONLY))
        assertTrue(orZarua(kavua, OrZaruaFor.KAVUA_ONLY))
        assertFalse(orZarua(kavua, OrZaruaFor.NONE))
    }

    @Test
    fun haflagahCanBeCountedInOnahsFromTheEndOfTheFlow() {
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.hefsek("2027-01-07T15:00") // the count starts with the night of 7 January
        h.mikvah("2027-01-14T21:00")
        h.sighting("2027-01-30T10:00") // day of 30 January
        h.hefsek("2027-02-03T15:00")
        val t =
            h.timeline(
                "2027-02-04",
                "2027-03-31",
                customVestos { it.copy(haflagahCount = HaflagahCount.ONAHS_FROM_END_OF_FLOW) },
            )
        // From the night of 7 January to the day of 30 January: 46 onahs; again from the night of 3 February.
        val start = OnahSlot(LocalDate(2027, 1, 8), Onah.NIGHT)
        val n = start.onahNumberOn(OnahSlot(LocalDate(2027, 1, 30), Onah.DAY))
        assertEquals(46, n)
        val expected = OnahSlot(LocalDate(2027, 2, 4), Onah.NIGHT).onahNumbered(n)
        assertTrue("haflagah46-onahs" in t.kinds(expected.toString()))
    }

    @Test
    fun howLongALongerIntervalIsKeptIsASetting() {
        // Intervals of 30, 26, 27 and 25 days: the 30 has had three shorter ones after it.
        val h =
            History().apply {
                sightings(
                    "10:00",
                    "2027-01-03",
                    "2027-02-01",
                    "2027-02-26",
                    "2027-03-24",
                    "2027-04-17",
                )
            }

        fun kept(rule: HaflagahKept) =
            h
                .timeline("2027-04-18", "2027-05-31", customVestos { it.copy(haflagahKept = rule) })
                .onahs
                .flatMap { o -> o.reasons.filterIsInstance<Reason.Haflagah>().map { it.interval } }
                .toSet()
        assertEquals(setOf(30, 27, 25), kept(HaflagahKept.UNTIL_PASSED))
        assertEquals(setOf(27, 25), kept(HaflagahKept.AT_MOST_THREE_SHORTER), "Bneh Beisecha 8:10")
        assertEquals(setOf(25), kept(HaflagahKept.UPROOTED))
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
        val h = pastDay31()

        fun beinonis(settings: HalachicSettings = Presets.of(PresetId.CHASSIDISH)) =
            h.timeline("2027-05-01", "2027-05-31", settings).onahs.filter { o ->
                o.kinds().any { it.startsWith("beinonis") }
            }
        assertTrue(beinonis().isNotEmpty())
        // Igros Moshe YD 3:46: not after three long cycles; or not when three are two days or more from day 30.
        assertTrue(beinonis(customVestos { it.copy(onahBeinonisLongCycles = LongCycles.AFTER_THREE_LONG) }).isEmpty())
        assertTrue(beinonis(customVestos { it.copy(onahBeinonisLongCycles = LongCycles.TWO_DAYS_AWAY) }).isEmpty())
    }

    @Test
    fun onahBeinonisMayBeSetAsideForPeriodsThatAlwaysComeByDay29() {
        // Am Mordechai 24, pp. 129-130.
        val h = byDay29()

        fun day30(
            option: LongCycles,
            on: String,
        ) = "beinonis30" in
            h.timeline(on, on, customVestos { it.copy(onahBeinonisLongCycles = option) }).kinds("day of $on")
        assertTrue(day30(LongCycles.AFTER_THREE_PAST_30, "2027-04-20"))
        // One of 30 days does not end it; 30, 30 and 32 in a row do.
        h.sighting("2027-04-20T10:00")
        assertFalse(day30(LongCycles.AFTER_THREE_PAST_30_OR_BY_29, "2027-05-19"))
        h.sightings("10:00", "2027-05-19", "2027-06-19")
        assertTrue(day30(LongCycles.AFTER_THREE_PAST_30_OR_BY_29, "2027-07-18"))
    }

    @Test
    fun aDateSoonerThanSheHasEverSeenIsKeptOrNotByTheSetting() {
        // The date of 18 April, 11 Iyar, is day 31.
        val h = pastDay31()
        assertTrue(h.keepsTheDateOf("2027-04-18", Kept.KEPT))
        assertFalse(h.keepsTheDateOf("2027-04-18"))
        // Once she sees sooner, 27 days on, the date after it is kept.
        h.sighting("2027-05-14T10:00")
        assertTrue(h.keepsTheDateOf("2027-05-14"))
    }

    @Test
    fun aDateLaterThanSheHasEverSeenIsNotKeptAfterThreeCycles() {
        // The date of 25 February comes on day 31, after two of them; that of 22 March on day 30, after the third.
        val h = byDay29()
        assertTrue(one().apply { sightings("10:00", "2027-01-29", "2027-02-25") }.keepsTheDateOf("2027-02-25"))
        assertTrue(h.keepsTheDateOf("2027-03-22", Kept.KEPT))
        assertFalse(h.keepsTheDateOf("2027-03-22"))
        // One period on day 34 is enough for the date after it, on day 31.
        h.sighting("2027-04-24T10:00")
        assertTrue(h.keepsTheDateOf("2027-04-24"))
    }

    @Test
    fun oneCycleLongAgoStillCountsAmongHers() {
        // 27 days, then 36, 37 and 35: the date of 14 May comes on day 30.
        val h = one().apply { sightings("10:00", "2027-01-29", "2027-03-05", "2027-04-10", "2027-05-14") }
        assertTrue(h.keepsTheDateOf("2027-05-14"))
    }

    /** Not the date of a vest that is not kavua, nor day 30, outside the cycles she has had. */
    private val byHerCycles =
        customVestos {
            it.copy(
                outsideHerCycles = Kept.NOT_KEPT,
                onahBeinonisLongCycles = LongCycles.AFTER_THREE_PAST_30_OR_BY_29,
                longCyclesAfterAPause = LongCyclesAfterAPause.STAYS_SET_ASIDE,
            )
        }

    /** The vestos kept in the 40 days after a period on [date], after which nothing is entered. */
    private fun History.keptAfter(
        date: String,
        settings: HalachicSettings = byHerCycles,
    ): Set<String> {
        val from = LocalDate.parse(date)
        val onahs = timeline("$from", "${from.plusDays(40)}", settings).onahs
        return onahs.flatMap { it.kinds() }.toSet() intersect setOf("beinonis30", "hachodesh")
    }

    @Test
    fun whatHerCyclesSetLastsThroughAPause() {
        val h = pastDay31()
        h.add(EntryType.MISCARRIAGE, "2027-05-20T10:00")
        h.sighting("2027-07-01T10:00")
        assertEquals(emptySet(), h.keptAfter("2027-07-01"))
        val all = h.timeline("2027-01-01", "2027-07-31", byHerCycles)
        assertFalse(RavQuestion.LONG_CYCLES_AFTER_A_PAUSE in all.ravQuestions())
    }

    @Test
    fun whatHerCyclesSetEndsAtAPauseAloneWhereItIsKeptAgainAfterOne() {
        // R. Willig's cycles over R. Ovadia Yosef's preset, which leaves the pause to her rav.
        val roy = Presets.of(PresetId.OVADIA_YOSEF)
        val overRoy =
            customVestos(PresetId.OVADIA_YOSEF) {
                it.copy(onahBeinonisLongCycles = LongCycles.AFTER_THREE_PAST_30_OR_BY_29)
            }
        assertEquals(LongCyclesAfterAPause.KEPT_AGAIN, roy.vestos.longCyclesAfterAPause)

        fun History.asksOfAPause() =
            RavQuestion.LONG_CYCLES_AFTER_A_PAUSE in timeline("2027-01-01", "2027-07-31", overRoy).ravQuestions()
        // Bleeding again in the same period, and a period that sets no vest kavua.
        val again = pastDay31().apply { hefsek("2027-05-12T15:00") }
        again.sighting("2027-05-19T10:00")
        val setsNone = pastDay31().apply { sighting("2027-05-25T10:00") }
        setsNone.entries[4] = setsNone.entries[4].copy(countsForKavua = false)
        for ((date, h) in listOf("2027-05-19" to again, "2027-05-25" to setsNone)) {
            assertFalse("beinonis30" in h.keptAfter(date, overRoy), date)
            assertFalse(h.asksOfAPause(), date)
        }
        val paused = pastDay31().apply { add(EntryType.MISCARRIAGE, "2027-05-20T10:00") }
        paused.sighting("2027-07-01T10:00")
        assertTrue("beinonis30" in paused.keptAfter("2027-07-01", overRoy))
        assertTrue(paused.asksOfAPause())
        // Noted, the way of the app when he answered: kept again, with nothing to ask.
        val noted = SettingsCodec.withRavAnswers(overRoy, mapOf(RavQuestion.LONG_CYCLES_AFTER_A_PAUSE to RAV_NOTED))
        assertTrue("beinonis30" in paused.keptAfter("2027-07-01", noted))
        assertFalse(
            RavQuestion.LONG_CYCLES_AFTER_A_PAUSE in paused.timeline("2027-01-01", "2027-07-31", noted).ravQuestions(),
        )
    }

    @Test
    fun cyclesWhileVestosAreStoppedSetNothing() {
        // Intervals of 28 days, all in a pregnancy but the first period (Am Mordechai 24, p. 121).
        val h = one().apply { add(EntryType.PREGNANCY, "2027-01-20T10:00") }
        h.sightings("10:00", "2027-01-30", "2027-02-26", "2027-03-25", "2027-04-21", "2027-05-18")
        h.add(EntryType.MISCARRIAGE, "2027-06-01T10:00")
        h.sighting("2027-07-14T10:00")
        assertEquals(setOf("beinonis30", "hachodesh"), h.keptAfter("2027-07-14"))
    }

    @Test
    fun aCycleFromASightingWhileVestosAreStoppedIsNotCounted() {
        // The months after the birth end on 13 December 2026: of the intervals of 36, 37 and 36 days, the first is from
        // a sighting in them.
        val h = History().apply { add(EntryType.BIRTH, "2025-01-03T10:00") }
        h.sightings("10:00", "2026-11-20", "2026-12-25", "2027-01-30", "2027-03-06")
        assertEquals(setOf("beinonis30", "hachodesh"), h.keptAfter("2027-03-06"))
        h.sighting("2027-04-10T10:00")
        assertEquals(emptySet(), h.keptAfter("2027-04-10"))
    }

    @Test
    fun cyclesBeforeAPauseAreNotCountedWithThoseAfterIt() {
        // As for a vest kavua: intervals of 36 and 36 days, a miscarriage, and two more of 36.
        val h = one().apply { sightings("10:00", "2027-02-07", "2027-03-14") }
        h.add(EntryType.MISCARRIAGE, "2027-04-01T10:00")
        h.sightings("10:00", "2027-05-10", "2027-06-14", "2027-07-19")
        assertEquals(setOf("beinonis30", "hachodesh"), h.keptAfter("2027-07-19"))
        h.sighting("2027-08-23T10:00")
        assertEquals(emptySet(), h.keptAfter("2027-08-23"))
    }

    @Test
    fun whatHerCyclesSetEndsAfterThreeOffItThoughAPauseCameBetween() {
        // Past day 31, then two of 28 days, a miscarriage, and one more: day 30 is kept again.
        val h = pastDay31().apply { sightings("10:00", "2027-05-15", "2027-06-11") }
        assertFalse("beinonis30" in h.keptAfter("2027-06-11"))
        h.add(EntryType.MISCARRIAGE, "2027-06-20T10:00")
        h.sighting("2027-08-01T10:00")
        assertFalse("beinonis30" in h.keptAfter("2027-08-01"))
        h.sighting("2027-08-28T10:00")
        assertTrue("beinonis30" in h.keptAfter("2027-08-28"))
    }

    @Test
    fun oneCycleOnItsSideStartsTheCountOffItAgain() {
        // Past day 31, then two of 28 days, one of 36, and one of 28.
        val h = pastDay31().apply { sightings("10:00", "2027-05-15", "2027-06-11", "2027-07-16", "2027-08-12") }
        assertFalse("beinonis30" in h.keptAfter("2027-08-12"))
    }

    @Test
    fun aPeriodThatSetsNoVestKavuaCountsForNoCycle() {
        // Intervals of 36, 37 and 35 days, the second or the last period marked as setting none.
        for (i in listOf(1, 3)) {
            val h = pastDay31()
            h.entries[i] = h.entries[i].copy(countsForKavua = false)
            assertEquals(setOf("beinonis30", "hachodesh"), h.keptAfter("2027-04-18"), "$i")
        }
    }

    @Test
    fun whatHerCyclesSetWaitsInTheMonthsAfterABirth() {
        // As a vest kavua does; nor do the cycles in them set any (Am Mordechai 24, p. 121).
        val h = pastDay31()
        h.add(EntryType.BIRTH, "2028-01-20T10:00")
        h.sightings("10:00", "2028-04-02", "2028-05-08", "2028-06-13", "2028-07-19")
        assertEquals(setOf("beinonis30", "hachodesh"), h.keptAfter("2028-07-19"))
    }

    @Test
    fun bleedingAgainInTheCleanDaysCountsNeitherForHerCyclesNorAgainstThem() {
        // Periods on 3 and 30 January and 27 February are two cycles, though the flows are 28, 12 and 18 days apart.
        val h = one().apply { sightings("10:00", "2027-01-30", "2027-02-10", "2027-02-27") }
        h.hefsek("2027-02-03T15:00")
        assertEquals(setOf("beinonis30", "hachodesh"), h.keptAfter("2027-02-27"))
        // The third, on day 28.
        h.sighting("2027-03-26T10:00")
        assertEquals(emptySet(), h.keptAfter("2027-03-26"))
        // Three cycles of 35 days or more, then bleeding again on day 32 of the period.
        val long = pastDay31().apply { hefsek("2027-05-12T15:00") }
        long.sighting("2027-05-19T10:00")
        assertEquals(emptySet(), long.keptAfter("2027-05-19"))
        // Cycles of 35, 37 and 45 days, then bleeding again on day 12: its date is day 42 of the period, not day 31.
        val within = one().apply { sightings("10:00", "2027-02-06", "2027-03-14", "2027-04-27") }
        within.hefsek("2027-05-01T15:00")
        within.sighting("2027-05-08T10:00")
        assertEquals(setOf("hachodesh"), within.keptAfter("2027-05-08"))
    }

    @Test
    fun aPeriodAfterTheSevenCleanDaysIsACycleWithNoMikvahEntered() {
        // Days 26, 30, 31 and 28, the last 13 days after the seven clean days: its date comes on day 31.
        val h = one().apply { sightings("10:00", "2027-01-28", "2027-02-26", "2027-03-28") }
        h.hefsek("2027-04-04T13:00")
        h.sighting("2027-04-24T10:00")
        assertTrue(h.keepsTheDateOf("2027-04-24"))
        // Days 27, 28 and 31. The seven clean days end as Yom Kippur begins, which puts mikvah night off, and she sees
        // that day: its date comes on day 31.
        val putOff = History().apply { sightings("10:00", "2027-07-05", "2027-07-31", "2027-08-27", "2027-09-26") }
        putOff.hefsek("2027-10-03T13:00")
        putOff.sighting("2027-10-11T10:00")
        assertTrue(putOff.keepsTheDateOf("2027-10-11"))
    }

    @Test
    fun bloodOnABedikahThatSetAVestCountsAmongHerCycles() {
        // Intervals of 28, 29 and 28 days, and blood on day 24 before the last: its date comes on day 26.
        val h = one().apply { sightings("10:00", "2027-01-30", "2027-02-27") }
        h.hefsek("2027-03-03T13:00")
        h.mikvah("2027-03-10T23:30")
        h.bloodOnBedikah("2027-03-22T10:00")
        h.sighting("2027-03-26T10:00")
        assertTrue(h.keepsTheDateOf("2027-03-22", blood = BedikahBlood.WITH_THE_FLOW_AFTER))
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
        val h = oneCycle()
        val missing = h.status("2027-02-01T20:00").bedikahNeeded
        assertEquals("day of 2027-02-01", missing?.slot.toString())
        assertEquals(BedikahOnOnah.REQUIRED, missing?.bedikah)
        h.bedikah("2027-02-01T21:30")
        assertNull(h.status("2027-02-02T08:00").bedikahNeeded)
    }

    @Test
    fun days30And31EachAskForABedikahOnceInTheirDayOnah() {
        // SAH 189 s.k. 1; she stays apart until it is done (SA 189:4; Bneh Beisecha 11:1, 11:12).
        val h = oneCycle()

        fun bedikos(settings: HalachicSettings = Presets.of(PresetId.CHASSIDISH)) =
            h
                .timeline("2027-01-30", "2027-02-04", settings)
                .onahs
                .filter { it.bedikah == BedikahOnOnah.REQUIRED }
                .map { it.slot.toString() }
        assertEquals(listOf("day of 2027-02-01", "day of 2027-02-02"), bedikos())
        assertEquals(
            listOf("night of 2027-01-31", "day of 2027-02-01", "night of 2027-02-01", "day of 2027-02-02"),
            bedikos(customVestos { it.copy(beinonisBedikah = BeinonisBedikah.EACH_ONAH) }),
        )
        // The booklet: day 30 alone (pp. 68 to 69).
        assertEquals(
            listOf("day of 2027-02-01"),
            bedikos(customVestos { it.copy(beinonisBedikahDays = BeinonisBedikahDays.DAY_30) }),
        )
    }

    @Test
    fun anIrregularVestAsksForABedikahReminderForADay() {
        // A haflagah of 20 days, from 3 and 22 January, falls on 10 February, apart from any day 30.
        val h = twentyDaysApart()
        val onah = h.timeline("2027-02-05", "2027-02-15").onahs.single { "haflagah20" in it.kinds() }
        assertEquals(BedikahOnOnah.REMINDER_ONLY, onah.bedikah)
        assertTrue(onah.awaitsBedikah(onah.end))
        // With nothing felt the vest lapses (p. 69), at the later of a day after and the end of the second onah after.
        val until = assertNotNull(onah.bedikahAwaitedUntil)
        assertTrue(until >= onah.end + 1.days)
        assertFalse(onah.awaitsBedikah(until))
        val aDay = customVestos { it.copy(reminderBedikahUntil = ReminderBedikahUntil.A_DAY) }
        val plain =
            h.timeline(aDay, LocalDate(2027, 2, 5), LocalDate(2027, 2, 15)).onahs.single {
                "haflagah20" in
                    it.kinds()
            }
        assertEquals(plain.end + 1.days, plain.bedikahAwaitedUntil)
    }

    @Test
    fun anIrregularVestMayAskForNoBedikah() {
        // The haflagah of 20 above, and day 31, whose own reminder stays.
        val settings =
            customVestos {
                it.copy(
                    reminderBedikahUntil = ReminderBedikahUntil.NOT_ASKED,
                    beinonisBedikahDays = BeinonisBedikahDays.DAY_30_AND_ASK_ON_31,
                )
            }
        val onahs = twentyDaysApart().timeline(settings, LocalDate(2027, 2, 5), LocalDate(2027, 2, 28)).onahs
        assertNull(onahs.single { "haflagah20" in it.kinds() }.bedikah)
        assertEquals(BedikahOnOnah.REMINDER_ONLY, onahs.last { "beinonis31" in it.kinds() }.bedikah)
    }

    @Test
    fun day30sBedikahMayBeBestOnDay31() {
        // Day 30 is 1 February. One made sooner than day 31 is enough (Am Mordechai 24, p. 123).
        val h = oneCycle()
        val settings = bestOnDay31 { it.copy(reminderBedikahUntil = ReminderBedikahUntil.NOT_ASKED) }
        val day31 = LocalDate(2027, 2, 2)
        val morning = chassidishClock.boundaries(day31, brooklyn).sunrise

        fun lines(now: String) = h.todayView(now, settings).lines
        assertTrue(StatusLine.BedikahBestOn(day31) in lines("2027-02-01T20:00"))
        assertTrue(StatusLine.BedikahNeeded in lines("2027-02-02T12:00"))
        val asked = h.snapshot(h.at("2027-02-01T20:00"), settings).occasions(days = 2)
        val bedikah = asked.filterIsInstance<Occasion.BedikahAfterOnah>().single()
        assertEquals(morning.roundedLater() to day31, bedikah.at to bedikah.bestOn)
        h.bedikah("2027-02-01T21:30")
        assertNull(h.status("2027-02-01T22:00", settings).separatedBy)
    }

    @Test
    fun afterANightOnsetDay30sBedikahIsBestTheDayAfterThatNight() {
        val h = History().apply { cycle("2027-01-03T03:00") }
        val settings =
            bestOnDay31 {
                it.copy(
                    onahBeinonisSpan = VestSpan.SIGHTING_ONAH,
                    reminderBedikahUntil = ReminderBedikahUntil.NOT_ASKED,
                )
            }
        val onah = h.timeline("2027-02-01", "2027-02-02", settings).onah("night of 2027-01-31")
        assertEquals(LocalDate(2027, 2, 2), onah?.bedikahBest?.date)
    }

    @Test
    fun aBedikahThatAnotherVestAsksForTooIsAskedForAsTheOnahEnds() {
        // The date, 24 Shevat, is day 30 too, and its reminder comes as the onah ends.
        val onah = one().timeline("2027-02-01", "2027-02-01", bestOnDay31()).onah("day of 2027-02-01")!!
        assertEquals(listOf("beinonis30", "hachodesh"), onah.kinds().filterNot { it == "or-zarua" }.sorted())
        assertNull(onah.bedikahBest)
    }

    @Test
    fun aBedikahDueAlreadyIsAskedForBeforeOneBestMadeLater() {
        // A vest kavua of 29 days passes on 25 April with no bedikah, and then day 30, whose own is best on the 27th.
        val h = History()
        listOf("2027-01-03", "2027-01-31", "2027-02-28", "2027-03-28").forEach { h.cycle("${it}T10:00") }
        val settings = bestOnDay31 { it.copy(besideKavua = BesideKavua.STRAY_AND_BEINONIS_KEPT) }
        assertNotNull(h.timeline("2027-04-26", "2027-04-26", settings).onah("day of 2027-04-26")?.bedikahBest)
        assertTrue(StatusLine.BedikahNeeded in h.todayView("2027-04-26T21:00", settings).lines)
    }

    @Test
    fun aShailahAboutTheBedikahAnsweredOkIsTheBedikah() {
        val h = oneCycle()
        h.add(EntryType.SHAILAH, "2027-02-01T21:30", ShailahOutcome.CONTINUE, aboutBedikah = true)
        assertNull(h.status("2027-02-02T08:00").bedikahNeeded)
    }

    @Test
    fun anOnahAwaitingItsBedikahReachesIntoALaterRange() {
        val h = oneCycle()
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
        val h = oneCycle()
        h.sighting("2027-01-27T10:00")
        h.hefsek("2027-01-31T15:00")
        val onah = h.timeline("2027-01-30", "2027-02-03").onahs.first { it.slot.toString() == "day of 2027-02-01" }
        assertNull(onah.bedikah)
    }

    @Test
    fun mikvahNightOnYomKippurMovesToTheNextNight() {
        val h = postponedSeparation()
        val moved = h.timeline("2027-10-01", "2027-10-15")
        assertTrue(FlagKind.MIKVAH_NIGHT_MOVED in moved.flagKinds())
        val night = moved.cycles.last().mikvahNight!!
        val expected = nightfall(LocalDate(2027, 10, 11))
        assertEquals(expected, night)
        // Day 7 lasts until its nightfall; then the seven days are over, waiting for the moved night.
        assertEquals(7, h.status("2027-10-10T18:00").sevenDaysDay)
        val waiting = h.status("2027-10-11T12:00")
        assertEquals(PeriodKind.SEVEN_DAYS, waiting.kind)
        assertNull(waiting.sevenDaysDay)
    }

    @Test
    fun anOrZaruaOnMikvahNightMovesItWithNothingToAsk() {
        // Hefsek so that mikvah night is the night before yom hachodesh's day onah: its Or Zarua falls on it (18:6).
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.sighting("2027-01-20T10:00")
        h.hefsek("2027-01-24T15:00")

        fun result(rule: OrZaruaOnMikvahNight) =
            h.timeline("2027-01-30", "2027-02-02", customVestos { it.copy(orZaruaOnMikvahNight = rule) })
        // The Chassidish default keeps it like the vest: mikvah night moves (BB 18:6).
        val t = h.timeline("2027-01-24", "2027-02-02")
        assertTrue(FlagKind.MIKVAH_NIGHT_MOVED_FOR_ONAH in t.flagKinds())
        assertEquals(LocalDate(2027, 2, 1), t.mikvahNightDate())
        assertEquals(emptyList(), t.ravQuestions())
        val asked = result(OrZaruaOnMikvahNight.ASK_RAV)
        assertTrue(FlagKind.ONAH_ON_MIKVAH_NIGHT in asked.flagKinds())
        assertNotNull(asked.onah("night of 2027-01-31"))
        assertEquals(LocalDate(2027, 1, 31), asked.mikvahNightDate())
        assertTrue(result(OrZaruaOnMikvahNight.WAIVED).onahNoteKinds().isEmpty())
        assertTrue(
            FlagKind.OR_ZARUA_ON_MIKVAH_NIGHT_BEDIKAH in result(OrZaruaOnMikvahNight.WAIVED_AFTER_BEDIKAH).flagKinds(),
        )
    }

    @Test
    fun aMikvahNightMovedPastYomTovAndThenCancelledLeavesNoNoteOrQuestion() {
        // Synthetic: mikvah night moved past both nights of Sukkos, where her rav is asked each time.
        val h = History()
        h.sighting("2027-09-16T10:00")
        h.hefsek("2027-10-07T15:00")
        val asked = askedEachTime(RavQuestion.MOVED_ONTO_YOM_TOV)
        val moved = h.timeline("2027-10-06", "2027-10-20", asked)
        assertTrue(FlagKind.MIKVAH_NIGHT_MOVED in moved.flagKinds(), "${moved.flagKinds()}")
        assertTrue(RavQuestion.MOVED_ONTO_YOM_TOV in moved.ravQuestions())
        // A sighting in the seven days cancels that mikvah night: neither its note nor its question is left.
        h.sighting("2027-10-10T10:00")
        val cancelled = h.timeline("2027-10-06", "2027-10-20", asked)
        assertTrue(FlagKind.MIKVAH_NIGHT_MOVED !in cancelled.flagKinds(), "${cancelled.flagKinds()}")
        assertTrue(RavQuestion.MOVED_ONTO_YOM_TOV !in cancelled.ravQuestions())
    }

    @Test
    fun mikvahNightMovesOffTheNightsOfDays30And31() {
        // A long flow: mikvah night falls on the night of day 30 of its own period (Bneh Beisecha 18:5, 18:6).
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.hefsek("2027-01-24T15:00")

        fun result(settings: HalachicSettings = Presets.of(PresetId.CHASSIDISH)) =
            h.timeline("2027-01-24", "2027-02-03", settings)
        // Day 31 kept like day 30: past both nights.
        val moved = result()
        assertEquals(LocalDate(2027, 2, 2), moved.mikvahNightDate(), "past the night of day 31")
        assertEquals(listOf(FlagKind.MIKVAH_NIGHT_MOVED_FOR_ONAH), moved.onahNoteKinds())
        // Settled (NG Niddah ch. 92, p. תתכו), so nothing to ask.
        assertEquals(emptyList(), moved.ravQuestions())
        val asked = result(customSeparation { it.copy(day31OnMikvahNight = Day31OnMikvahNight.ASK_RAV) })
        assertEquals(LocalDate(2027, 2, 1), asked.mikvahNightDate(), "to the night of day 31")
        assertEquals(
            listOf(FlagKind.MIKVAH_NIGHT_MOVED_FOR_ONAH, FlagKind.DAY_31_ON_MIKVAH_NIGHT),
            asked.onahNoteKinds(),
        )
        val waived = result(customSeparation { it.copy(day31OnMikvahNight = Day31OnMikvahNight.WAIVED) })
        assertTrue(FlagKind.DAY_31_ON_MIKVAH_NIGHT !in waived.flagKinds())
        // Knesses Yechezkel 33: mikvah night stays, and they stay apart that night.
        val stays = result(customSeparation { it.copy(vestOnahOnMikvahNight = VestOnahOnMikvahNight.STAYS_APART) })
        assertEquals(LocalDate(2027, 1, 31), stays.mikvahNightDate())
        assertTrue(FlagKind.VEST_ON_MIKVAH_NIGHT in stays.flagKinds())
        assertTrue(FlagKind.MIKVAH_NIGHT_MOVED_FOR_ONAH !in stays.flagKinds())
    }

    /** Mikvah night, with its notes, where a vest's onah moves it one night: day 30's night is 28 days after [onset]. */
    private fun movedOneNight(
        onset: String,
        hefsekAfter: Int = 21,
        settings: (SeparationRules) -> SeparationRules = { it },
    ): Pair<LocalDate?, List<FlagKind>> {
        val first = LocalDate.parse(onset)
        val h = History().apply { sighting("${onset}T10:00").also { hefsek("${first.plusDays(hefsekAfter)}T15:00") } }
        val oneNight =
            customSeparation {
                settings(
                    it.copy(
                        vestOnahOnMikvahNight = VestOnahOnMikvahNight.MOVES_ONE_NIGHT,
                        day31OnMikvahNight = Day31OnMikvahNight.WAIVED,
                        movedOntoYomTov = MovedOntoYomTov.MOVES,
                    ),
                )
            }
        val t = h.timeline("${first.plusDays(21)}", "${first.plusDays(33)}", oneNight)
        return t.mikvahNightDate() to t.flagKinds().filter { it == FlagKind.MIKVAH_NIGHT_MOVED || it in onahNotes }
    }

    @Test
    fun aMikvahNightThatMovesOneNightStaysWhereTheNextNightWouldPutItOffFurther() {
        // TK 24:109, p. תרסד: to the next night, but not to Friday night, nor where it would be put off again. Synthetic.
        val moved = listOf(FlagKind.MIKVAH_NIGHT_MOVED_FOR_ONAH)
        val apart = listOf(FlagKind.VEST_ON_MIKVAH_NIGHT)
        assertEquals(LocalDate(2027, 2, 1) to moved, movedOneNight("2027-01-03"), "Sunday night to Monday night")
        assertEquals(LocalDate(2027, 2, 4) to apart, movedOneNight("2027-01-07"), "the next is Friday night")
        assertEquals(LocalDate(2027, 10, 9) to apart, movedOneNight("2027-09-11"), "the next is Yom Kippur")
        assertEquals(LocalDate(2027, 4, 20) to apart, movedOneNight("2027-03-23"), "the next is Yom Tov")
        val ontoYomTov = movedOneNight("2027-03-23") { it.copy(movedOntoYomTov = MovedOntoYomTov.STAYS) }
        assertEquals(LocalDate(2027, 4, 21) to moved, ontoYomTov, "where she may immerse on Yom Tov night")
        val day31Kept = movedOneNight("2027-01-03") { it.copy(day31OnMikvahNight = Day31OnMikvahNight.KEPT) }
        assertEquals(LocalDate(2027, 1, 31) to apart, day31Kept, "the next is in an onah too")
        val offAFast = movedOneNight("2027-09-13", hefsekAfter = 20)
        assertEquals(LocalDate(2027, 10, 12) to listOf(FlagKind.MIKVAH_NIGHT_MOVED) + moved, offAFast, "off Yom Kippur")
    }

    @Test
    fun aChabadMikvahNightOnTheDateOfHerVestMovesOneNightButNotToFridayNight() {
        // The date of her second flow, a Hebrew month on, is the mikvah night of a flow that is not hers. Synthetic.
        fun mikvahNight(
            second: String,
            flow: String,
            hefsek: String,
        ): Timeline =
            History()
                .apply {
                    sightings("22:00", "2027-01-03", second)
                    hefsek("2027-02-03T16:00")
                    mikvah("2027-02-10T20:30")
                    sighting("${flow}T10:00", countsForVestos = false)
                    hefsek("${hefsek}T16:00")
                }.timeline("2027-02-15", "2027-03-05", Presets.of(PresetId.CHABAD))
        val moved = mikvahNight("2027-01-29", flow = "2027-02-15", hefsek = "2027-02-21")
        assertEquals(LocalDate(2027, 3, 1), moved.mikvahNightDate(), "Sunday night to Monday night")
        assertEquals(listOf(FlagKind.MIKVAH_NIGHT_MOVED_FOR_ONAH), moved.flagKinds())
        val stays = mikvahNight("2027-01-26", flow = "2027-02-12", hefsek = "2027-02-18")
        assertEquals(LocalDate(2027, 2, 25), stays.mikvahNightDate(), "Thursday night")
        assertEquals(listOf(FlagKind.VEST_ON_MIKVAH_NIGHT), stays.flagKinds())
        assertEquals(listOf("hachodesh"), stays.kinds("night of 2027-02-25"), "and they stay apart")
    }

    @Test
    fun whereOnlyAnAnswerOfHerRavKeepsTheNextNightFromHerHeIsAskedAheadOfIt() {
        // The next night is Yom Tov, kept from her until he answers. Synthetic.
        val h = History().apply { sighting("2027-03-23T10:00").also { hefsek("2027-04-13T15:00") } }
        val asked =
            askedEachTime(RavQuestion.MOVED_ONTO_YOM_TOV).let {
                it.copy(
                    separation =
                        it.separation.copy(
                            vestOnahOnMikvahNight = VestOnahOnMikvahNight.MOVES_ONE_NIGHT,
                            day31OnMikvahNight = Day31OnMikvahNight.WAIVED,
                        ),
                )
            }
        val t = h.timeline("2027-04-13", "2027-04-25", asked)
        assertEquals(LocalDate(2027, 4, 20), t.mikvahNightDate())
        assertEquals(listOf(RavQuestion.MOVED_ONTO_YOM_TOV), t.ravQuestions())
    }

    @Test
    fun offTheNightOfDay30AfterADayOnsetChassidishAsksARav() {
        // BB 18 n. טו: after a day onset he says to ask whether she may immerse on the night of day 30. Synthetic: seen
        // in Shevat, which has 30 days, so the date is day 31, and only day 30 keeps its night.
        fun moved(
            onset: String,
            preset: PresetId = PresetId.CHASSIDISH,
        ): List<FlagKind> {
            val h = History().apply { sighting(onset).also { hefsek("2027-01-31T15:00") } }
            return h.timeline("2027-01-31", "2027-02-12", Presets.of(preset)).flagKinds()
        }
        val asked = FlagKind.MIKVAH_NIGHT_MOVED_FOR_ONAH_ASK_RAV
        assertTrue(asked in moved("2027-01-10T10:00"))
        assertTrue(asked !in moved("2027-01-09T21:00"), "after a night onset he says it moves")
        val others = PresetId.bases - PresetId.CHASSIDISH
        others.forEach { assertTrue(asked !in moved("2027-01-10T10:00", it), it.key) }
    }

    @Test
    fun theDay31NoteIsOnlyForTheNightOfDay31() {
        // Mikvah night on the night of day 30, which stays where only a vest kavua keeps them apart.
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.hefsek("2027-01-24T15:00")
        val t =
            h.timeline(
                "2027-01-25",
                "2027-02-03",
                customSeparation {
                    it.copy(
                        vestOnahOnMikvahNight = VestOnahOnMikvahNight.KAVUA_APART_OTHERS_STAY,
                        day31OnMikvahNight = Day31OnMikvahNight.ASK_RAV,
                    )
                },
            )
        assertEquals(LocalDate(2027, 1, 31), t.mikvahNightDate())
        assertTrue(FlagKind.DAY_31_ON_MIKVAH_NIGHT !in t.flagKinds())
    }

    @Test
    fun day31AloneKeepsEveryRuleOfOnahBeinonis() {
        // Onah beinonis on day 31 only; mikvah night falls on its night. With `DAY_31_ON_MIKVAH_NIGHT` left
        // to her rav, only the setting on day 31 alone decides whether it moves.
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.hefsek("2027-01-25T15:00")

        fun result(alone: Day31Alone) =
            h.timeline(
                "2027-01-25",
                "2027-02-04",
                customVestos {
                    it.copy(
                        onahBeinonisDays = BeinonisDays.DAY_31,
                        day31Alone = alone,
                    )
                }.let { it.copy(separation = it.separation.copy(day31OnMikvahNight = Day31OnMikvahNight.ASK_RAV)) },
            )
        // It keeps her from immersing, as day 30 would.
        val full = result(Day31Alone.FULL_RULES)
        assertEquals(LocalDate(2027, 2, 2), full.mikvahNightDate())
        // As a second day: mikvah night stays, with day 31's note.
        val second = result(Day31Alone.LIKE_A_SECOND_DAY)
        assertEquals(LocalDate(2027, 2, 1), second.mikvahNightDate())
        assertTrue(FlagKind.DAY_31_ON_MIKVAH_NIGHT in second.flagKinds())
    }

    @Test
    fun aMikvahNightMovedForAnOnahMovesAgainOffYomKippur() {
        // Day 30 is 10 October 2027, the eve of Yom Kippur; the night after it is Yom Kippur.
        val h = History()
        h.sighting("2027-09-11T10:00")
        h.hefsek("2027-10-02T15:00")
        val t = h.timeline("2027-10-01", "2027-10-15")
        assertEquals(LocalDate(2027, 10, 11), t.mikvahNightDate())
        assertEquals(
            listOf(FlagKind.MIKVAH_NIGHT_MOVED_FOR_ONAH, FlagKind.MIKVAH_NIGHT_MOVED),
            t.flagKinds().filter { it == FlagKind.MIKVAH_NIGHT_MOVED || it in onahNotes },
        )
    }

    @Test
    fun aMikvahNightMovedForAnOnahStaysOnYomTovNightOrMovesPastIt() {
        // Day 30 is Friday 15 October 2027, erev Sukkos; the night it moves to is Shabbos and Yom Tov.
        val h = History()
        h.sighting("2027-09-16T10:00")
        h.hefsek("2027-10-07T15:00")

        fun result(
            ontoYomTov: MovedOntoYomTov,
            day31: Day31OnMikvahNight,
        ) = h.timeline(
            "2027-10-06",
            "2027-10-20",
            customSeparation { it.copy(movedOntoYomTov = ontoYomTov, day31OnMikvahNight = day31) },
        )
        // Past the night of day 31, to the second night of Yom Tov, outside Eretz Yisrael (NG Yom Tov 32:15, p. רמה).
        val t = h.timeline("2027-10-06", "2027-10-20")
        assertEquals(LocalDate(2027, 10, 16), t.mikvahNightDate())
        assertEquals(emptyList(), t.ravQuestions())
        // By the stricter side, past both nights, with the question where her rav is asked each time.
        val past = h.timeline("2027-10-06", "2027-10-20", askedEachTime(RavQuestion.MOVED_ONTO_YOM_TOV))
        assertEquals(LocalDate(2027, 10, 17), past.mikvahNightDate())
        assertEquals(listOf(RavQuestion.MOVED_ONTO_YOM_TOV), past.ravQuestions())
        // On Shabbos and Yom Tov night it may stay (Rema YD 197:2), by the lenient options.
        val stays = result(MovedOntoYomTov.STAYS, Day31OnMikvahNight.ASK_RAV)
        assertEquals(LocalDate(2027, 10, 15), stays.mikvahNightDate())
        assertEquals(
            listOf(FlagKind.MIKVAH_NIGHT_MOVED_FOR_ONAH, FlagKind.DAY_31_ON_MIKVAH_NIGHT),
            stays.onahNoteKinds(),
        )
        assertEquals(MikvahPreparation(LocalDate(2027, 10, 15), yomTov = true), stays.cycles.last().preparation)
    }

    /** Synthetic: a pregnancy soon after a mikvah, that [end], if given, ends before it would stop vestos. */
    private fun pregnantInFebruary(end: EntryType? = null) =
        History().apply {
            cycle("2027-01-03T10:00")
            add(EntryType.PREGNANCY, "2027-02-10T12:00")
            end?.let { add(it, "2027-02-20T10:00") }
        }

    @Test
    fun pregnancyStopsVestosOnlyFromThreeMonths() {
        val h = pregnantInFebruary()
        val later = h.timeline("2027-02-01", "2027-02-28")
        assertTrue(later.onahs.isNotEmpty(), "within three months of the mikvah, vestos are still kept (p. 75)")
        // Igros Moshe YD 3:52 and 3:56:4: from the day she knows she is pregnant.
        val entered =
            h.timeline(
                "2027-02-01",
                "2027-02-28",
                customVestos {
                    it.copy(pregnancyStops = PregnancyStops.WHEN_ENTERED)
                },
            )
        assertTrue(entered.onahs.none { it.slot.dayDate > LocalDate(2027, 2, 10) })
        // They stop from the night three Hebrew months after the mikvah.
        val mikvahDay =
            h
                .timeline("2027-01-01", "2027-01-31")
                .cycles
                .single()
                .sevenDays
                .last()
                .plusDays(1)
        val pause = later.vestosPaused!!
        assertEquals(EntryType.PREGNANCY, pause.by)
        val paused = chassidishClock.classify(pause.from, h.place)
        assertEquals(OnahSlot(mikvahDay.plusHebrewMonths(3), Onah.NIGHT), OnahSlot(paused.dayDate, paused.onah))
        assertEquals(EntryType.PREGNANCY, h.status("2027-05-01T12:00").vestosPausedBy)
    }

    @Test
    fun aMiscarriageOrABirthBeforeAPregnancyStoppedVestosStopsThemItself() {
        listOf(EntryType.MISCARRIAGE, EntryType.BIRTH).forEach { end ->
            val h = pregnantInFebruary(end)
            val pause = assertNotNull(h.timeline("2027-02-20", "2027-02-28").vestosPaused, end.name)
            assertEquals(end to h.at("2027-02-20T10:00"), pause.by to pause.from)
            assertEquals(end, h.status("2027-02-21T12:00").vestosPausedBy)
        }
    }

    @Test
    fun afterAnEarlyMiscarriageThePregnancyNoLongerStopsVestosLater() {
        // The first period after it, on 1 April, resumes vestos for good.
        val h = pregnantInFebruary(EntryType.MISCARRIAGE).apply { cycle("2027-04-01T10:00") }
        assertNull(h.timeline("2027-04-01", "2027-05-31").vestosPaused)
        assertTrue("beinonis30" in h.timeline("2027-04-01", "2027-05-31").kinds("day of 2027-04-30"))
    }

    @Test
    fun aSightingWhileVestosAreStoppedSetsIrregularVestosOnly() {
        // Code of Jewish Family Purity, p. 75: niddah as usual, and "only an irregular period" for what follows.
        val h = History()
        h.add(EntryType.BIRTH, "2027-01-03T10:00")
        h.sightings("10:00", "2027-06-01", "2027-06-20", "2027-07-09", "2027-07-28") // 20 days apart, nursing
        // SA 189:33 ("אינה קובעת וסת"); KDT 11:1 to 3; TK 24:98 to 100.
        val t = h.timeline("2027-07-28", "2027-08-31", Presets.of(PresetId.SHULCHAN_ARUCH))
        assertEquals(PeriodKind.NIDDAH, t.periods.first().kind)
        assertTrue("haflagah20" in t.kinds("day of 2027-08-16"))
        assertTrue("beinonis30" in t.kinds("day of 2027-08-26"))
        assertTrue(t.kavuahs.isEmpty() && t.kavuaSuggestions.isEmpty(), "never toward a vest kavua")
        val chabad = h.timeline("2027-07-28", "2027-08-31", Presets.of(PresetId.CHABAD))
        assertTrue(chabad.kavuahs.isEmpty() && chabad.kavuaSuggestions.isEmpty(), "nor for Chabad")
        // By the Chassidish default, they set a vest kavua kept lechumra, beside onah beinonis (BB 22 s.k. יב).
        val lechumra = h.timeline("2027-07-28", "2027-08-31")
        assertEquals(listOf("kavua-haflagah20"), lechumra.kinds("day of 2027-08-16"))
        assertTrue("beinonis30" in lechumra.kinds("day of 2027-08-26"))
        assertEquals(emptyList(), lechumra.ravQuestions())
        // Igros Moshe YD 3:52: a vest kavua can be set within the 24 months.
        val resumed =
            h.timeline(
                "2027-07-28",
                "2027-08-31",
                customVestos {
                    it.copy(afterBirth = AfterBirth.RESUME_WITH_FIRST_PERIOD)
                },
            )
        assertTrue(resumed.kavuahs.isNotEmpty())
        // Today shows them as any vest, not as paused.
        val now = h.status("2027-08-01T12:00")
        assertNull(now.vestosPausedBy)
        assertNotNull(now.nextOnah)
    }

    @Test
    fun aLeapMonthInTheMonthsAfterABirthIsRaisedOnlyWhereHerRavIsAskedAboutItEachTime() {
        fun asks(
            birth: LocalDate,
            settings: HalachicSettings = askedEachTime(RavQuestion.MONTHS_AFTER_A_BIRTH, PresetId.GENERAL_ASHKENAZI),
        ) = History()
            .apply { add(EntryType.BIRTH, "${birth}T10:00") }
            .timeline(settings, birth, birth)
            .ravQuestions() == listOf(RavQuestion.MONTHS_AFTER_A_BIRTH)
        // Synthetic: a birth on 30 Tishrei 5787, a leap year.
        val tishrei = LocalDate(2026, 10, 11)
        assertTrue(asks(tishrei))
        PresetId.bases.forEach { assertFalse(asks(tishrei, Presets.of(it)), it.key) }
        // 1 Nissan 5787: the 24 months end in Nissan 5789 with no leap month in them, so no question.
        assertFalse(asks(LocalDate(2027, 4, 8)))
        // 30 Kislev 5788: no leap month either, though 24 months count from the 29th once a month has no 30th.
        assertFalse(asks(LocalDate(2027, 12, 30)))
        // 1 Nissan 5785: they reach Adar I 5787, a leap year's Adar. So do those from 1 Adar 5785, as month 24.
        assertTrue(asks(LocalDate(2025, 3, 30)))
        assertTrue(asks(LocalDate(2025, 3, 1)))
        // 1 Adar II 5787: no leap year's Adar follows in its months.
        assertFalse(asks(LocalDate(2027, 3, 10)))
    }

    /** Synthetic: a kavua on the 1st (1 Sivan, 1 Tammuz and 1 Av 5787). */
    private fun kavuaOfThe1st() = History().apply { sightings("10:00", "2027-06-06", "2027-07-06", "2027-08-04") }

    /** Then a pregnancy, and a birth on 5 Iyar 5788. */
    private fun kavuaOfThe1stThenABirth() =
        kavuaOfThe1st().apply {
            add(EntryType.PREGNANCY, "2027-08-20T12:00")
            add(EntryType.BIRTH, "2028-05-01T10:00")
        }

    /** Whether the kavua of the 1st is kept on 1 Cheshvan 5788. */
    private fun History.keepsTheFirstOfCheshvan(preset: PresetId): Boolean =
        "kavua-hachodesh1" in timeline("2027-11-01", "2027-11-01", Presets.of(preset)).kinds("day of 2027-11-01")

    @Test
    fun aKavuaOfADateIsKeptAtOnceAfterAMiscarriage() {
        // No mikvah is entered, so how long the pregnancy was is not known (SSH p. 38; Heichalei Deah pp. 60 to 61).
        val h = kavuaOfThe1st().apply { add(EntryType.PREGNANCY, "2027-08-20T12:00") }
        PresetId.bases.forEach { assertFalse(h.keepsTheFirstOfCheshvan(it), "${it.key}, in the pregnancy") }
        h.add(EntryType.MISCARRIAGE, "2027-10-10T10:00")
        PresetId.bases.forEach { assertTrue(h.keepsTheFirstOfCheshvan(it), it.key) }
        assertEquals(listOf("day of 2027-11-01"), h.timeline("2027-10-10", "2027-11-20").vestSlots(), "nothing else")
        // Today names the onah before it, and does not say that vestos are paused.
        val today = h.status("2027-10-28T12:00")
        assertEquals("night of 2027-10-31", today.nextOnah?.slot.toString())
        assertNull(today.vestosPausedBy)
    }

    @Test
    fun aPregnancyWithNoPeriodSinceTheMiscarriageStopsAKavuaOfADateAgain() {
        val h = kavuaOfThe1st().apply { add(EntryType.MISCARRIAGE, "2027-10-10T10:00") }
        val kislev = "day of 2027-12-01"
        assertEquals(listOf("kavua-hachodesh1"), h.timeline("2027-12-01", "2027-12-01").kinds(kislev))
        h.add(EntryType.PREGNANCY, "2027-11-10T10:00")
        // Entered once more, it stops them no later.
        h.add(EntryType.PREGNANCY, "2027-12-05T10:00")
        PresetId.bases.forEach {
            assertTrue(h.keepsTheFirstOfCheshvan(it), it.key)
            assertTrue(h.timeline("2027-12-01", "2027-12-01", Presets.of(it)).kinds(kislev).isEmpty(), it.key)
        }
    }

    @Test
    fun aMiscarriageInTheMonthsAfterABirthDoesNotEndThem() {
        // NG Niddah 112:6: even before day 40.
        val h = kavuaOfThe1stThenABirth().apply { add(EntryType.MISCARRIAGE, "2029-05-02T10:00") }
        PresetId.bases.forEach {
            val t = h.timeline("2029-05-02", "2030-04-05", Presets.of(it))
            assertTrue(t.vestSlots().isEmpty(), "${it.key}: ${t.vestSlots()}")
        }
    }

    /** A kavua of the 1st, whose last mikvah is on the night of 13 Av 5787 (16 August 2027), its day 1. */
    private fun kavuaOfThe1stAndHerMikvah() =
        kavuaOfThe1st().apply {
            hefsek("2027-08-08T18:00")
            mikvah("2027-08-15T22:30")
        }

    private val likeABirth = listOf(PresetId.CHASSIDISH, PresetId.CHABAD)

    @Test
    fun aMiscarriageAfterDay40IsLikeABirthForTheChassidishAndChabad() {
        // NG Niddah 112:5; TK 24:101, counted from the night of the mikvah.
        fun miscarriage(date: String) =
            kavuaOfThe1stAndHerMikvah().apply { add(EntryType.MISCARRIAGE, "${date}T10:00") }
        for (preset in PresetId.bases) {
            assertTrue(miscarriage("2027-09-24").keepsTheFirstOfCheshvan(preset), "${preset.key}, on day 40")
            val after = miscarriage("2027-09-25")
            assertEquals(preset !in likeABirth, after.keepsTheFirstOfCheshvan(preset), "${preset.key}, on day 41")
        }
        for (preset in likeABirth.map(Presets::of)) {
            // 24 months from 23 Elul 5787: 1 Elul 5789 is not kept, and 1 Tishrei is.
            val h = miscarriage("2027-09-25")
            assertEquals(listOf("day of 2029-09-10"), h.timeline("2029-08-01", "2029-09-30", preset).vestSlots())
            // A period in them is irregular.
            h.sighting("2028-01-02T10:00")
            assertTrue("beinonis30" in h.timeline("2028-01-02", "2028-02-29", preset).kinds("day of 2028-01-31"))
            h.sightings("10:00", "2028-01-22", "2028-02-11", "2028-03-02")
            val set = h.timeline("2028-03-02", "2028-03-31", preset).kavuahs.filterNot { it.pattern.lechumra }
            assertEquals(listOf(KavuaKind.YOM_HACHODESH), set.map { it.pattern.kind }, "only the one from before it")
        }
    }

    @Test
    fun theDaysToAMiscarriageCountFromTheMikvahOfHerLastPeriod() {
        fun likeABirth(
            days: String,
            h: History,
        ) = likeABirth.forEach { preset ->
            h.add(EntryType.MISCARRIAGE, "2027-10-03T10:00")
            assertFalse(h.keepsTheFirstOfCheshvan(preset), "$days, ${preset.key}")
        }
        // Not from that of a stain after it (TK 24 n. 162).
        val stain =
            kavuaOfThe1stAndHerMikvah().apply {
                shailah("2027-08-30T10:00", ShailahOutcome.NIDDAH)
                hefsek("2027-09-03T18:00")
                mikvah("2027-09-10T22:30")
            }
        likeABirth("a stain", stain)
        // Nor does a stain with no mikvah after it leave them unknown.
        val stainAlone = kavuaOfThe1stAndHerMikvah().apply { shailah("2027-08-30T10:00", ShailahOutcome.NIDDAH) }
        likeABirth("a stain with no mikvah", stainAlone)
        // Nor from one after bleeding in the pregnancy.
        val bled =
            kavuaOfThe1stAndHerMikvah().apply {
                add(EntryType.PREGNANCY, "2027-09-12T12:00")
                sighting("2027-09-14T10:00")
                hefsek("2027-09-18T18:00")
                mikvah("2027-09-26T22:30")
            }
        likeABirth("bleeding in the pregnancy", bled)
        // Nor does bleeding in it with no mikvah, also when it was entered only after that.
        val bledSince =
            kavuaOfThe1stAndHerMikvah().apply {
                add(EntryType.PREGNANCY, "2027-09-12T12:00")
                sighting("2027-09-14T10:00")
            }
        likeABirth("bleeding with no mikvah", bledSince)
        val enteredAfter =
            kavuaOfThe1stAndHerMikvah().apply {
                sighting("2027-09-14T10:00")
                add(EntryType.PREGNANCY, "2027-09-17T12:00")
            }
        likeABirth("bleeding just before it was entered", enteredAfter)
    }

    @Test
    fun theDaysToAMiscarriageAreNotKnownWhereTheMikvahOfHerLastPeriodWasNotEntered() {
        // A period on 10 September with no mikvah: from that of the one before it, it would be day 56.
        val h = kavuaOfThe1stAndHerMikvah().apply { sighting("2027-09-10T10:00") }
        val pregnant = kavuaOfThe1stAndHerMikvah().apply { sighting("2027-09-10T10:00") }
        pregnant.add(EntryType.PREGNANCY, "2027-09-30T12:00")
        // Two periods with none.
        val two = kavuaOfThe1stAndHerMikvah().apply { sightings("10:00", "2027-08-31", "2027-09-24") }
        listOf(h, pregnant, two).forEachIndexed { i, history ->
            history.add(EntryType.MISCARRIAGE, "2027-10-10T10:00")
            likeABirth.forEach { assertTrue(history.keepsTheFirstOfCheshvan(it), "$i, ${it.key}") }
        }
        // The bleeding of the miscarriage itself is no such period.
        val itsOwn = kavuaOfThe1stAndHerMikvah().apply { sighting("2027-10-08T10:00") }
        itsOwn.add(EntryType.MISCARRIAGE, "2027-10-10T10:00")
        likeABirth.forEach { assertFalse(itsOwn.keepsTheFirstOfCheshvan(it), it.key) }
    }

    @Test
    fun theDaysToAnotherMiscarriageCountFromTheMikvahAfterTheOneBefore() {
        // The first, in a pregnancy, on day 40, with a stain the day before it or none; the second on day 44 from its
        // mikvah, with no period between, its pregnancy entered or not.
        for (stain in listOf(false, true)) {
            for (pregnancy in listOf(false, true)) {
                val h =
                    kavuaOfThe1stAndHerMikvah().apply {
                        add(EntryType.PREGNANCY, "2027-09-20T12:00")
                        if (stain) shailah("2027-09-23T10:00", ShailahOutcome.NIDDAH)
                        add(EntryType.MISCARRIAGE, "2027-09-24T10:00")
                        hefsek("2027-09-30T17:00")
                        mikvah("2027-10-07T21:00")
                    }
                val case = "stain $stain, pregnancy $pregnancy"
                likeABirth.forEach { assertTrue(h.keepsTheFirstOfCheshvan(it), "$case, ${it.key}") }
                if (pregnancy) h.add(EntryType.PREGNANCY, "2027-11-10T12:00")
                h.add(EntryType.MISCARRIAGE, "2027-11-20T10:00")
                likeABirth.forEach {
                    val kept = h.timeline("2027-11-20", "2028-01-10", Presets.of(it)).vestSlots()
                    assertEquals(emptyList(), kept, "$case, ${it.key}")
                }
            }
        }
    }

    @Test
    fun bleedingOfABirthThatAStainBeganIsNoPeriodAfterIt() {
        val h = kavuaOfThe1st().apply { add(EntryType.PREGNANCY, "2027-08-20T12:00") }
        h.shailah("2028-04-30T10:00", ShailahOutcome.NIDDAH)
        h.add(EntryType.BIRTH, "2028-05-01T10:00")
        h.sighting("2028-05-03T10:00")
        assertEquals(emptyList(), h.timeline("2028-05-03", "2028-07-10").vestSlots())
    }

    @Test
    fun noDaysToAMiscarriageCountFromAMikvahBeforeABirth() {
        // A birth, with no mikvah entered after it; a period on 1 Sivan 5790, a pregnancy, and a miscarriage.
        val h = kavuaOfThe1stAndHerMikvah().apply { add(EntryType.BIRTH, "2028-05-01T10:00") }
        h.sighting("2030-06-02T10:00")
        h.add(EntryType.PREGNANCY, "2030-07-01T12:00")
        h.add(EntryType.MISCARRIAGE, "2030-07-20T10:00")
        likeABirth.forEach {
            assertEquals(
                listOf("day of 2030-07-31"),
                h.timeline("2030-07-20", "2030-08-10", Presets.of(it)).vestSlots(),
            )
        }
    }

    @Test
    fun aKavuaOfADateIsKeptAgainWhenThe24MonthsEnd() {
        // With no mikvah entered, vestos stop from the pregnancy entry, so no date passes before it (pp. 75 to 76).
        // The 24 Hebrew months end on 5 Nissan 5790 (8 April 2030): 1 Nissan is not kept, 1 Iyar is, with no period yet.
        val t = kavuaOfThe1stThenABirth().timeline("2030-04-01", "2030-05-10")
        assertEquals(listOf("kavua-hachodesh1"), t.kinds("day of 2030-05-04"))
        assertTrue(t.kinds("day of 2030-04-04").isEmpty())
        assertEquals(listOf("day of 2030-05-04"), t.vestSlots())
    }

    @Test
    fun aLeapMonthIsAddedToThe24MonthsForRavWosnerAndIsOneOfThemForTheOthers() {
        // Two full years end on 5 Iyar 5790, after 1 Iyar (SSH pp. 38 to 39; Shach 184:18). A leap month counted, the
        // months end on 5 Nissan, before it (NG Niddah 109:6; SAH 184 s.k. 24).
        val h = kavuaOfThe1stThenABirth()

        fun firstKept(settings: HalachicSettings) = h.timeline("2030-04-01", "2030-06-10", settings).vestSlots().first()
        val added = setOf(PresetId.GENERAL_ASHKENAZI, PresetId.MORDECHAI_WILLIG)
        PresetId.bases.forEach {
            val day = if (it in added) "day of 2030-06-02" else "day of 2030-05-04"
            assertEquals(day, firstKept(Presets.of(it)), it.key)
        }
        // Her rav's answer from before the minhag's sefer was followed stays: the app's way of then.
        for (answer in listOf(RAV_NOTED, RAV_EACH_TIME)) {
            val general = Presets.of(PresetId.GENERAL_ASHKENAZI)
            val answered = SettingsCodec.withRavAnswers(general, mapOf(RavQuestion.MONTHS_AFTER_A_BIRTH to answer))
            assertEquals("day of 2030-05-04", firstKept(answered), answer)
        }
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
        val eve = startingClock.boundaries(LocalDate(2027, 1, 31), brooklyn)
        val day = startingClock.boundaries(LocalDate(2027, 2, 1), brooklyn)
        val onah = t.onah("day of 2027-02-01")!!
        assertEquals(day.sunrise, onah.start)
        assertEquals(day.sunset, onah.end)
        val night = t.onah("night of 2027-01-31")!!
        assertEquals(eve.sunset, night.start)
        assertEquals(day.sunrise, night.end)
    }

    @Test
    fun theOnahsCanBeWidened() {
        fun dayOnah(times: OnahTimes) =
            one()
                .timeline("2027-02-01", "2027-02-01", Presets.custom().copy(onahTimes = times))
                .onah("day of 2027-02-01")!!
        val plain = Presets.of(PresetId.CHASSIDISH).onahTimes
        val day = chassidishClock.boundaries(LocalDate(2027, 2, 1), brooklyn)
        val wide = dayOnah(plain.copy(edges = OnahEdges.DAWN_AND_NIGHTFALL))
        assertEquals(day.dawn, wide.start)
        assertEquals(day.nightfall, wide.end)
        val twelve = dayOnah(plain.copy(twelveHours = Kept.KEPT))
        assertEquals(12.hours, twelve.end - twelve.start, "a winter day onah widened to twelve hours")
        assertTrue(twelve.start < day.sunrise && twelve.end > day.sunset)
        // From dawn to nightfall it is already longer than twelve hours.
        val both = dayOnah(plain.copy(edges = OnahEdges.DAWN_AND_NIGHTFALL, twelveHours = Kept.KEPT))
        assertEquals(wide.start to wide.end, both.start to both.end)
    }
}
