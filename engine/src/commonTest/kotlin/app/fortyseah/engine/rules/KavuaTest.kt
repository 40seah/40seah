package app.fortyseah.engine.rules

import app.fortyseah.testing.History
import app.fortyseah.testing.askedEachTime
import app.fortyseah.testing.at
import app.fortyseah.testing.byDay
import app.fortyseah.testing.customVestos
import app.fortyseah.testing.findings
import app.fortyseah.testing.hebrewDay
import app.fortyseah.testing.key
import app.fortyseah.testing.kinds
import app.fortyseah.testing.onah
import app.fortyseah.testing.slotsKeptFor
import app.fortyseah.testing.tenthsFromShevat
import app.fortyseah.testing.uprootedByPasses
import app.fortyseah.testing.vestSlots
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.plusDays
import app.fortyseah.zmanim.plusHebrewMonths
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewMonth
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** Every kind of vest kavua: when it is set, lechumra or in full, what it gives way to and what ends it. */
class KavuaTest {
    /** A period by day on [date], and its hefsek so many days [later]. */
    private fun History.periodWithHefsek(
        date: LocalDate,
        later: Int = 4,
    ) {
        sighting("${date}T10:00")
        hefsek("${date.plusDays(later)}T16:00")
    }

    /** The morning after [date], when a period on it is known. */
    private fun morningAfter(date: LocalDate) = "${date.plusDays(1)}T10:00"

    /** Four sightings 28 days apart (three equal intervals), all by day: a haflagah of 28 set on 25 March. */
    private fun every28Days() =
        History().apply {
            sightings("10:00", "2027-01-03", "2027-01-30", "2027-02-26", "2027-03-25")
        }

    private val firstSunday = LocalDate(2027, 1, 3)

    /** Sundays four weeks apart, four or as many as [times]: intervals of 29 days, both days counted. */
    private fun everyFourWeeks(times: Int = 4) = byDay(List(times) { firstSunday.plusDays(it * 28) })

    /** The Chassidish preset, where a pass counts with no bedikah. */
    private val passes = Presets.of(PresetId.CHASSIDISH).uprootedByPasses()

    /** The vest kavuas by the entries at [time], those set aside too. */
    private fun History.kavuahsAt(
        time: String,
        settings: HalachicSettings,
    ): List<Kavua> = timeline(time.take(10), time.take(10), settings).kavuahs

    /** The patterns of the vest kavuas in effect at [time], by kind, each with whether it is kept only lechumra. */
    private fun History.standing(
        time: String,
        settings: HalachicSettings = Presets.of(PresetId.CHASSIDISH),
    ): Map<KavuaKind, Boolean> =
        kavuahsAt(time, settings)
            .filterNot { it.uprootedBy(at(time)) }
            .associate { it.pattern.kind to it.pattern.lechumra }

    private fun Kavua.uprootedBy(now: Instant): Boolean = uprootedFrom.let { it != null && it <= now }

    @Test
    fun aFixedIntervalIsAVestKavuaFromItsFourthPeriodAndAloneIsKept() {
        val t = every28Days().timeline("2027-04-01", "2027-04-30")
        // Its dates step back three days twice, from 22 Shevat, but only because the interval is fixed.
        assertEquals(listOf(KavuaKind.HAFLAGAH to false), t.kavuahs.map { it.pattern.kind to it.pattern.lechumra })
        assertEquals(listOf("sighting-1", "sighting-2", "sighting-3", "sighting-4"), t.kavuahs[0].pattern.sightingIds)
        // Onah beinonis is not kept with it (Code of Jewish Family Purity, p. 79).
        assertEquals(listOf("day of 2027-04-21"), t.vestSlots())
        assertEquals(listOf("kavua-haflagah28"), t.kinds("day of 2027-04-21"))
    }

    private val notKept = customVestos { it.copy(vestKavua = VestKavua.KAVUA_NOT_KEPT) }

    /** An interval, a weekday, an interval that steps and a date, each a vest kavua where one is kept. */
    private fun ofEachKind() =
        listOf(every28Days(), everyFourWeeks(times = 3), byDay(longerIntervals), onThe10th(0, 1, 2))

    private fun History.onahs(settings: HalachicSettings) = timeline("2027-01-01", "2027-08-01", settings).onahs

    @Test
    fun withNoVestKavuaKeptEachPeriodKeepsOnlyItsOwnVestos() {
        val kept = Presets.custom()
        ofEachKind().forEach { h ->
            val countingNone = History().apply { entries += h.entries.map { it.copy(countsForKavua = false) } }
            assertEquals(countingNone.onahs(kept), h.onahs(notKept))
            assertNotEquals(h.onahs(kept), h.onahs(notKept))
        }
    }

    @Test
    fun withNoVestKavuaKeptTheOtherRulesOfOneDoNothing() =
        SettingsCodec.rules.filter { it.group == RuleGroup.KAVUA && it.key != "vestos.vest-kavua" }.forEach { rule ->
            for (option in rule.options) {
                val changed = rule.with(notKept, option)
                ofEachKind().forEach { assertEquals(it.onahs(notKept), it.onahs(changed), "${rule.key} $option") }
            }
        }

    @Test
    fun withNoVestKavuaKeptBloodFoundOnBedikosSetsNoneEither() {
        val base = PresetId.MORDECHAI_ELIYAHU

        fun checks(settings: HalachicSettings) =
            findings(tenthsFromShevat(3)).timeline("2027-01-01", "2027-08-01", settings).checks
        assertTrue(checks(Presets.custom(base)).isNotEmpty())
        assertEquals(emptyList(), checks(customVestos(base) { it.copy(vestKavua = VestKavua.KAVUA_NOT_KEPT) }))
    }

    @Test
    fun everyMinhagKeepsAVestKavuaAsTheRulesNameSays() =
        PresetId.bases.forEach { assertEquals(VestKavua.KAVUA_KEPT, Presets.of(it).vestos.vestKavua, it.key) }

    @Test
    fun threePeriodsOnOneWeekdayAreAVestKavuaAndAFourthMakesItTheIntervalAlone() {
        // BB 30:1 to 30:2; SSH 189:6:2 to 3; SA 189:6 with Avnei Shoham p. רמה and Minchas Shaul p. שלג; DT p. עד.
        (PresetId.bases - PresetId.CHABAD).map(Presets::of).forEach { settings ->
            val key = settings.preset.key
            val h = everyFourWeeks(times = 3)
            val set = h.timeline("2027-03-01", "2027-03-31", settings)
            val weekday = set.kavuahs.single().pattern
            assertEquals(4 to false, weekday.value to weekday.lechumra, key)
            assertEquals(listOf("kavua-weekday"), set.kinds("day of 2027-03-28"), key)
            // Its onah is before day 30, which only General Ashkenazi keeps then (SSH 189:1:3).
            val beinonis = settings.vestos.besideKavua == BesideKavua.STRAY_AND_BEINONIS_KEPT
            assertEquals(beinonis, "beinonis30" in set.kinds("day of 2027-03-29"), key)
            h.sighting("2027-03-28T10:00")
            val fourth = h.timeline("2027-03-28", "2027-04-30", settings)
            assertEquals(listOf("kavua-haflagah29"), fourth.kinds("day of 2027-04-25"), key)
            assertEquals(mapOf(KavuaKind.HAFLAGAH to false), h.standing("2027-03-29T10:00", settings), key)
            // Nor is the weekday vest set again while the interval holds, after a period off it.
            h.sighting("2027-04-28T10:00")
            h.sightings("10:00", (5..7).map { firstSunday.plusDays(it * 28) })
            assertEquals(mapOf(KavuaKind.HAFLAGAH to false), h.standing("2027-07-20T10:00", settings), key)
        }
    }

    @Test
    fun aVestOfAnotherWeekdayIsAVestOfItsOwn() {
        // Three Sundays, and later three Tuesdays: both are kept, as the Sundays only passed unchecked.
        val h = everyFourWeeks(times = 3)
        h.sightings("10:00", "2027-03-23", "2027-04-20", "2027-05-18")
        val t = h.timeline("2027-06-01", "2027-06-30")
        assertTrue("kavua-weekday" in t.kinds("day of 2027-06-15") && "kavua-weekday" in t.kinds("day of 2027-06-20"))
    }

    @Test
    fun aWeekdayThatDriftsSetsNoWeekdayVest() {
        // 28 days counted both ends is 27 apart, so the weekday moves each time.
        val drifting = every28Days().timeline("2027-04-01", "2027-04-30")
        assertTrue(drifting.kavuahs.none { it.pattern.kind == KavuaKind.DAY_OF_WEEK }, "${drifting.kavuahs}")
    }

    /** Synthetic: as many Sundays four weeks apart as [days], each with its hefsek so many days later. */
    private fun sundaysWithAHefsekAfter(vararg days: Int) =
        History().apply {
            days.forEachIndexed { i, later -> periodWithHefsek(firstSunday.plusDays(i * 28), later) }
        }

    @Test
    fun forChabadThreePeriodsOnOneWeekdayAreKeptLechumraUntilTheFourth() {
        // TK 24:77: only lechumra, so the onah beinonis and the haflagah stay beside it, with nothing to ask.
        val chabad = Presets.of(PresetId.CHABAD)
        val three = sundaysWithAHefsekAfter(5, 5, 5).timeline("2027-03-05", "2027-03-31", chabad)
        val weekday = three.kavuahs.single()
        assertEquals(KavuaKind.DAY_OF_WEEK to 4, weekday.pattern.kind to weekday.pattern.value)
        assertTrue(weekday.pattern.lechumra)
        assertTrue("kavua-weekday" in three.kinds("day of 2027-03-28"))
        assertTrue("beinonis30" in three.kinds("day of 2027-03-29"))
        assertEquals(emptyList(), three.ravQuestions())
        // TK 24:78: from the fourth the interval alone, counted by the onahs from the end of the flow.
        val fourth = sundaysWithAHefsekAfter(5, 5, 5, 5)
        assertEquals(mapOf(KavuaKind.HAFLAGAH to false), fourth.standing("2027-03-29T10:00", chabad))
        assertEquals(
            listOf("kavua-haflagah46-onahs"),
            fourth.timeline("2027-03-28", "2027-04-30", chabad).kinds("day of 2027-04-25"),
        )
        // Four whose flows were not of one length: no interval in onahs, and the weekday vest is set in full. The last three,
        // 23 Shevat, 21 Adar I and 19 Adar II, step too.
        val uneven = sundaysWithAHefsekAfter(5, 7, 5, 5)
        val both = mapOf(KavuaKind.DAY_OF_WEEK to false, KavuaKind.DILUG_YOM_HACHODESH to true)
        assertEquals(both, uneven.standing("2027-03-30T10:00", chabad))
        assertEquals(
            listOf("kavua-weekday"),
            uneven.timeline("2027-03-28", "2027-04-30", chabad).kinds("day of 2027-04-25"),
        )
    }

    @Test
    fun forChabadTheWeekdayVestIsKeptAgainBesideTheIntervalOnceAPeriodComesOnTheWeekdayAlone() {
        // "תחשוש מספק הן לווסת ההפלגה והן לווסת הסירוג" (TK 24:79, p. תרמב). The fourth flow was two days longer, so the
        // fifth Sunday, 25 April, was not onah 46 from it.
        val chabad = Presets.of(PresetId.CHABAD)
        val h = sundaysWithAHefsekAfter(5, 5, 5, 7, 6)
        val t = h.timeline("2027-05-01", "2027-05-31", chabad)
        val weekday = t.kavuahs.single { it.pattern.kind == KavuaKind.DAY_OF_WEEK }
        assertTrue(weekday.pattern.lechumra && !weekday.uprootedBy(h.at("2027-05-23T10:00")))
        // From then three passes set it aside, as any other.
        assertTrue(weekday.uprootedBy(h.at("2027-07-19T10:00")))
        assertTrue("kavua-weekday" in t.kinds("day of 2027-05-23"), "${t.vestSlots()}")
        assertTrue("kavua-haflagah46-onahs" in t.kinds("day of 2027-05-24"), "${t.vestSlots()}")
        // Between the two it was not kept, nor after a period on both of them, or on neither.
        val before = sundaysWithAHefsekAfter(5, 5, 5, 7).timeline("2027-04-10", "2027-04-30", chabad)
        assertTrue("kavua-weekday" !in before.kinds("day of 2027-04-25"))
        val onBoth = sundaysWithAHefsekAfter(5, 5, 5, 5, 6).timeline("2027-05-01", "2027-05-31", chabad)
        assertEquals(emptyList(), onBoth.kinds("day of 2027-05-23"))
        val onNeither = sundaysWithAHefsekAfter(5, 5, 5, 5).apply { sighting("2027-04-28T10:00") }
        assertTrue(
            "kavua-weekday" !in onNeither.timeline("2027-05-01", "2027-05-31", chabad).kinds("day of 2027-05-23"),
        )
    }

    @Test
    fun aWeekdayVestInFullIsNotKeptAgainBesideTheInterval() {
        // "ואין לה שוב וסת השבוע" (BB 30:2): even after a period on the weekday that one between left off the interval.
        val h = sundaysWithAHefsekAfter(5, 5, 5, 5)
        h.mikvah("2027-04-09T22:00")
        h.periodWithHefsek(LocalDate(2027, 4, 11))
        h.mikvah("2027-04-22T22:00")
        h.sighting("2027-04-25T10:00")
        val t = h.timeline("2027-05-01", "2027-05-31")
        assertEquals(mapOf(KavuaKind.HAFLAGAH to false), h.standing("2027-05-23T10:00"))
        assertTrue("kavua-weekday" !in t.kinds("day of 2027-05-23"))
    }

    @Test
    fun byTheOptionOfFourThreePeriodsOnOneWeekdaySetNothingAndFourTheIntervalAlone() {
        val four = customVestos { it.copy(weekdayVest = WeekdayVest.FOUR_PERIODS) }
        assertEquals(emptyMap(), everyFourWeeks(times = 3).standing("2027-03-01T10:00", four))
        assertEquals(mapOf(KavuaKind.HAFLAGAH to false), everyFourWeeks().standing("2027-03-29T10:00", four))
    }

    /** Four dates a haflagah of 28 days apart. */
    private val fourWeeksApart =
        listOf(LocalDate(2027, 1, 3), LocalDate(2027, 1, 30), LocalDate(2027, 2, 26), LocalDate(2027, 3, 25))

    @Test
    fun aFullVestKavuaFromFindingsIsFollowedByPeriodsLikeAnyOther() {
        // Synthetic: findings 28 days apart set a haflagah in full (TH 1, 8:37); three periods off it uproot it.
        val settings =
            customVestos(PresetId.OVADIA_YOSEF) {
                it.copy(kavuaUprooting = KavuaUprooting.BY_ITSELF)
            }

        val h = findings(fourWeeksApart)
        val set = h.timeline(settings, LocalDate(2027, 4, 1), LocalDate(2027, 4, 30)).kavuahs.single()
        assertTrue(set.pattern.fromFindings && !set.pattern.lechumra)
        listOf("2027-04-29", "2027-06-01", "2027-07-05").forEach { h.sighting("${it}T10:00") }
        assertTrue(h.isSetAsideBy("2027-07-05T10:00", settings), "uprooted by three periods off it")
        // A flow the day after a finding is that finding's period: the interval still counts from the finding.
        // So too weeks into a wait that a stain began (ADR 0129).
        for (before in listOf<History.() -> Unit>({}, { spotting("2027-04-04T10:00", ShailahOutcome.NIDDAH) })) {
            val flow =
                findings(fourWeeksApart).apply {
                    before()
                    bloodOnBedikah("2027-04-21T10:00")
                    sighting("2027-04-22T10:00")
                }
            assertEquals(
                listOf("kavua-haflagah28"),
                flow.timeline(settings, LocalDate(2027, 5, 18), LocalDate(2027, 5, 18)).kinds("day of 2027-05-18"),
            )
        }
    }

    @Test
    fun aWeekdayVestKeptLechumraTooGivesWayToTheIntervalItsFourthPeriodSets() {
        // A fourth Sunday sets the haflagah of 29; after a period off it they part, and only the haflagah is kept.
        val h = everyFourWeeks().apply { sighting("2027-04-28T10:00") }
        val asked = askedEachTime(RavQuestion.WEEKDAY_VEST)
        val t = h.timeline("2027-04-28", "2027-05-31", asked)
        assertTrue(
            t.kavuahs
                .single { it.pattern.kind == KavuaKind.DAY_OF_WEEK }
                .pattern.lechumra,
        )
        assertEquals(mapOf(KavuaKind.HAFLAGAH to false), h.standing("2027-04-28T10:00", asked))
        assertEquals(emptyList(), t.kinds("day of 2027-05-23"))
        assertEquals(listOf("kavua-haflagah29"), t.kinds("day of 2027-05-26"))
    }

    @Test
    fun withinThe24MonthsAWeekdayVestStaysBesideTheIntervalItsFourthPeriodSets() {
        // Both are kept only lechumra then (BB 22 s.k. יב), so neither gives way to the other, nor the dates that step.
        val h = everyFourWeeks().apply { add(EntryType.BIRTH, "2026-11-01T10:00") }
        val kinds = listOf(KavuaKind.DAY_OF_WEEK, KavuaKind.HAFLAGAH, KavuaKind.DILUG_YOM_HACHODESH)
        assertEquals(kinds.associateWith { true }, h.standing("2027-04-01T10:00"))
    }

    @Test
    fun bloodOnABedikahThreeTimesOnOneDateSetsAVestKavuaInFull() {
        // Synthetic: blood on a bedikah on 10 Shevat, 10 Adar I and 10 Adar II 5787 (BB 10:7, "כמו בראיה גמורה").
        val h = findings(tenthsFromShevat(3))
        val fourth = tenthsFromShevat(4).last()
        val t = h.timeline("$fourth", "$fourth")
        assertEquals(listOf("kavua-hachodesh10"), t.kinds("day of $fourth"))
        assertFalse(
            t.kavuahs
                .single()
                .pattern.lechumra,
        )
        // By the stricter option it is kept lechumra, cancelling nothing.
        val lechumra = customVestos { it.copy(findingsSetAVest = FindingsSetAVest.LECHUMRA) }
        val stricter = h.timeline(lechumra, fourth, fourth).kavuahs.single()
        assertEquals(RavQuestion.FINDINGS_SET_A_VEST, stricter.pattern.lechumraBy)
        val noVest = customVestos { it.copy(findingsSetAVest = FindingsSetAVest.NO_VEST) }
        assertTrue(h.timeline(noVest, fourth, fourth).kinds("day of $fourth").isEmpty())
    }

    /** Synthetic: five days, each two days longer after the last than the one before: intervals of 25, 27, 29 and 31. */
    private val longerIntervals =
        listOf("2027-01-03", "2027-01-27", "2027-02-22", "2027-03-22", "2027-04-21").map(LocalDate::parse)

    /** Periods by day on the first [times] of them. */
    private fun longerEachTime(times: Int) = byDay(longerIntervals.take(times))

    @Test
    fun anIntervalThatStepsIsKeptLechumraFromTheFourthPeriodAndIsAVestKavuaFromTheFifth() {
        // SSH 189:5:1, p. שצד; BB 29:1 n. ד; TK 24:86 to 87; DT pp. עו to עז.
        PresetId.bases.map(Presets::of).forEach { settings ->
            val key = settings.preset.key
            assertEquals(emptyMap(), longerEachTime(3).standing("2027-02-23T10:00", settings), key)
            // For Chabad the interval is of onahs from the hefsek, which these periods have none of.
            if (settings.preset == PresetId.CHABAD) return@forEach
            val fourth = longerEachTime(4).timeline("2027-04-01", "2027-04-30", settings)
            val dilug = fourth.kavuahs.single().pattern
            assertEquals(listOf(25, 2, true), listOf(dilug.value, dilug.step, dilug.lechumra), key)
            // The next step, 31 days, beside the vestos of any period.
            assertTrue("kavua-dilug-haflagah" in fourth.kinds("day of 2027-04-21"), key)
            assertTrue("haflagah29" in fourth.kinds("day of 2027-04-19"), key)
            assertNull(dilug.lechumraBy, key)
            val fifth = longerEachTime(5)
            assertEquals(mapOf(KavuaKind.DILUG_HAFLAGAH to false), fifth.standing("2027-04-22T10:00", settings), key)
            val next = fifth.timeline("2027-04-22", "2027-05-31", settings)
            assertEquals(listOf("day of 2027-05-23"), next.vestSlots(), key)
        }
    }

    @Test
    fun anIntervalThatStepsDownToNothingIsOver() {
        // 41, 31 and 21 days: 11 is next, and then 1, the day of the period itself. 43, 29 and 15 days: that at once. She
        // saw after 28 days from there on.
        for ((steps, daysLater) in listOf(listOf(41, 31, 21) to listOf(10), listOf(43, 29, 15) to emptyList())) {
            val dates =
                (steps + List(3) { 28 }).runningFold(LocalDate(2027, 1, 3)) { date, days -> date.plusDays(days - 1) }
            val h = byDay(dates)
            val t = h.timeline("${dates[3]}", "${dates.last().plusDays(60)}")
            val step = t.kavuahs.single { it.pattern.kind == KavuaKind.DILUG_HAFLAGAH }
            val kept = t.onahs.filter { onah -> onah.reasons.any { it is Reason.Kavua && it.pattern == step.pattern } }
            assertEquals(daysLater.map { dates[3].plusDays(it) }, kept.map { it.slot.dayDate }, "$steps")
            assertTrue(step.uprootedBy(h.at(morningAfter(dates[4]))), "$steps")
        }
    }

    @Test
    fun forChabadAnIntervalThatStepsDownToTheFirstOnahAfterTheHefsekIsKeptThen() {
        // By night, 35, 25 and 15 days apart, each with its hefsek on the fifth day: 61, 41 and 21 onahs, so 1 is next.
        val dates = listOf(35, 25, 15).runningFold(LocalDate(2027, 1, 3)) { date, days -> date.plusDays(days) }
        val h =
            History().apply {
                dates.forEach {
                    sighting("${it}T20:00")
                    hefsek("${it.plusDays(5)}T16:00")
                }
            }
        val t = h.timeline("${dates.last()}", "${dates.last().plusDays(20)}", Presets.of(PresetId.CHABAD))
        val kept = t.onahs.filter { onah -> onah.reasons.any { it is Reason.Kavua } }
        assertEquals(listOf(OnahSlot(dates.last().plusDays(6), Onah.NIGHT)), kept.map { it.slot })
    }

    @Test
    fun forChabadAnIntervalOfOnahsThatStepsIsKeptLechumraAndThenInFull() {
        val chabad = Presets.of(PresetId.CHABAD)

        fun steps(times: Int) = History().apply { longerIntervals.take(times).forEach { periodWithHefsek(it) } }
        assertEquals(mapOf(KavuaKind.DILUG_HAFLAGAH to true), steps(4).standing("2027-03-23T10:00", chabad))
        assertEquals(mapOf(KavuaKind.DILUG_HAFLAGAH to false), steps(5).standing("2027-04-22T10:00", chabad))
    }

    @Test
    fun anIntervalThatStepsGoesOnPastOneMissedAndWaitsAfterASoonerPeriod() {
        // 25, 27, 29 and 31 days, so 33 is next. It passed and she saw on the 40th: "חוששת היא להפלגת 25 שהוא דילוגה הבא",
        // here 35 (TK 24:92, p. תרנ). Sooner, on the 20th, "עדיין לא עקרה", and it is still 33 (24:93).
        val h = longerEachTime(5)
        val later = LocalDate(2027, 5, 30)
        val past = byDay(longerIntervals + later).timeline("$later", "${later.plusDays(60)}")
        assertTrue("kavua-dilug-haflagah" in past.kinds("day of ${later.plusDays(34)}"), "${past.vestSlots()}")
        assertTrue("kavua-dilug-haflagah" !in past.kinds("day of ${later.plusDays(32)}"), "${past.vestSlots()}")
        val sooner = LocalDate(2027, 5, 10)
        val waits = h.apply { sighting("${sooner}T10:00") }.timeline("$sooner", "${sooner.plusDays(60)}")
        assertTrue("kavua-dilug-haflagah" in waits.kinds("day of ${sooner.plusDays(32)}"), "${waits.vestSlots()}")
    }

    /** Synthetic: [times] periods by day from 5 Teves 5787 on, each [step] days later in its month than the last. */
    private fun steppingDates(
        times: Int,
        step: Int = 1,
        first: Int = 5,
    ): List<LocalDate> =
        hebrewDay(first, LocalDate(2026, 12, 1)).let { d ->
            List(times) { d.plusHebrewMonths(it).plusDays(it * step) }
        }

    @Test
    fun aDateThatStepsIsKeptLechumraFromTheThirdPeriodAndIsAVestKavuaFromTheFourth() {
        // SA 189:7 with Shach 18 to 19; SSH 189:7:1 to 2; BB 29:1; TK 24:84, 24:87; DT p. עה. Backwards too: BB 29:3.
        for (preset in PresetId.bases) {
            for ((first, step) in listOf(5 to 1, 20 to -1)) {
                val settings = Presets.of(preset)
                val name = "${preset.key} from the ${first}th by $step"
                val dates = steppingDates(5, step, first)

                fun kept(times: Int) =
                    byDay(dates.take(times))
                        .timeline("${dates[times]}", "${dates[times]}", settings)
                        .kinds("day of ${dates[times]}")

                fun standing(times: Int) = byDay(dates.take(times)).standing(morningAfter(dates[times - 1]), settings)
                assertEquals(emptyMap(), standing(2), name)
                assertEquals(mapOf(KavuaKind.DILUG_YOM_HACHODESH to true), standing(3), name)
                assertTrue("kavua-dilug-hachodesh" in kept(3), name)
                assertEquals(mapOf(KavuaKind.DILUG_YOM_HACHODESH to false), standing(4), name)
                assertEquals(listOf("kavua-dilug-hachodesh"), kept(4), name)
            }
        }
    }

    @Test
    fun aStepKeptLechumraLeavesTheVestosOfEveryPeriodBesideIt() {
        // "וחוששת גם לשאר וסתות" (BB 29 n. ג; TK 24:87).
        val dates = steppingDates(3)
        val h = byDay(dates)
        val sameDate = dates.last().plusHebrewMonths(1)
        val t = h.timeline("${dates.last().plusDays(1)}", "${sameDate.plusDays(2)}")
        assertTrue("hachodesh" in t.kinds("day of $sameDate"))
        assertTrue(t.slotsKeptFor("beinonis30").isNotEmpty())
    }

    @Test
    fun aPeriodOnTheDayOfHerVestKavuaIsNoneOfTheThreeThatStep() {
        // The 15th three times is a vest kavua, so the 16th and the 17th after it are only two; with the 18th they are three,
        // and set it in full at once (SA 189:7; Shach 189:24; TK 24:89).
        for (preset in PresetId.bases) {
            val settings = Presets.of(preset)
            val h = onThe15th().apply { sightings("10:00", "2027-09-18", "2027-10-18") }
            assertEquals(
                mapOf(KavuaKind.YOM_HACHODESH to false),
                h.standing("2027-10-19T10:00", settings),
                preset.key,
            )
            h.sighting("2027-11-18T10:00")
            assertEquals(false, h.standing("2027-11-19T10:00", settings)[KavuaKind.DILUG_YOM_HACHODESH], preset.key)
        }
    }

    @Test
    fun anIntervalOnHerVestKavuaIsNoneOfTheThreeThatStep() {
        // 28 days three times are a vest kavua, and once more; then 30 and 32 are only two. With 34 they are three.
        val h = every28Days().apply { sightings("10:00", "2027-04-21", "2027-05-20", "2027-06-20") }
        assertEquals(mapOf(KavuaKind.HAFLAGAH to false), h.standing("2027-06-21T10:00"))
        h.sighting("2027-07-23T10:00")
        assertEquals(false, h.standing("2027-07-24T10:00")[KavuaKind.DILUG_HAFLAGAH])
    }

    @Test
    fun aStepOnlyPartlyOnAFixedIntervalIsStillAVest() {
        // 25 Adar I, 22 Adar II, 20 Nissan and 17 Iyar are 28 days apart. 14 Sivan and 11 Tammuz go on three days back
        // from 20 Nissan: 27 days, and 28 again.
        val h = byDay(LocalDate(2027, 3, 4), LocalDate(2027, 3, 31), LocalDate(2027, 4, 27), LocalDate(2027, 5, 24))
        h.sighting("2027-06-19T10:00")
        assertEquals(true, h.standing("2027-06-20T10:00")[KavuaKind.DILUG_YOM_HACHODESH])
        h.sighting("2027-07-16T10:00")
        assertEquals(false, h.standing("2027-07-17T10:00")[KavuaKind.DILUG_YOM_HACHODESH])
    }

    @Test
    fun thePeriodsThatOnlyLedToAWeekdayVestCanStepToo() {
        // Sundays on 19 Adar II, 18 Nissan and 16 Iyar set a weekday vest on the last, so 18 Nissan is none on it, and
        // begins 18, 16 and 14: the third is what belongs to the vest (TK 24:89).
        val h = byDay(LocalDate(2027, 3, 28), LocalDate(2027, 4, 25), LocalDate(2027, 5, 23), LocalDate(2027, 6, 19))
        val both = mapOf(KavuaKind.DAY_OF_WEEK to false, KavuaKind.DILUG_YOM_HACHODESH to true)
        assertEquals(both, h.standing("2027-06-20T10:00"))
    }

    @Test
    fun aPeriodOnAVestThatGaveWayCanBeTheFirstOfAStep() {
        // Four Sundays: the interval alone. Later 16 Iyar is such a Sunday too, off the interval, with 17 Sivan and 18
        // Tammuz after it.
        val h = everyFourWeeks().apply { sightings("10:00", "2027-04-21", "2027-05-23", "2027-06-22", "2027-07-23") }
        val both = mapOf(KavuaKind.HAFLAGAH to false, KavuaKind.DILUG_YOM_HACHODESH to true)
        assertEquals(both, h.standing("2027-07-24T10:00"))
    }

    @Test
    fun aStepThatGoesOnAlongTheSameDatesIsOneVest() {
        // 5 Teves, 6 Shevat and 7 Adar I, none on 8 Adar II, and then 9 Nissan on: one more on the step sets it in full.
        val dates = steppingDates(8)
        val h = byDay(dates.take(3) + dates.subList(4, 7))
        val t = h.timeline("${dates[7]}", "${dates[7]}")
        assertEquals(1, t.kinds("day of ${dates[7]}").count { it == "kavua-dilug-hachodesh" })
        assertEquals(1, t.kavuahs.count { it.pattern.kind == KavuaKind.DILUG_YOM_HACHODESH }, "${t.kavuahs}")
        h.sighting("${dates[7]}T10:00")
        assertEquals(mapOf(KavuaKind.DILUG_YOM_HACHODESH to false), h.standing(morningAfter(dates[7])))
    }

    @Test
    fun aStepKeptLechumraStaysUntilItsDaysPassThreeTimesWithABedikah() {
        // "וסת שנקבע לחומרא" is uprooted as one in full is (BB 10:9, p. קג; SSH 189:4:3; TK 24:87).
        val dates = steppingDates(7)
        val h = byDay(dates.take(3))
        val later = morningAfter(dates[6])
        h.bedikah(later)
        assertEquals(mapOf(KavuaKind.DILUG_YOM_HACHODESH to true), h.standing(later))
        dates.subList(3, 6).forEach { h.bedikah("${it}T12:00") }
        assertEquals(emptyMap(), h.standing(later))
    }

    @Test
    fun aVestSetAsideComesBackAfterOnePeriodUnlessAnotherWasSetInFullSince() {
        // Of 20 days, missed three times by the periods that set the other, then seen on once more.
        fun standsAfter(other: List<LocalDate>): Boolean {
            val h = every20Days().apply { sightings("10:00", other + other.last().plusDays(19)) }
            return KavuaKind.HAFLAGAH in h.standing("${other.last().plusDays(20)}T10:00", passes)
        }
        val april = LocalDate(2027, 4, 1)
        val steps = steppingDates(4, first = 24).map { it.plusHebrewMonths(4) }
        assertFalse(standsAfter(List(3) { april.plusDays(it * 28) }), "a weekday vest")
        assertFalse(standsAfter(listOf(4, 6, 8).map(::tenth)), "a date of every second month")
        assertFalse(standsAfter(steps), "a date that steps")
        // One kept only lechumra leaves it as it is.
        assertTrue(standsAfter(steps.take(3)), "a date that steps, from three")
    }

    @Test
    fun aPatternThatIsNoVestOfItsOwnKeepsNoOtherSetAside() {
        // The 10th of Iyar, Sivan and Tammuz are a vest of that date, and then 20 days from Tammuz to Elul. The 10th of
        // Cheshvan, Teves and Adar are no vest of every second month, as the first of them is on the date's.
        val h = onThe10th(5, 6, 7)
        h.sightings("10:00", "2027-08-01", "2027-08-20", "2027-09-08", "2027-09-27")
        h.sightings("10:00", listOf(11, 13, 15).map(::tenth))
        // Each day 20 passed with a bedikah and no period, and then she sees on it.
        listOf("2027-10-16", "2027-11-29", "2028-01-28").forEach { h.bedikah("${it}T12:00") }
        val interval = KavuaKind.HAFLAGAH
        assertTrue(interval !in h.standing("2028-03-10T10:00"))
        h.sighting("${tenth(15).plusDays(19)}T10:00")
        assertEquals(false, h.standing(morningAfter(tenth(15).plusDays(19)))[interval])
    }

    @Test
    fun datesThatStepOnlyBecauseTheIntervalIsFixedSetNoVestBesideIt() {
        // Every 28 days from 7 December: 22 Shevat, 19 Adar I and 16 Adar II, of which the last came once it was a vest kavua.
        val fixed = every28Days().apply { sighting("2026-12-07T10:00") }
        assertEquals(mapOf(KavuaKind.HAFLAGAH to false), fixed.standing("2027-03-26T10:00"))
        // From 30 January they are the first three, a step kept lechumra until the fourth shows that it is the interval.
        val h = byDay(LocalDate(2027, 1, 30), LocalDate(2027, 2, 26), LocalDate(2027, 3, 25))
        assertEquals(mapOf(KavuaKind.DILUG_YOM_HACHODESH to true), h.standing("2027-03-26T10:00"))
        h.sighting("2027-04-21T10:00")
        assertEquals(mapOf(KavuaKind.HAFLAGAH to false), h.standing("2027-04-22T10:00"))
    }

    /** The 10th of the month so many after Teves 5787. */
    private fun tenth(month: Int) = hebrewDay(5787, HebrewMonth.TEVES, 10).plusHebrewMonths(month)

    /** Periods by day on the [tenth] of each of [months]. */
    private fun onThe10th(vararg months: Int) = byDay(months.map(::tenth))

    @Test
    fun aDateEverySecondMonthIsAVestKavuaFromThreePeriods() {
        // SA 189:9 and 12, "לדברי הכל" (Shach 189:22); BB 29:6; SSH 189:12:1; DT p. עח.
        (PresetId.bases - PresetId.CHABAD).map(Presets::of).forEach { settings ->
            val key = settings.preset.key
            assertEquals(emptyMap(), onThe10th(0, 2).standing(morningAfter(tenth(2)), settings), key)
            val h = onThe10th(0, 2, 4)
            assertEquals(
                mapOf(KavuaKind.SIRUG to false),
                h.standing(morningAfter(tenth(4)), settings),
                key,
            )
            val t = h.timeline("${tenth(5)}", "${tenth(6)}", settings)
            assertEquals(listOf("day of ${tenth(6)}"), t.vestSlots(), key)
            assertEquals(listOf("kavua-sirug"), t.kinds("day of ${tenth(6)}"), key)
        }
    }

    @Test
    fun aDateOfTheOtherMonthsIsAVestOfItsOwn() {
        // The 10th of Teves, Adar I and Nissan, and then of Tammuz, Elul and Cheshvan.
        val h = onThe10th(0, 2, 4, 7, 9, 11)
        val t = h.timeline(morningAfter(tenth(11)).take(10), "${tenth(13)}")
        assertTrue("kavua-sirug" in t.kinds("day of ${tenth(12)}"), "${t.vestSlots()}")
        assertTrue("kavua-sirug" in t.kinds("day of ${tenth(13)}"), "${t.vestSlots()}")
    }

    @Test
    fun forChabadADateEverySecondMonthIsKeptLechumraUntilTheFourthPeriod() {
        // "קבעה ווסת הסירוג רק לחומרא" (TK 24:77, pp. תרמ to תרמא).
        val chabad = Presets.of(PresetId.CHABAD)
        val three = onThe10th(0, 2, 4)
        assertEquals(mapOf(KavuaKind.SIRUG to true), three.standing(morningAfter(tenth(4)), chabad))
        // The next month's date is kept beside it, as after any period, and there is nothing to ask.
        val t = three.timeline("${tenth(5)}", "${tenth(6)}", chabad)
        assertTrue("hachodesh" in t.kinds("day of ${tenth(5)}") && "kavua-sirug" in t.kinds("day of ${tenth(6)}"))
        assertEquals(emptyList(), t.ravQuestions())
        val four = onThe10th(0, 2, 4, 6)
        assertEquals(mapOf(KavuaKind.SIRUG to false), four.standing(morningAfter(tenth(6)), chabad))
    }

    @Test
    fun aDateEverySecondMonthWhoseIntervalsWereEqualFourTimesIsThatIntervalAloneForChabad() {
        // TK 24:78 to 79, pp. תרמא to תרמב, for one kept only lechumra; one in full stays beside the interval.
        fun everySecondMonth(vararg months: Int) = History().apply { months.forEach { periodWithHefsek(tenth(it)) } }

        val chabad = Presets.of(PresetId.CHABAD)
        val interval = mapOf(KavuaKind.HAFLAGAH to false)
        // From 10 Nissan on, each two months have 59 days.
        val four = everySecondMonth(4, 6, 8, 10)
        val after = morningAfter(tenth(10))
        assertEquals(interval, four.standing(after, chabad))
        assertEquals(interval + (KavuaKind.SIRUG to false), four.standing(after))
        // Tishrei and Cheshvan 5788 have 60, so 10 Kislev is on the date alone, and both are kept from doubt.
        val fifth = everySecondMonth(4, 6, 8, 10, 12).standing(morningAfter(tenth(12)), chabad)
        assertEquals(interval + (KavuaKind.SIRUG to true), fifth)
    }

    @Test
    fun aDateEverySecondMonthGivesWayToTheSameDateEveryMonth() {
        // "נעקר בכך חשש הסירוג" (TK 24:80, from Chavos Daas 189 chidushim 17).
        val h = onThe10th(0, 2, 4, 5, 6)
        val monthly = mapOf(KavuaKind.YOM_HACHODESH to false)
        assertEquals(monthly, h.standing(morningAfter(tenth(6))))
        assertEquals(listOf("kavua-hachodesh10"), h.timeline("${tenth(6)}", "${tenth(7)}").kinds("day of ${tenth(7)}"))
    }

    @Test
    fun aPeriodOnTheDayOfHerVestKavuaIsNoneOfTheThreeOfEverySecondMonth() {
        // Iyar, Sivan and Tammuz are a vest kavua of every month, so Elul and Cheshvan after them are only two: "אין היא
        // מצטרפת כלל" (TK 24:81, from Shach 189:26). With Teves they are three.
        for (preset in PresetId.bases) {
            val settings = Presets.of(preset)
            val monthly = mapOf(KavuaKind.YOM_HACHODESH to false)
            val two = onThe10th(5, 6, 7, 9, 11)
            assertEquals(monthly, two.standing(morningAfter(tenth(11)), settings), preset.key)
            val three = onThe10th(5, 6, 7, 9, 11, 13).standing(morningAfter(tenth(13)), settings)
            assertEquals(monthly + (KavuaKind.SIRUG to false), three, preset.key)
        }
    }

    @Test
    fun aSightingThatDoesNotCountForKavuaIsLeftOutOfPatterns() {
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.sighting("2027-01-30T10:00")
        h.entries +=
            h.entries
                .last()
                .copy(id = "x")
                .let { it.copy(at = h.at("2027-02-26T10:00"), countsForKavua = false) }
        h.sighting("2027-03-25T10:00")
        assertTrue(h.timeline("2027-04-01", "2027-04-30").kavuahs.isEmpty())
    }

    @Test
    fun aSightingThatDoesNotCountForVestosStillBeginsNiddahButSetsNoVeses() {
        val h = History()
        h.sighting("2027-01-03T10:00", countsForVestos = false)
        val t = h.timeline("2027-01-03", "2027-02-28")
        assertEquals(PeriodKind.NIDDAH, t.periods.last().kind)
        assertTrue(t.onahs.isEmpty())
    }

    /** A kavua of 20 days: four sightings by day, each 20 days after the last, the last on 1 March 2027. */
    private fun every20Days() =
        History().apply {
            sightings("10:00", "2027-01-03", "2027-01-22", "2027-02-10", "2027-03-01")
        }

    @Test
    fun aMonthlyKavuaNeedsTheSameOnahEachTime() {
        // 15 Sivan, 15 Tammuz and 15 Av 5787 by day set a kavua; 15 Elul is next (Code of Jewish Family Purity, p. 67).
        val days = History().apply { sightings("10:00", "2027-06-20", "2027-07-20", "2027-08-18") }
        val t = days.timeline("2027-08-19", "2027-09-30")
        assertEquals(listOf(KavuaKind.YOM_HACHODESH), t.kavuahs.map { it.pattern.kind })
        assertEquals(listOf("kavua-hachodesh15"), t.kinds("day of 2027-09-17"))
        // With the second one at night (before sunrise), none is set.
        val mixed = History().apply { sighting("2027-06-20T10:00") }
        mixed.sighting("2027-07-20T03:00")
        mixed.sighting("2027-08-18T10:00")
        assertTrue(mixed.timeline("2027-08-19", "2027-09-30").kavuahs.isEmpty())
    }

    @Test
    fun anIntervalKavuaIsCountedInDaysAcrossMonthsOfEitherLength() {
        // 12 Nissan, 12 Iyar, 13 Sivan and 13 Tammuz 5787: 31 days each time, so the next is 14 Av, and no
        // kavua of a date (p. 79).
        val h = History().apply { sightings("10:00", "2027-04-19", "2027-05-19", "2027-06-18", "2027-07-18") }
        val t = h.timeline("2027-07-19", "2027-08-31")
        assertEquals(listOf(KavuaKind.HAFLAGAH to 31), t.kavuahs.map { it.pattern.kind to it.pattern.value })
        assertEquals(listOf("kavua-haflagah31"), t.kinds("day of 2027-08-17"))
    }

    @Test
    fun anIntervalKavuaNeedsTheFirstSightingInTheSameOnahToo() {
        // 28 days each time, by day, but the first at night: no kavua (SA 189:13).
        val h = History()
        h.sighting("2027-01-03T03:00")
        h.sightings("10:00", "2027-01-30", "2027-02-26", "2027-03-25")
        val t = h.timeline("2027-01-01", "2027-04-30")
        assertTrue(t.kavuahs.none { it.pattern.kind == KavuaKind.HAFLAGAH }, "${t.kavuahs}")
    }

    @Test
    fun equalIntervalsInMixedOnahsSetNoKavuaAndTheLatestIsKept() {
        // 28 days each time, the third before sunrise: no kavua, and only the latest interval (SA 189:13).
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.sighting("2027-01-30T10:00")
        h.sighting("2027-02-26T03:00")
        h.sighting("2027-03-25T10:00")
        val t = h.timeline("2027-01-01", "2027-04-30")
        assertTrue(t.kavuahs.isEmpty())
        assertEquals(listOf("haflagah28"), t.kinds("day of 2027-04-21"))
    }

    private val ashkenazi = Presets.of(PresetId.GENERAL_ASHKENAZI)

    /** Periods of 56 onahs, by night and by day in turn, both onahs counted: intervals of 29 and 28 days. */
    private fun every56Onahs(times: Int) =
        History().apply {
            listOf("2027-01-02T22:00", "2027-01-30T10:00", "2027-02-26T22:00", "2027-03-26T10:00")
                .take(times)
                .forEach(::sighting)
        }

    @Test
    fun threeEqualIntervalsInOnahsAreKeptLechumraForGeneralAshkenazi() {
        // Four periods: "דכשרואים שנקבע במספר עונות שוה הוי וסת לעונות לחומרא" (SSH 189:13 n. א, p. קיט).
        val t = every56Onahs(times = 4).timeline("2027-03-27", "2027-04-30", ashkenazi)
        val kavua = t.kavuahs.single()
        assertTrue(kavua.pattern.lechumra)
        assertTrue("kavua-equal-onahs" in t.kinds("night of 2027-04-22"))
        // Beside it, the vestos of every period, and nothing to ask.
        assertTrue("haflagah28" in t.kinds("day of 2027-04-22") && "beinonis30" in t.kinds("day of 2027-04-24"))
        assertTrue(t.flags.none { it.question != null }, "${t.flags}")
        // Never kept before it is set, nor for a minhag that counts days alone.
        val three = every56Onahs(times = 3).timeline("2027-02-28", "2027-04-15", ashkenazi)
        assertTrue(three.kavuahs.isEmpty())
        PresetId.bases.filter { PresetId.GENERAL_ASHKENAZI !in listOf(it, it.root) }.forEach {
            val theirs = every56Onahs(times = 4).timeline("2027-03-27", "2027-04-30", Presets.of(it))
            assertTrue(theirs.kavuahs.isEmpty(), it.key)
        }
    }

    @Test
    fun forChabadEqualIntervalsInOnahsSetAVestInFullThoughTheFirstPeriodWasInTheOtherOnah() {
        // "רק כאשר כל שלושת ההפלגות ... תהיינה באותו מספר עונות" (TK 24:47, p. תרכד), as SAH 189 s.k. 36: the first by
        // night, then three by day, each in onah 46 from the night after the hefsek.
        val h = History()
        h.sighting("2027-01-03T03:00")
        h.hefsek("2027-01-07T16:00")
        listOf("2027-01-30", "2027-02-26", "2027-03-25").forEach { h.periodWithHefsek(LocalDate.parse(it)) }
        val t = h.timeline("2027-03-30", "2027-04-30", Presets.of(PresetId.CHABAD))
        assertEquals(listOf(KavuaKind.HAFLAGAH to 46), t.kavuahs.map { it.pattern.kind to it.pattern.value })
        assertFalse(
            t.kavuahs
                .single()
                .pattern.lechumra,
        )
        assertTrue("kavua-haflagah46-onahs" in t.kinds("day of 2027-04-21"))
    }

    @Test
    fun equalIntervalsInOnahsAllByDayAreTheIntervalInDaysAlone() {
        val t = every28Days().timeline("2027-04-01", "2027-04-30", ashkenazi)
        assertEquals(listOf(KavuaKind.HAFLAGAH), t.kavuahs.map { it.pattern.kind })
    }

    @Test
    fun equalIntervalsInOnahsAreSetAsideByThreePassesAndComeBackAfterOnePeriodOnThem() {
        val passes = ashkenazi.uprootedByPasses()
        val h = every56Onahs(times = 4)
        h.sightings("10:00", "2027-04-28", "2027-06-02", "2027-07-03")
        val aside = h.timeline("2027-07-04", "2027-08-10", passes)
        assertTrue(aside.kavuahs.single().uprootedBy(h.at("2027-08-01T12:00")))
        assertEquals(emptyList(), aside.slotsKeptFor("kavua-equal-onahs"))
        // Onah 56 from 3 July by day is the night after 30 July; onah 56 from then is the day of 27 August.
        h.sighting("2027-07-30T22:00")
        val back = h.timeline("2027-07-31", "2027-08-31", passes)
        assertFalse(back.kavuahs.single().uprootedBy(h.at("2027-07-31T10:00")))
        assertTrue("kavua-equal-onahs" in back.kinds("day of 2027-08-27"))
    }

    @Test
    fun equalIntervalsInOnahsThatBeginAgainAreOneVest() {
        val h = every56Onahs(times = 4)
        h.sighting("2027-04-10T10:00")
        listOf("2027-05-07T22:00", "2027-06-04T10:00", "2027-07-01T22:00").forEach(h::sighting)
        val t = h.timeline("2027-07-02", "2027-08-10", ashkenazi)
        assertEquals(1, t.kavuahs.size, "${t.kavuahs}")
        assertTrue("kavua-equal-onahs" in t.kinds("day of 2027-07-29"))
    }

    @Test
    fun anEarlyPeriodIsNotAMiss() {
        // After the kavua of 20, a period 15 days on, then two of 25 days (p. 82).
        val h = every20Days()
        h.sightings("10:00", "2027-03-15")
        assertEquals(listOf("kavua-haflagah20"), h.timeline("2027-03-16", "2027-04-05").kinds("day of 2027-04-03"))
        h.sightings("10:00", "2027-04-08", "2027-05-02")
        val noon = h.at("2027-05-10T12:00")
        assertFalse(
            h
                .timeline("2027-05-03", "2027-05-31")
                .kavuahs
                .single()
                .uprootedBy(noon),
            "two misses so far: the early period is not one",
        )
    }

    @Test
    fun theThirdMissCountsWhenItsDayPassesAndOnahBeinonisIsKeptAgain() {
        // Two periods 30 days apart after the kavua of 20; the next onah of the kavua is 17 May (p. 74).
        val h = every20Days()
        h.sightings("10:00", "2027-03-30", "2027-04-28")
        val t = h.timeline("2027-04-29", "2027-06-30", passes)
        assertEquals(listOf("kavua-haflagah20"), t.kinds("day of 2027-05-17"))
        assertTrue("beinonis30" in t.kinds("day of 2027-05-27"), "day 30 of the current period, once it is set aside")
        val kavua = t.kavuahs.single()
        assertFalse(kavua.uprootedBy(h.at("2027-05-17T12:00")))
        assertTrue(kavua.uprootedBy(h.at("2027-05-18T12:00")))
    }

    /** The kavua of 20 missed three times (30, 30 and 32 days), then a period 20 days on (pp. 74 to 75). */
    private fun missedAndSeenAgain() =
        every20Days().apply { sightings("10:00", "2027-03-30", "2027-04-28", "2027-05-29", "2027-06-17") }

    @Test
    fun aKavuaSetAsideComesBackAfterOnePeriodOnIt() {
        val seenAgain = missedAndSeenAgain()
        val back = seenAgain.timeline("2027-06-18", "2027-07-31", passes)
        assertEquals(listOf("kavua-haflagah20"), back.kinds("day of 2027-07-06"))
        assertFalse(back.kavuahs.single().uprootedBy(seenAgain.at("2027-06-18T10:00")))
        // Three more off it before that change nothing.
        val h = every20Days()
        h.sightings("10:00", "2027-03-30", "2027-04-28", "2027-05-29", "2027-06-28", "2027-07-28", "2027-08-28")
        h.sighting("2027-09-16T10:00")
        assertEquals(
            listOf("kavua-haflagah20"),
            h.timeline("2027-10-01", "2027-10-31", passes).kinds("day of 2027-10-05"),
        )
    }

    @Test
    fun aKavuaCanBeSetAsideAndComeBackMoreThanOnce() {
        val h = missedAndSeenAgain()
        h.sightings("10:00", "2027-07-16", "2027-08-14", "2027-09-14", "2027-10-03") // and again
        val t = h.timeline("2027-10-04", "2027-10-31")
        assertEquals(listOf("kavua-haflagah20"), t.kinds("day of 2027-10-22"))
        assertFalse(t.kavuahs.single().uprootedBy(h.at("2027-10-04T10:00")))
    }

    /** The kavua of 20, then nothing until [next]: its day was 20 March, and three of its intervals end on 27 April. */
    private fun nothingUntil(next: String) = every20Days().apply { sighting("${next}T10:00") }

    /** Whether the kavua of 20 is kept on [day], by day, with [settings]. */
    private fun History.keeps20On(
        day: String,
        settings: HalachicSettings = passes,
    ) = "kavua-haflagah20" in timeline(day, day, settings).kinds("day of $day")

    @Test
    fun threeIntervalsWithNoPeriodUprootAFixedInterval() {
        // "ואח"כ עברו ג' פעמים כ' יום (דהיינו שעברו נ"ח ימים) ולא ראתה" (BB 8:12, p. פב), with its 58 days.
        (PresetId.bases - PresetId.CHABAD).map { Presets.of(it).uprootedByPasses() }.forEach { settings ->
            val after = nothingUntil("2027-04-28")
            assertFalse(after.keeps20On("2027-05-17", settings))
            assertTrue("haflagah59" in after.timeline("2027-06-25", "2027-06-25", settings).kinds("day of 2027-06-25"))
            // On the 58th day itself they had not all passed.
            assertTrue(nothingUntil("2027-04-27").keeps20On("2027-05-16", settings))
            // "אמנם אם שוב ראתה בהפלגת כ' יום ביניהם מיד חזר הוסת הראשון למקומו" (BB 8:12).
            after.sighting("2027-05-17T10:00")
            assertTrue(after.keeps20On("2027-06-05", settings))
        }
        val beinonis = nothingUntil("2027-04-28").timeline("2027-05-27", "2027-05-27", passes)
        assertTrue("beinonis30" in beinonis.kinds("day of 2027-05-27"), "she has no vest kavua now")
    }

    @Test
    fun anIntervalByNightIsUprootedOnceTheWholeOfItsLastDayPassed() {
        // Three intervals of 20 from the night of 1 March end with the day of 27 April.
        fun keptAfter(next: String): Boolean {
            val h = History().apply { sightings("22:00", "2027-01-02", "2027-01-21", "2027-02-09", "2027-02-28") }
            h.sighting(next)
            return !h.isSetAsideBy(next, passes)
        }
        assertTrue(keptAfter("2027-04-27T10:00"))
        assertFalse(keptAfter("2027-04-27T22:00"))
    }

    @Test
    fun threeIntervalsWithNoPeriodUprootOnlyWithABedikahOnTheFirst() {
        // "כל עקירת ווסת קבוע היא דווקא על ידי בדיקה" (TK 24:63); of the three, only the first day is one she keeps.
        val h = nothingUntil("2027-04-28")
        val chassidish = Presets.of(PresetId.CHASSIDISH)
        assertTrue(h.keeps20On("2027-05-17", chassidish))
        h.bedikah("2027-03-20T12:00")
        assertFalse(h.keeps20On("2027-05-17", chassidish))
    }

    @Test
    fun byTheOtherOptionAnIntervalIsKeptFromTheNextPeriod() {
        val kept = customVestos { it.copy(kavuaWithNoPeriod = KavuaWithNoPeriod.KEPT_FROM_THE_NEXT_PERIOD) }
        assertTrue(nothingUntil("2027-08-10").keeps20On("2027-08-29", kept.uprootedByPasses()))
    }

    /** Every minhag, where a pass counts with no bedikah. */
    private val everyMinhagByPasses = PresetId.bases.map { Presets.of(it).uprootedByPasses() }

    /** The entry last made is of a period that sets no vest kavua. */
    private fun History.lastSetsNoVestKavua() {
        entries += entries.removeLast().copy(countsForKavua = false)
    }

    /** By the option that keeps each of the three days, where a pass counts with no bedikah. */
    private val threeKept =
        customVestos { it.copy(kavuaWithNoPeriod = KavuaWithNoPeriod.THREE_KEPT_THEN_UPROOTED) }.uprootedByPasses()

    private val roy = Presets.of(PresetId.OVADIA_YOSEF)

    @Test
    fun forRavOvadiaYosefEachOfTheThreeIntervalsWithNoPeriodIsKept() {
        // "לדעת הב"י חוששת ליום כ' מהיום הראוי (דהיינו ליום ל"ט מראייתה האחרונה)", then day 58 (Avnei Shoham p. רפד).
        val days = listOf("day of 2027-03-20", "day of 2027-04-08", "day of 2027-04-27")

        fun daysKept(settings: HalachicSettings) =
            every20Days().timeline("2027-03-02", "2027-06-30", settings).slotsKeptFor("kavua-haflagah20")
        (PresetId.bases - setOf(PresetId.OVADIA_YOSEF, PresetId.CHABAD)).forEach {
            assertEquals(days.take(1), daysKept(Presets.of(it)), "$it")
        }
        // No more than three, whether a pass counts only with a bedikah or without one.
        listOf(roy, roy.uprootedByPasses()).forEach { assertEquals(days, daysKept(it)) }
    }

    @Test
    fun whereEachOfTheThreeIsKeptEachIsAPassThatNeedsItsBedikah() {
        val checks = listOf("2027-03-20", "2027-04-08", "2027-04-27")

        // Each is known to have had none once anything later is entered.
        fun isUprooted(checked: List<String>) =
            every20Days()
                .apply { (checked + "2027-04-28").forEach { bedikah("${it}T12:00") } }
                .isSetAsideBy("2027-04-29T10:00", roy)
        assertTrue(isUprooted(checks))
        checks.forEach { assertFalse(isUprooted(checks - it), "none on $it") }
        // Two passes and then a period off it: one more pass uproots it.
        val h = nothingUntil("2027-04-14")
        assertFalse(h.isSetAsideBy("2027-05-03T10:00", threeKept))
        assertTrue(h.isSetAsideBy("2027-05-04T10:00", threeKept))
    }

    @Test
    fun aPeriodOnTheSecondOrTheThirdOfTheDaysKeptIsOnTheVestKavua() {
        // "ואם ראתה בה חוזרת לוסתה ואינו נעקר אלא בג"פ" (Avnei Shoham p. רפד), so its interval of 39 days sets nothing.
        listOf("2027-04-08" to "2027-04-27", "2027-04-27" to "2027-05-16").forEach { (seen, next) ->
            val t = nothingUntil(seen).timeline(next, "2027-06-30", threeKept)
            assertEquals(listOf("kavua-haflagah20"), t.kinds("day of $next"))
            assertTrue(t.onahs.none { onah -> onah.kinds().any { it.startsWith("haflagah") } }, seen)
        }
        // By the other option day 39 is a period off it.
        val off = nothingUntil("2027-04-08").timeline("2027-05-16", "2027-05-16", passes)
        assertTrue("haflagah39" in off.kinds("day of 2027-05-16"))
    }

    @Test
    fun aPeriodEndsTheDaysCountedOnFromTheOneBeforeIt() {
        // Also one that sets no vest kavua: day 58 from 1 March is not kept, nor a pass.
        val h = nothingUntil("2027-04-12")
        h.lastSetsNoVestKavua()
        assertFalse(h.keeps20On("2027-04-27", threeKept))
        assertFalse(h.isSetAsideBy("2027-04-29T10:00", threeKept))
    }

    @Test
    fun aPeriodEndsTheDaysCountedOnFromAFinding() {
        // 28 days from findings, the last on 25 March, and a period on 29 April that sets no vest kavua.
        val h = findings(fourWeeksApart).apply { sighting("2027-04-29T10:00") }
        h.lastSetsNoVestKavua()
        val settings = roy.uprootedByPasses()
        val t = h.timeline("2027-04-01", "2027-07-31", settings)
        assertEquals(listOf("day of 2027-04-21"), t.slotsKeptFor("kavua-haflagah28"))
        assertFalse(h.isSetAsideBy("2027-07-31T10:00", settings, KavuaKind.HAFLAGAH))
        // And after a period that does, a finding ends the days counted on from it.
        val later = findings(fourWeeksApart).apply { sighting("2027-04-29T10:00") }
        later.bloodOnBedikah("2027-05-20T10:00")
        assertEquals(
            listOf("day of 2027-06-16", "day of 2027-07-13"),
            later.timeline("2027-05-21", "2027-07-31", settings).slotsKeptFor("kavua-haflagah28"),
        )
        // A period with blood on a bedikah in it ends them where it began: day 82 from 21 April, 11 July, was never due.
        val within = findings(fourWeeksApart)
        listOf("2027-04-21T10:00", "2027-07-09T10:00").forEach(within::sighting)
        within.bloodOnBedikah("2027-07-13T10:00")
        assertEquals(
            listOf("day of 2027-05-18", "day of 2027-06-14"),
            within.timeline("2027-04-22", "2027-07-12", settings).slotsKeptFor("kavua-haflagah28"),
        )
        assertFalse(within.isSetAsideBy("2027-07-13T10:00", settings, KavuaKind.HAFLAGAH))
        // Kept lechumra, it goes by findings alone: a period before its day leaves that day (BB 10:7).
        val lechumra = customVestos { it.copy(findingsSetAVest = FindingsSetAVest.LECHUMRA) }.uprootedByPasses()
        val sooner = findings(fourWeeksApart).apply { sighting("2027-04-10T10:00") }
        assertEquals(
            listOf("day of 2027-04-21"),
            sooner.timeline("2027-04-11", "2027-07-31", lechumra).slotsKeptFor("kavua-haflagah28"),
        )
    }

    @Test
    fun eachOfTheThreeDaysPassesWithItsOwnOnah() {
        // Of a vest kavua of the night: a period by day on day 58 comes after the third of them passed.
        fun isUprooted(settings: HalachicSettings): Boolean {
            val nights = listOf("2027-01-02", "2027-01-21", "2027-02-09", "2027-02-28")
            val h = History().apply { nights.forEach { sighting("${it}T22:00") } }
            h.sighting("2027-04-27T10:00")
            return h.isSetAsideBy("2027-04-27T10:00", settings)
        }
        assertTrue(isUprooted(threeKept))
        assertFalse(isUprooted(passes))
    }

    @Test
    fun onceUprootedOnlyTheFirstOfTheThreeDaysBringsItBack() {
        // Uprooted by days 20, 39 and 58 from 1 March, and then a period on 28 April and one more.
        fun isBackBy(seen: String): Boolean {
            val next = LocalDate.parse(seen).plusDays(19)
            return nothingUntil("2027-04-28").apply { sighting("${seen}T10:00") }.keeps20On("$next", threeKept)
        }
        assertTrue(isBackBy("2027-05-17"), "day 20")
        assertFalse(isBackBy("2027-06-05"), "day 39")
    }

    @Test
    fun aDayAfterVestosStopIsNoneOfTheThree() {
        // Here a miss in a pregnancy counts, but day 58 from 1 March, 27 April, comes after the miscarriage.
        val h = every20Days().apply { add(EntryType.MISCARRIAGE, "2027-04-20T10:00") }
        assertFalse(h.isSetAsideBy("2027-06-19T10:00", threeKept))
    }

    @Test
    fun anIntervalThatStepsIsKeptOnlyOnItsNextDay() {
        // 25, 27, 29 and 31 days, so 33 is next.
        val kept = longerEachTime(5).timeline("2027-04-22", "2027-12-30", threeKept)
        assertEquals(listOf("day of 2027-05-23"), kept.slotsKeptFor("kavua-dilug-haflagah"))
    }

    @Test
    fun forRavOvadiaYosefTheThreeAreKeptInAPregnancyAndDoNotUprootIt() {
        // An interval of 28 is kept on days 28, 55 and 82 (Yalkut Yosef, letter 28, p. תשיח).
        val settings = roy.uprootedByPasses()
        val h = fourWeeksWithAHefsek()
        h.mikvah("2027-04-08T22:30")
        h.add(EntryType.PREGNANCY, "2027-05-01T10:00")
        val t = h.timeline("2027-03-26", "2027-12-31", settings)
        assertEquals(
            listOf("day of 2027-04-21", "day of 2027-05-18", "day of 2027-06-14"),
            t.slotsKeptFor("kavua-haflagah28"),
        )
        assertFalse(h.isSetAsideBy("2027-12-31T10:00", settings, KavuaKind.HAFLAGAH))
    }

    @Test
    fun aPeriodThatDoesNotCountForKavuaIsStillAPeriodThatCame() {
        val h = nothingUntil("2027-04-05")
        h.lastSetsNoVestKavua()
        h.sighting("2027-04-28T10:00")
        assertTrue(h.keeps20On("2027-05-17"), "one miss of three")
        // But one that does not count for vestos at all is no period for them.
        val uncounted = h.entries.indexOfFirst { !it.countsForKavua }
        h.entries[uncounted] = h.entries[uncounted].copy(countsForVestos = false)
        assertFalse(h.keeps20On("2027-05-17"))
    }

    @Test
    fun anIntervalOfFindingsIsNotUprootedByIntervalsInWhichPeriodsCame() {
        // For Rav Mordechai Eliyahu it is followed by findings alone, and only asks for a bedikah.
        val settings = Presets.of(PresetId.MORDECHAI_ELIYAHU).uprootedByPasses()
        val now = "2027-07-01T10:00"

        fun History.isUprooted() =
            kavuahsAt(now, settings).first { it.pattern.kind == KavuaKind.HAFLAGAH }.uprootedBy(at(now))
        assertTrue(findings(fourWeeksApart).isUprooted())
        assertFalse(findings(fourWeeksApart).apply { sighting("2027-05-20T10:00") }.isUprooted())
    }

    @Test
    fun forChabadThreeIntervalsAreCountedInOnahsFromTheHefsek() {
        // Onah 46 from the night after the hefsek of 29 March is 21 April by day, and onah 138 is 6 June.
        val settings = Presets.of(PresetId.CHABAD).uprootedByPasses()

        fun keptAfter(next: String): Boolean {
            val h = fourWeeksWithAHefsek().apply { sighting(next) }
            return !h.isSetAsideBy(next, settings, KavuaKind.HAFLAGAH)
        }
        assertTrue(keptAfter("2027-06-06T10:00"))
        assertFalse(keptAfter("2027-06-06T22:00"))
    }

    @Test
    fun threeEqualIntervalsInOnahsWithNoPeriodUprootOneInOnahs() {
        // Onah 56 from 26 March by day, and twice more from there, is onah 166: the night before 17 June.
        fun keptAfter(next: String): Boolean {
            val h = every56Onahs(times = 4).apply { sighting(next) }
            return !h.isSetAsideBy(next, ashkenazi.uprootedByPasses())
        }
        assertTrue(keptAfter("2027-06-16T22:00"))
        assertFalse(keptAfter("2027-06-17T10:00"))
    }

    @Test
    fun anIntervalThatStepsIsNotUprootedByTimeWithNoPeriod() {
        assertFalse(longerEachTime(5).isSetAsideBy("2027-12-30T10:00", passes, KavuaKind.DILUG_HAFLAGAH))
    }

    /** Periods [fourWeeksApart], each with its hefsek. */
    private fun fourWeeksWithAHefsek() = History().apply { fourWeeksApart.forEach { periodWithHefsek(it) } }

    @Test
    fun threeIntervalsOfAPregnancyUprootNoVestKavua() {
        // "אבל בהי' לה וסת קבוע להפלגה לא נעקר בג' חדשים הראשונים" (BB 22:8 n. יח).
        val now = "2027-08-01T10:00"

        fun isUprooted(
            settings: HalachicSettings,
            time: String,
            vararg entries: Pair<EntryType, String>,
        ): Boolean {
            val h = fourWeeksWithAHefsek()
            entries.forEach { (type, at) -> h.add(type, at) }
            return h.isSetAsideBy(time, settings, KavuaKind.HAFLAGAH)
        }
        everyMinhagByPasses.forEach { settings ->
            assertTrue(isUprooted(settings, now))
            // Also one entered only after they passed.
            listOf("2027-05-01T10:00", "2027-07-20T10:00").forEach { at ->
                val pregnancy = EntryType.PREGNANCY to at
                assertFalse(isUprooted(settings, now, pregnancy))
                assertFalse(isUprooted(settings, "2027-12-30T10:00", pregnancy, EntryType.BIRTH to "2027-12-25T10:00"))
            }
            // And with the last period early in it, before vestos stop.
            val inIt =
                arrayOf(
                    EntryType.MIKVAH to "2027-04-05T22:00",
                    EntryType.PREGNANCY to "2027-04-10T10:00",
                    EntryType.SIGHTING to "2027-04-15T10:00",
                )
            assertFalse(isUprooted(settings, "2027-10-01T10:00", *inIt))
        }
    }

    @Test
    fun aPregnancyAfterTheNextPeriodBringsNoVestKavuaBack() {
        // Within the months after a birth, whose pause goes on through the periods in them.
        fun keptWith(pregnancy: String): Boolean {
            val h = nothingUntil("2027-04-28").apply { add(EntryType.BIRTH, "2026-12-01T10:00") }
            h.add(EntryType.PREGNANCY, "${pregnancy}T10:00")
            return h.keeps20On("2027-05-17", ashkenazi.uprootedByPasses())
        }
        assertTrue(keptWith(pregnancy = "2027-03-25"))
        // Weeks after that period; days after it, it was already in the pregnancy.
        assertFalse(keptWith(pregnancy = "2027-05-14"))
        assertTrue(keptWith(pregnancy = "2027-05-10"))
    }

    @Test
    fun aHaflagahKavuaIsKeptInItsOwnOnahAfterAPeriodInTheOther() {
        // The kavua of 28 is by day; the next period comes in the night onah of day 28 (p. 80).
        val h = every28Days().apply { sighting("2027-04-21T03:00") }
        val t = h.timeline("2027-04-22", "2027-05-31")
        assertEquals(listOf("kavua-haflagah28"), t.kinds("day of 2027-05-18"))
        // Her own haflagah of 28 from it stays in its own onah, beside the kavua, by the Chassidish setting.
        assertEquals(listOf("haflagah28"), t.kinds("night of 2027-05-17").filterNot { it == "or-zarua" })
    }

    @Test
    fun aPeriodInTheOnahBeforeTheKavuaIsNotAMiss() {
        // Three periods, each in the night before the kavua's day onah, never reached it (p. 82).
        val h = every28Days().apply { sightings("03:00", "2027-04-21", "2027-05-18", "2027-06-14") }
        val t = h.timeline("2027-06-15", "2027-07-31")
        assertFalse(t.kavuahs.single().uprootedBy(h.at("2027-06-15T10:00")))
        assertEquals(listOf("kavua-haflagah28"), t.kinds("day of 2027-07-11"))
        assertTrue(t.onahs.none { onah -> onah.kinds().any { it.startsWith("beinonis") } })
    }

    /** A kavua on the 15th: 15 Sivan, 15 Tammuz and 15 Av 5787, by day. */
    private fun onThe15th() = History().apply { sightings("10:00", "2027-06-20", "2027-07-20", "2027-08-18") }

    /** Whose mikvah is on the night of 28 Av, so a pregnancy from it passes 15 Elul, Tishrei and Cheshvan. */
    private fun onThe15thAndHerMikvah() =
        onThe15th().apply {
            hefsek("2027-08-23T18:00")
            mikvah("2027-08-30T22:30")
        }

    /** The minhagim whose sefer counts an onah missed in a pregnancy (BB 22:8 n. יח; TK 24:97). */
    private val countingInPregnancy = listOf(PresetId.CHASSIDISH, PresetId.CHABAD)

    @Test
    fun aVestKavuaMissedInAPregnancyIsUprootedOnlyWhereItsSeferCountsThat() {
        PresetId.bases.forEach { preset ->
            val settings = Presets.of(preset).uprootedByPasses()
            val h = onThe15thAndHerMikvah()
            assertTrue(h.isSetAsideBy("2027-11-20T10:00", settings), "${preset.key}, with no pregnancy")
            h.add(EntryType.PREGNANCY, "2027-10-01T10:00")
            val counts = preset in countingInPregnancy
            assertEquals(counts, h.isSetAsideBy("2027-11-20T10:00", settings), preset.key)
            // She keeps each of the three all the same, and the vest is there again after the months of nursing.
            assertEquals(
                listOf("day of 2027-09-17", "day of 2027-10-16", "day of 2027-11-15"),
                h.daysOf15("2027-09-01", "2027-12-31", settings),
                preset.key,
            )
            h.add(EntryType.BIRTH, "2028-05-20T10:00")
            assertEquals(counts, h.daysOf15("2030-05-01", "2030-06-30", settings).isEmpty(), preset.key)
        }
    }

    private fun History.daysOf15(
        from: String,
        to: String,
        settings: HalachicSettings,
    ): List<String> = timeline(from, to, settings).slotsKeptFor("kavua-hachodesh15")

    @Test
    fun onlyWhatPassesInThePregnancyIsNotCounted() {
        val settings = ashkenazi.uprootedByPasses()
        // 15 Elul and 15 Tishrei pass before the mikvah, 15 Cheshvan and 15 Kislev in the pregnancy, 15 Teves after it.
        val h = onThe15th().apply { cycle("2027-10-20T10:00") }
        h.add(EntryType.PREGNANCY, "2027-12-01T10:00")
        assertFalse(h.isSetAsideBy("2027-12-20T10:00", settings))
        h.add(EntryType.MISCARRIAGE, "2028-01-05T10:00")
        assertFalse(h.isSetAsideBy("2028-01-13T10:00", settings))
        assertTrue(h.isSetAsideBy("2028-01-15T10:00", settings))
        // Where the mikvah was not entered, it counts from her last period.
        val unknown = onThe15th().apply { add(EntryType.PREGNANCY, "2027-11-20T10:00") }
        assertFalse(unknown.isSetAsideBy("2027-11-20T10:00", settings))
    }

    @Test
    fun aPregnancyNeverEnteredCountsNoMissEither() {
        // Its three dates pass, and then only how it ended is entered: 15 Kislev and 15 Sivan 5790 are kept.
        listOf(
            Triple(EntryType.MISCARRIAGE, "2027-11-18T10:00", "2027-12-15"),
            Triple(EntryType.BIRTH, "2028-05-20T10:00", "2030-06-16"),
        ).forEach { (ending, at, next) ->
            val h = onThe15thAndHerMikvah().apply { add(ending, at) }
            assertEquals(listOf("day of $next"), h.daysOf15(next, next, ashkenazi.uprootedByPasses()), "$ending")
            assertEquals(emptyList(), h.daysOf15(next, next, passes), "$ending")
        }
    }

    @Test
    fun bleedingJustBeforeAPregnancyIsEnteredWasAlreadyInIt() {
        // With no mikvah entered it goes from the period of 15 Av, not from the bleeding days before the entry.
        val h = onThe15th().apply { sighting("2027-11-18T10:00") }
        h.add(EntryType.PREGNANCY, "2027-11-20T10:00")
        assertFalse(h.isSetAsideBy("2027-11-20T10:00", ashkenazi.uprootedByPasses()))
        // Also where the mikvah after that bleeding was entered.
        val mikvah = onThe15th().apply { cycle("2027-11-18T10:00") }
        mikvah.add(EntryType.PREGNANCY, "2027-12-01T10:00")
        assertFalse(mikvah.isSetAsideBy("2027-12-01T10:00", ashkenazi.uprootedByPasses()))
        // Nor do three intervals uproot one, in any minhag.
        everyMinhagByPasses.forEach { settings ->
            listOf(EntryType.PREGNANCY, EntryType.MISCARRIAGE, EntryType.BIRTH).forEach { entered ->
                val interval = fourWeeksWithAHefsek().apply { sighting("2027-07-20T10:00") }
                assertTrue(interval.isSetAsideBy("2027-07-25T10:00", settings, KavuaKind.HAFLAGAH))
                interval.add(entered, "2027-07-25T10:00")
                assertFalse(interval.isSetAsideBy("2027-07-25T10:00", settings, KavuaKind.HAFLAGAH), "$entered")
            }
        }
    }

    @Test
    fun aPeriodThatBeganWithAStainIsBeforeThePregnancyThatGoesFromIt() {
        // Three intervals pass, then a stain, the period a day later, and weeks later a pregnancy with no mikvah entered.
        everyMinhagByPasses.forEach { settings ->
            val h = fourWeeksWithAHefsek().apply { shailah("2027-07-19T10:00", ShailahOutcome.NIDDAH) }
            h.sighting("2027-07-20T10:00")
            h.add(EntryType.PREGNANCY, "2027-08-10T10:00")
            assertTrue(h.isSetAsideBy("2027-08-10T10:00", settings, KavuaKind.HAFLAGAH))
        }
    }

    @Test
    fun aPregnancyWeeksAfterAPeriodWithNoMikvahDoesNotGoFromTheMikvahBeforeIt() {
        // 15 Elul, Tishrei and Cheshvan pass between the two periods, so they count.
        val h = onThe15thAndHerMikvah().apply { sighting("2027-11-20T10:00") }
        h.add(EntryType.PREGNANCY, "2027-12-10T10:00")
        assertTrue(h.isSetAsideBy("2027-12-10T10:00", ashkenazi.uprootedByPasses()))
    }

    @Test
    fun aPregnancyGoesFromTheMikvahWhereItIsKnownAndNotFromAStain() {
        val settings = ashkenazi.uprootedByPasses()
        // 15 Tishrei passes in the seven clean days, before the mikvah; 15 Elul and 15 Cheshvan are the others.
        val h = onThe15th().apply { cycle("2027-10-10T10:00") }
        h.add(EntryType.MISCARRIAGE, "2027-11-10T10:00")
        assertTrue(h.isSetAsideBy("2027-11-17T10:00", settings))
        // A stain after three dates passed is not her last period.
        val stain = onThe15th().apply { hefsek("2027-08-23T18:00") }
        stain.shailah("2027-11-20T10:00", ShailahOutcome.NIDDAH)
        stain.add(EntryType.PREGNANCY, "2027-12-10T10:00")
        assertFalse(stain.isSetAsideBy("2027-12-10T10:00", settings))
    }

    @Test
    fun theOnahOfTheMiscarriageIsStillOfThePregnancy() {
        // 15 Elul and Tishrei pass before the mikvah, and she miscarries by day on 15 Cheshvan.
        val h = onThe15th().apply { cycle("2027-10-20T10:00") }
        h.add(EntryType.MISCARRIAGE, "2027-11-15T10:00")
        assertFalse(h.isSetAsideBy("2027-11-20T10:00", ashkenazi.uprootedByPasses()))
    }

    @Test
    fun aPregnancyEnteredTwiceEndsOnce() {
        val h = onThe15thAndHerMikvah()
        listOf("2027-09-25T10:00", "2027-10-01T10:00").forEach { h.add(EntryType.PREGNANCY, it) }
        h.add(EntryType.MISCARRIAGE, "2027-10-10T10:00")
        // 15 Tishrei, Cheshvan and Kislev pass after it.
        assertTrue(h.isSetAsideBy("2027-12-17T10:00", ashkenazi.uprootedByPasses()))
    }

    @Test
    fun aPassInAPregnancyWithNoBedikahStillStartsTheCountAgain() {
        // 15 Elul and Tishrei pass before the pregnancy, 15 Cheshvan in it and 15 Kislev after a miscarriage.
        fun isUprooted(vararg checked: String): Boolean {
            val h = onThe15th().apply { cycle("2027-10-20T10:00") }
            h.add(EntryType.MISCARRIAGE, "2027-11-25T10:00")
            checked.forEach { h.bedikah("${it}T12:00") }
            return h.isSetAsideBy("2027-12-17T10:00", ashkenazi)
        }
        assertTrue(isUprooted("2027-09-17", "2027-10-16", "2027-11-15", "2027-12-15"))
        assertFalse(isUprooted("2027-09-17", "2027-10-16", "2027-12-15"))
    }

    @Test
    fun aThirdMissOfAnIntervalInAPregnancyIsNotCounted() {
        // Of the interval of 28 days, two periods came late, and its day passes once more in a pregnancy.
        fun isUprooted(
            settings: HalachicSettings,
            pregnancy: String,
            vararg bleeding: String,
        ): Boolean {
            val h = every28Days().apply { sightings("10:00", "2027-04-23", "2027-05-22", *bleeding) }
            h.hefsek("2027-05-27T18:00")
            h.mikvah("2027-06-03T22:30")
            h.add(EntryType.PREGNANCY, pregnancy)
            return h.isSetAsideBy("2027-08-01T10:00", settings)
        }
        val settings = ashkenazi.uprootedByPasses()
        assertFalse(isUprooted(settings, "2027-06-15T10:00"))
        assertTrue(isUprooted(passes, "2027-06-15T10:00"))
        // And in every minhag she keeps it again from her next period (BB 22:8 n. יח).
        assertFalse(isUprooted(passes, "2027-06-15T10:00", "2027-07-26"))
        // Nor is it when she bleeds after it, before the pregnancy is entered or after.
        assertFalse(isUprooted(settings, "2027-06-30T10:00", "2027-06-25"))
        assertFalse(isUprooted(settings, "2027-06-15T10:00", "2027-06-25", "2027-07-26"))
    }

    /** Then periods on 20 Elul, 21 Tishrei and 20 Cheshvan miss the 15th three times, and one comes on 15 Kislev. */
    private fun missedThe15thAndSeenAgain() =
        onThe15th().apply { sightings("10:00", "2027-09-22", "2027-10-22", "2027-11-20", "2027-12-15") }

    /** Or periods on 12 Elul, 14 Tishrei and 13 Cheshvan, each still flowing on the 15th (p. 91). */
    private fun soonerThanThe15th() = onThe15th().apply { sightings("10:00", "2027-09-14", "2027-10-15", "2027-11-13") }

    @Test
    fun aKavuaOfADateComesBackAfterOnePeriodOnIt() {
        val t = missedThe15thAndSeenAgain().timeline("2028-01-01", "2028-01-31", passes)
        assertEquals(listOf("kavua-hachodesh15"), t.kinds("day of 2028-01-14")) // 15 Teves
    }

    @Test
    fun aDateThatFallsWhileStillNiddahFromAnEarlyPeriodIsNotAMiss() {
        val h = soonerThanThe15th()
        val after = h.at("2027-11-16T12:00")
        assertFalse(
            h
                .timeline("2027-11-14", "2027-11-30")
                .kavuahs
                .single()
                .uprootedBy(after),
        )
    }

    @Test
    fun onlyAFixedIntervalOrDateComesBackAfterOnePeriod() {
        // The dilug of 25, 27 and 29 days misses three times (33, 36 and 38 days, for 31, 33 and 35), then a period comes on
        // its next step, 37 days: it stays set aside.
        val h = longerEachTime(4).apply { sightings("10:00", "2027-04-23", "2027-05-28", "2027-07-04", "2027-08-09") }
        val t = h.timeline("2027-08-10", "2027-09-30", passes)
        assertNotNull(t.kavuahs.single { it.pattern.kind == KavuaKind.DILUG_HAFLAGAH }.uprootedFrom)
    }

    @Test
    fun aPeriodOnTheKavuaSetsNoOtherVest() {
        // The period that sets the kavua (1 March, 22 Adar I) and one on it (20 March, 11 Adar II): no yom hachodesh
        // and no other interval from either (pp. 72, 74 and 81).
        val h = every20Days()
        h.sighting("2027-03-20T10:00")
        val only = h.timeline("2027-03-21", "2027-05-31")
        assertEquals(listOf("day of 2027-04-08"), only.vestSlots())
    }

    @Test
    fun aSirugIsFoundAfterAnEarlierDateWhoseChainBroke() {
        // 10 Nissan by day, 10 Iyar by night (breaking a sirug from Nissan), then 10 Sivan, Av and Tishrei by day.
        val nisan = hebrewDay(10, LocalDate(2027, 4, 1))
        val h = History()
        h.sighting("${nisan}T10:00")
        h.sighting("${nisan.plusHebrewMonths(1).plusDays(-1)}T22:00")
        h.sightings("10:00", (2..6 step 2).map { nisan.plusHebrewMonths(it) })
        val t = h.timeline("$nisan", "${nisan.plusHebrewMonths(6)}")
        assertEquals(listOf(KavuaKind.SIRUG to 10), t.kavuahs.map { it.pattern.kind to it.pattern.value })
    }

    @Test
    fun aSightingOnAnotherDayBetweenDoesNotStopAKavuaOfTheDate() {
        // A period between does not change the date expected (Code of Jewish Family Purity, p. 82).
        val first = hebrewDay(5, LocalDate(2027, 1, 1))
        val h = History()
        h.sighting("${first}T10:00")
        h.sighting("${first.plusDays(15)}T10:00")
        h.sightings("10:00", "${first.plusHebrewMonths(1)}", "${first.plusHebrewMonths(2)}")
        val t = h.timeline("${first.plusHebrewMonths(3)}", "${first.plusHebrewMonths(3)}")
        assertEquals(listOf(KavuaKind.YOM_HACHODESH), t.kavuahs.map { it.pattern.kind })
    }

    /**
     * Three periods in a row not on it end a vest kavua for good (Am Mordechai 24, pp. 126-128), and a pass counts only
     * with a bedikah; then as [change] has it.
     */
    private fun goneNeedingABedikah(change: (VestosRules) -> VestosRules = { it }) =
        customVestos {
            change(it.copy(kavuaAfterChanges = KavuaAfterChanges.GONE, kavuaUprooting = KavuaUprooting.NEEDS_BEDIKAH))
        }

    private val goneNeedsBedikah = goneNeedingABedikah()

    /** The same, where a pass counts with no bedikah. */
    private val gone = goneNeedsBedikah.uprootedByPasses()

    /** Whether the one vest kavua of [settings], or the first of [kind] in full, is set aside by the entries at [time]. */
    private fun History.isSetAsideBy(
        time: String,
        settings: HalachicSettings = gone,
        kind: KavuaKind? = null,
    ): Boolean =
        kavuahsAt(time, settings)
            .run { if (kind == null) single() else first { it.pattern.kind == kind && !it.pattern.lechumra } }
            .uprootedBy(at(time))

    @Test
    fun threeSoonerPeriodsEndAVestKavuaOnlyByTheSetting() {
        // After the kavua of 20, periods 15, 17 and 16 days on: each before its day.
        val h = every20Days().apply { sightings("10:00", "2027-03-15", "2027-03-31") }
        assertFalse(h.isSetAsideBy("2027-03-31T10:00"), "two changes so far")
        h.sighting("2027-04-15T10:00")
        assertFalse(h.isSetAsideBy("2027-04-15T10:00", passes))
        // From the third of them on, not from its day passing.
        assertTrue(h.isSetAsideBy("2027-04-15T10:00"))
    }

    @Test
    fun aVestKavuaThatIsGoneDoesNotComeBackAfterOnePeriodOnIt() {
        val h = missedAndSeenAgain()
        assertTrue(h.isSetAsideBy("2027-06-18T10:00"))
        assertTrue(h.isSetAsideBy("2027-06-18T10:00", goneNeedsBedikah), "a change needs no bedikah")
    }

    @Test
    fun threeChangesNeedNoBedikah() {
        // Two sooner periods, then 19 April passes with no bedikah, and she sees on the 25th (pp. 126 and 129).
        val h = every20Days().apply { sightings("10:00", "2027-03-15", "2027-03-31") }
        assertFalse(h.isSetAsideBy("2027-04-24T10:00", goneNeedsBedikah), "a pass alone needs one")
        h.sighting("2027-04-25T10:00")
        assertTrue(h.isSetAsideBy("2027-04-25T10:00", goneNeedsBedikah))
        assertTrue(missedThe15thAndSeenAgain().isSetAsideBy("2027-12-16T10:00", goneNeedsBedikah), "a date too")
    }

    @Test
    fun onePeriodOnAVestKavuaStartsTheCountOfChangesAgain() {
        // Two sooner periods, one on its day, and two sooner again.
        val h = every20Days()
        h.sightings("10:00", "2027-03-15", "2027-03-31", "2027-04-19", "2027-05-03", "2027-05-19")
        assertFalse(h.isSetAsideBy("2027-05-19T10:00"))
    }

    @Test
    fun everyUncleanBedikahOfOnePeriodIsOneChangeAtMost() {
        // Blood on a bedikah sets a vest kavua of 28 days, and is found on its day again; three tries at a hefsek fail.
        val settings = goneNeedingABedikah { it.copy(findingsSetAVest = FindingsSetAVest.FULL) }.uprootedByPasses()
        val h = findings(fourWeeksApart)
        for (day in listOf(21, 25, 26, 27)) h.bloodOnBedikah("2027-04-${day}T10:00")
        assertFalse(h.isSetAsideBy("2027-04-28T10:00", settings))
    }

    @Test
    fun bleedingInTheCleanDaysIsNoChange() {
        // One sooner period; then on its day, 7 May, from where that one began, bleeding again after each hefsek.
        val h = every28Days()
        h.sighting("2027-04-10T10:00")
        h.hefsek("2027-04-14T13:00")
        h.sighting("2027-04-20T10:00")
        h.hefsek("2027-04-24T13:00")
        h.mikvah("2027-05-01T23:30")
        h.sighting("2027-05-07T10:00")
        h.hefsek("2027-05-11T13:00")
        h.sighting("2027-05-16T10:00")
        // Then two sooner.
        h.sightings("10:00", "2027-06-01", "2027-06-20")
        assertFalse(h.isSetAsideBy("2027-06-20T10:00"))
    }

    @Test
    fun aSoonerPeriodIsAChangeWithNoMikvahEnteredBeforeIt() {
        // Days 25, 25 and 26, each 11 or 12 days after the seven clean days were over.
        val h = every28Days()
        for ((hefsek, next) in listOf("03-31" to "04-18", "04-24" to "05-12", "05-18" to "06-06")) {
            h.hefsek("2027-${hefsek}T13:00")
            h.sighting("2027-${next}T10:00")
        }
        assertTrue(h.isSetAsideBy("2027-06-06T10:00"))
    }

    @Test
    fun aPeriodWithNoCountInOnahsIsNoChange() {
        val inOnahs =
            goneNeedingABedikah { it.copy(haflagahCount = HaflagahCount.ONAHS_FROM_END_OF_FLOW) }.uprootedByPasses()
        val h = History()

        fun period(date: String) = h.periodWithHefsek(LocalDate.parse("2027-$date"))

        fun periodAlone(date: String) = h.sighting("2027-${date}T10:00")
        // Every 28 days; then two later, one on it but for bleeding again, and one later, which sets it aside.
        for (date in listOf("01-03", "01-30", "02-26", "03-25", "04-30", "06-05", "06-13", "07-02")) period(date)
        periodAlone("08-10")
        assertTrue(h.isSetAsideBy("2027-08-10T10:00", inOnahs))
        // Two with no hefsek before them, and one on it.
        periodAlone("09-05")
        period("10-05")
        period("11-01")
        assertFalse(h.isSetAsideBy("2027-11-01T10:00", inOnahs))
    }

    @Test
    fun theFirstPeriodAfterAPauseIsNeitherOnAnIntervalNorOffIt() {
        // Two sooner periods; after a miscarriage one with no interval, bleeding again; then the third sooner one.
        val h = every28Days().apply { sightings("10:00", "2027-04-10", "2027-04-27") }
        h.add(EntryType.MISCARRIAGE, "2027-05-05T10:00")
        h.sighting("2027-06-10T10:00")
        h.hefsek("2027-06-14T13:00")
        h.sighting("2027-06-20T10:00")
        h.hefsek("2027-06-24T13:00")
        h.mikvah("2027-07-01T23:30")
        assertFalse(h.isSetAsideBy("2027-07-01T23:30"))
        h.sighting("2027-07-05T10:00")
        assertTrue(h.isSetAsideBy("2027-07-05T10:00"))
    }

    @Test
    fun noIntervalIsCountedFromBeforeAMiscarriageInTheSamePeriod() {
        // On its day, 21 April, then a miscarriage and bleeding again. 18 May is day 28 only from before it.
        val h = every28Days()
        h.sighting("2027-04-21T10:00")
        h.add(EntryType.MISCARRIAGE, "2027-04-23T10:00")
        h.hefsek("2027-04-28T13:00")
        h.sighting("2027-05-03T10:00")
        h.hefsek("2027-05-07T13:00")
        h.mikvah("2027-05-14T23:30")
        h.sightings("10:00", "2027-05-18", "2027-06-04", "2027-06-20")
        assertTrue(h.isSetAsideBy("2027-06-20T10:00"), "three sooner periods")
    }

    @Test
    fun aVestKavuaOfADateIsGoneAfterThreePeriodsOnOtherDates() {
        val sooner = soonerThanThe15th()
        assertFalse(sooner.isSetAsideBy("2027-11-13T10:00", passes))
        assertTrue(sooner.isSetAsideBy("2027-11-13T10:00"))
        // Two of the three between two of its dates: 18 Elul, 13 Tishrei and 13 Cheshvan.
        val crowded = onThe15th().apply { sightings("10:00", "2027-09-20", "2027-10-14", "2027-11-13") }
        assertTrue(crowded.isSetAsideBy("2027-11-13T10:00"))
    }

    @Test
    fun aVestKavuaThatOnlyPassedStillComesBackAfterOnePeriodOnIt() {
        // No period at all on 15 Elul, 15 Tishrei and 15 Cheshvan, then one on 15 Kislev.
        val h = onThe15th().apply { sighting("2027-12-15T10:00") }
        assertTrue("kavua-hachodesh15" in h.timeline("2028-01-01", "2028-01-31", gone).kinds("day of 2028-01-14"))
    }

    /** A vest kavua from before a pregnancy waits until the months after the birth end. */
    private val kavuaWaitsAfterABirth = goneNeedingABedikah { it.copy(afterBirth = AfterBirth.KAVUA_WITHIN_24_MONTHS) }

    @Test
    fun periodsWhileAVestKavuaOfADateWaitsAfterABirthAreNoChanges() {
        val h = onThe15th().apply { add(EntryType.BIRTH, "2027-09-01T10:00") }
        h.sightings("10:00", "2027-12-20", "2028-01-17", "2028-02-20")
        assertFalse(h.isSetAsideBy("2028-02-20T10:00", kavuaWaitsAfterABirth))
    }

    @Test
    fun theFirstPeriodAfterAVestKavuaOfAnIntervalWaitedIsNoChange() {
        // The months after the birth end in August 2029. From the period in them none was expected, on its day or off it.
        val h = every20Days().apply { add(EntryType.BIRTH, "2027-09-01T10:00") }
        h.sightings("10:00", "2029-07-01", "2029-09-10", "2029-09-25", "2029-10-12")
        assertFalse(h.isSetAsideBy("2029-10-12T10:00", kavuaWaitsAfterABirth))
        h.sighting("2029-10-27T10:00")
        assertTrue(h.isSetAsideBy("2029-10-27T10:00", kavuaWaitsAfterABirth))
    }

    @Test
    fun anIntervalThatStepsDoesNotStepWhileItWaits() {
        // 25, 27, 29 and 31 days, so 33 next: from the first period after the months, though 33 days passed in them.
        fun keptAfter(
            vararg periods: String,
            on: String,
        ): Boolean {
            val h = longerEachTime(5).apply { add(EntryType.BIRTH, "2027-09-01T10:00") }
            h.sightings("10:00", *periods)
            return "kavua-dilug-haflagah" in h.timeline(on, on, kavuaWaitsAfterABirth).kinds("day of $on")
        }
        assertTrue(keptAfter("2029-07-01", "2029-09-10", on = "2029-10-12"))
        // A period 33 days after the last one in them is on it, so 35 is next.
        assertTrue(keptAfter("2029-07-15", "2029-08-16", on = "2029-09-19"))
    }

    @Test
    fun everyKindOfVestKavuaIsGoneAfterThreeSoonerPeriods() {
        fun check(
            kind: KavuaKind,
            set: List<LocalDate>,
        ) {
            val h = byDay(set)
            val sooner = listOf(15, 32, 48).map { set.last().plusDays(it) }
            h.sightings("10:00", sooner.take(2))
            assertFalse(h.isSetAsideBy("${sooner[1]}T10:00", goneNeedsBedikah, kind), "$kind after two")
            h.sighting("${sooner[2]}T10:00")
            assertTrue(h.isSetAsideBy("${sooner[2]}T10:00", goneNeedsBedikah, kind), "$kind after three")
        }

        check(KavuaKind.DILUG_HAFLAGAH, longerIntervals)
        check(KavuaKind.DAY_OF_WEEK, List(3) { firstSunday.plusDays(it * 28) })
        check(KavuaKind.DILUG_YOM_HACHODESH, steppingDates(4))
        check(KavuaKind.SIRUG, listOf(0, 2, 4).map(::tenth))
    }

    @Test
    fun aPassWithNoBedikahIsNotAskedOfOnceTheVestKavuaIsGone() {
        // Two sooner periods, 19 April with no bedikah, and one later.
        val h = every20Days().apply { sightings("10:00", "2027-03-15", "2027-03-31", "2027-04-25") }

        fun asked(changes: KavuaAfterChanges): Boolean {
            val uprooting = RavQuestion.UPROOTING_WITHOUT_BEDIKAH
            val settings = askedEachTime(uprooting, goneNeedingABedikah { it.copy(kavuaAfterChanges = changes) })
            return uprooting in h.timeline("2027-04-01", "2027-04-30", settings).ravQuestions()
        }
        assertTrue(asked(KavuaAfterChanges.COMES_BACK))
        assertFalse(asked(KavuaAfterChanges.GONE))
    }

    @Test
    fun thePeriodsBetweenASirugsDatesAreNoChanges() {
        val nisan = hebrewDay(10, LocalDate(2027, 4, 1))

        fun date(
            month: Int,
            later: Int = 0,
        ) = nisan.plusHebrewMonths(month).plusDays(later)

        fun History.on(vararg days: LocalDate) = sightings("10:00", days.toList())

        // Set on the 10th of every second month, with a period in each month between.
        fun sirug() = History().apply { on(date(0), date(1, 2), date(2), date(3, 3), date(4)) }

        fun History.isGoneOn(
            day: LocalDate,
            settings: HalachicSettings = goneNeedsBedikah,
        ) = isSetAsideBy("${day}T10:00", settings, KavuaKind.SIRUG)
        // Three due on its dates came off them, one of them sooner; the period that bled again is still one.
        val h = sirug().apply { on(date(5, 2), date(6, 3), date(7, 2)) }
        h.hefsek("${date(7, 6)}T13:00")
        h.on(date(7, 12), date(8, -2), date(9, 2))
        assertFalse(h.isGoneOn(date(9, 2)), "two so far")
        h.on(date(10, 3))
        assertTrue(h.isGoneOn(date(10, 3)))
        // One on its date, and two that came off it since.
        val seen =
            sirug().apply {
                on(
                    date(5, 2),
                    date(6),
                    date(7, 2),
                    date(8, 3),
                    date(9, 2),
                    date(10, 3),
                    date(11, 2),
                )
            }
        assertFalse(seen.isGoneOn(date(11, 2)))
        // One of its dates in a pregnancy, and two since.
        val paused = sirug().apply { on(date(5, 2)) }
        paused.add(EntryType.PREGNANCY, "${date(5, 20)}T10:00")
        paused.add(EntryType.MISCARRIAGE, "${date(6, 5)}T10:00")
        paused.on(date(7, 2), date(8, 2), date(9, 2), date(10, 2), date(11, 2))
        assertFalse(paused.isGoneOn(date(11, 2)))
        paused.on(date(12, 2))
        assertTrue(paused.isGoneOn(date(12, 2)))
        // Or in the months after a birth, which it waits out.
        val waited = sirug().apply { on(date(5, 2)) }
        waited.add(EntryType.BIRTH, "${date(5, 20)}T10:00")
        waited.on(date(31, 2), date(32, 2), date(33, 2), date(34, 2), date(35, 2))
        assertFalse(waited.isGoneOn(date(35, 2), kavuaWaitsAfterABirth))
        waited.on(date(36, 2))
        assertTrue(waited.isGoneOn(date(36, 2), kavuaWaitsAfterABirth))
    }

    // 1 Nissan 5787 is 8 April 2027; Nissan and Sivan have 30 days, Iyar and Tammuz 29.
    private val roshChodeshNissan = LocalDate(2027, 4, 8)
    private val thirtiethOfNissan = LocalDate(2027, 5, 7)
    private val roshChodeshSivan = LocalDate(2027, 6, 6)

    private fun threeRoshChodesh() = byDay(roshChodeshNissan, thirtiethOfNissan, roshChodeshSivan)

    private fun Timeline.keptForRoshChodesh() = slotsKeptFor("kavua-rosh-chodesh")

    @Test
    fun threeRoshChodeshInARowOnThe30thAndOnThe1stSetAVestOfRoshChodeshOnBothItsDays() {
        // "ראתה א' ניסן ול' ניסן וא' סיון, קבעה וסת לר"ח לחוש לב' ימי ר"ח" (SSH 189:6:4, p. שצד); DTH 7:39, p. 112.
        (PresetId.bases - PresetId.CHABAD).forEach {
            val t =
                threeRoshChodesh()
                    .timeline("2027-06-07", "2027-09-30", Presets.of(it))
            assertEquals(listOf("rosh-chodesh"), t.kavuahs.map { k -> k.pattern.kind.key }, it.key)
            // 30 Sivan and 1 Tammuz; 1 Av alone, after a month of 29 days; 30 Av and 1 Elul.
            val kept = listOf("2027-07-05", "2027-07-06", "2027-08-04", "2027-09-02", "2027-09-03")
            assertEquals(kept.map { day -> "day of $day" }, t.keptForRoshChodesh(), it.key)
            assertFalse(
                t.kavuahs
                    .single()
                    .pattern.lechumra,
                it.key,
            )
        }
        // "אף אחד לא הביאו" (TK 24:35 n. 69).
        val chabad =
            threeRoshChodesh()
                .timeline("2027-06-07", "2027-09-30", Presets.of(PresetId.CHABAD))
        assertTrue(chabad.kavuahs.isEmpty())
    }

    @Test
    fun roshChodeshSetsAVestFromWhicheverOfItsDaysCameFirst() {
        // "אע"פ שבחודש אחד ר"ח בא' בחודש ובחודש אחר הוא גם בל' בחודש" (DT p. עג): 30 Nissan, 1 Sivan, 30 Sivan.
        fun keptBy(preset: PresetId) =
            byDay(thirtiethOfNissan, roshChodeshSivan, LocalDate(2027, 7, 5))
                .timeline("2027-07-06", "2027-08-10", Presets.of(preset))
                .keptForRoshChodesh()
        // Seen on the first of its two days, the second is not kept.
        assertEquals(listOf("day of 2027-08-04"), keptBy(PresetId.MORDECHAI_ELIYAHU))
        // "דוקא בראיית א' ל' א'" (NG 94:4 n. י).
        assertEquals(emptyList(), keptBy(PresetId.CHASSIDISH))
    }

    @Test
    fun noVestOfRoshChodeshIsSetByTheEvesOfItNorByOneDateNorInTwoOnahs() {
        fun kinds(h: History) =
            h
                .timeline("2027-07-07", "2027-08-10", Presets.of(PresetId.MORDECHAI_ELIYAHU))
                .kavuahs
                .map { it.pattern.kind.key }
        // "בל' ניסן, כ"ט אייר, ל' סיון, האם קבעה וסת? לא קבעה לה וסת" (DTH 7:39 n. יא, p. 112).
        assertEquals(emptyList(), kinds(byDay(thirtiethOfNissan, LocalDate(2027, 6, 5), LocalDate(2027, 7, 5))))
        // Three in a row: from 5 Nissan the count has not begun.
        assertEquals(emptyList(), kinds(byDay(LocalDate(2027, 4, 12), roshChodeshSivan, LocalDate(2027, 7, 5))))
        // The 1st each time is the vest of that date alone: "וסת החודש" (there).
        val firsts = byDay(roshChodeshNissan, LocalDate(2027, 5, 8), roshChodeshSivan, LocalDate(2027, 7, 6))
        assertEquals(listOf("hachodesh"), kinds(firsts))
        val twoOnahs =
            byDay(roshChodeshNissan, thirtiethOfNissan).apply { sighting("2027-06-05T22:00") }
        assertEquals(emptyList(), kinds(twoOnahs))
    }

    @Test
    fun threeRoshChodeshThatFitSetAVestThoughOneThatDoesNotCameJustBefore() {
        fun setOn(
            preset: PresetId,
            vararg dates: LocalDate,
        ): List<LocalDate> {
            val t = byDay(*dates).timeline("2027-08-05", "2027-12-31", Presets.of(preset))
            val set = t.kavuahs.filter { it.pattern.kind == KavuaKind.ROSH_CHODESH }.map { it.setAt }
            return dates.filter { it.at(10) in set }
        }
        val firstOfIyar = LocalDate(2027, 5, 8)
        val thirtiethOfSivan = LocalDate(2027, 7, 5)
        val firstOfAv = LocalDate(2027, 8, 4)
        // Chassidish asks for the 1st, the 30th and the 1st: here after another 1st, and after a 30th.
        assertEquals(
            listOf(roshChodeshSivan),
            setOn(
                PresetId.CHASSIDISH,
                LocalDate(2027, 3, 10),
                roshChodeshNissan,
                thirtiethOfNissan,
                roshChodeshSivan,
            ),
        )
        assertEquals(
            listOf(firstOfAv),
            setOn(PresetId.CHASSIDISH, thirtiethOfNissan, roshChodeshSivan, thirtiethOfSivan, firstOfAv),
        )
        // The others any three on both days: here after three on the 1st, a vest of that date.
        (PresetId.bases - PresetId.CHABAD - PresetId.CHASSIDISH).forEach {
            assertEquals(
                listOf(thirtiethOfSivan),
                setOn(it, roshChodeshNissan, firstOfIyar, roshChodeshSivan, thirtiethOfSivan),
                it.key,
            )
        }
    }

    @Test
    fun aVestOfRoshChodeshSetAsideComesBackWithAPeriodOnTheFirstOfItsTwoDays() {
        val rules = Presets.of(PresetId.CHASSIDISH).uprootedByPasses()
        val h = threeRoshChodesh()
        // Tammuz, Av and Elul passed; then 30 Tishrei, with Kislev and Teves of two days next.
        h.sighting("2027-10-31T10:00")
        val kept = h.timeline("2027-11-01", "2027-12-31", rules).keptForRoshChodesh()
        assertEquals(listOf("2027-11-30", "2027-12-01", "2027-12-30", "2027-12-31").map { "day of $it" }, kept)
    }

    @Test
    fun aRoshChodeshOfTwoDaysThatPassesIsOnePass() {
        val rules = Presets.of(PresetId.MORDECHAI_ELIYAHU).uprootedByPasses()
        val h = threeRoshChodesh()
        // Tammuz of two days, Av of one, Elul of two: the third pass ends with 1 Elul.
        val t = h.timeline("2027-06-07", "2027-10-10", rules)
        assertEquals("day of 2027-09-03", t.keptForRoshChodesh().last())
        assertNotNull(t.kavuahs.single().uprootedFrom)
        // A period on either day begins the count of passes again.
        h.sighting("2027-09-02T10:00")
        val seen = h.timeline("2027-09-03", "2027-10-10", rules)
        assertEquals(listOf("day of 2027-10-02"), seen.keptForRoshChodesh())
        // The first of its days still in a flow that came between, with the hefsek on it: not a pass.
        val inAFlow = threeRoshChodesh().apply { sighting("2027-06-28T10:00") }
        inAFlow.hefsek("2027-07-05T17:00")
        assertEquals(
            "day of 2027-10-02",
            inAFlow.timeline("2027-07-06", "2027-10-10", rules).keptForRoshChodesh().last(),
        )
    }

    @Test
    fun aPeriodOnTheFirstOfItsTwoDaysIsOnTheVestOfRoshChodeshAndNoChange() {
        // By R. Mordechai Willig three changes end a vest kavua: two came, and then 30 Av.
        val h = threeRoshChodesh()
        h.sightings("10:00", "2027-07-20", "2027-08-17", "2027-09-02")
        val t = h.timeline("2027-09-03", "2027-10-10", Presets.of(PresetId.MORDECHAI_WILLIG))
        assertEquals(listOf("day of 2027-10-02"), t.keptForRoshChodesh())
    }

    @Test
    fun aRoshChodeshOfTwoDaysCountsAsAPassOnlyWithABedikahOnBoth() {
        // General Ashkenazi asks for a bedikah in the onah for a pass to count.
        val h = threeRoshChodesh()
        listOf("2027-07-05", "2027-07-06", "2027-08-04", "2027-09-02").forEach { h.bedikah("${it}T12:00") }
        h.bedikah("2027-10-20T12:00")

        fun isSetAside() =
            h
                .timeline("2027-06-07", "2027-11-30", ashkenazi)
                .kavuahs
                .single()
                .uprootedBy(h.at("2027-10-20T12:00"))
        assertFalse(isSetAside())
        h.bedikah("2027-09-03T12:00")
        assertTrue(isSetAside())
    }
}
