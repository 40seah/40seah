package app.fortyseah.engine.rules

import app.fortyseah.testing.History
import app.fortyseah.testing.at
import app.fortyseah.testing.askedEachTime
import app.fortyseah.testing.customVestos
import app.fortyseah.testing.hebrewDay
import app.fortyseah.testing.kinds
import app.fortyseah.testing.onah
import app.fortyseah.testing.uprootedByPasses
import app.fortyseah.testing.vestSlots
import app.fortyseah.zmanim.plusDays
import app.fortyseah.zmanim.plusHebrewMonths
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Vest kavua as suggestions the user accepts or ignores, every kind, and the per-kavua onah beinonis switch. */
class KavuaTest {
    private val confirmAll = customVestos { it.copy(kavuaActivation = KavuaActivation.CONFIRM_ALL) }

    /** Four sightings 28 days apart (three equal intervals), all by day: a haflagah of 28 set on 25 March. */
    private fun every28Days() =
        History().apply {
            sightings("10:00", "2027-01-03", "2027-01-30", "2027-02-26", "2027-03-25")
        }

    private val firstSunday = LocalDate(2027, 1, 3)

    /** Sundays four weeks apart, four or as many as [times]: intervals of 29 days, both days counted. */
    private fun everyFourWeeks(times: Int = 4) =
        History().apply {
            sightings("10:00", List(times) { firstSunday.plusDays(it * 28) })
        }

    /** The Chassidish preset, where a pass counts with no bedikah. */
    private val passes = Presets.of(PresetId.CHASSIDISH).uprootedByPasses()

    private fun Timeline.suggestion(kind: KavuaKind) = kavuaSuggestions.single { it.kind == kind }

    @Test
    fun aSimpleHaflagahIsSetByItselfAndOfferedNothing() {
        val t = every28Days().timeline("2027-04-01", "2027-04-30")
        assertEquals(listOf(KavuaKind.HAFLAGAH), t.kavuahs.map { it.pattern.kind })
        assertTrue(t.kavuahs.single().automatic)
        assertTrue(t.kavuahs.single().cancelsOnahBeinonis)
        assertEquals(listOf("kavua-haflagah28"), t.onah("day of 2027-04-21")!!.kinds())
        assertTrue(t.kavuaSuggestions.isEmpty(), "${t.kavuaSuggestions}")
    }

    @Test
    fun theSameWeekdayIsFoundFourWeeksApartAndNotWhenItDrifts() {
        val sundays = everyFourWeeks().timeline("2027-04-01", "2027-04-30", confirmAll)
        assertEquals(4, sundays.suggestion(KavuaKind.DAY_OF_WEEK).value)
        assertEquals(29, sundays.suggestion(KavuaKind.HAFLAGAH).value)
        // 28 days counted both ends is 27 apart, so the weekday moves each time.
        val drifting = every28Days().timeline("2027-04-01", "2027-04-30", confirmAll)
        assertTrue(drifting.kavuaSuggestions.none { it.kind == KavuaKind.DAY_OF_WEEK }, "${drifting.kavuaSuggestions}")
        // The day-of-week twin of a fixed haflagah is not offered.
        assertTrue(everyFourWeeks().timeline("2027-04-01", "2027-04-30").kavuaSuggestions.isEmpty())
    }

    @Test
    fun threePeriodsOnOneWeekdayAreAVestToAcceptAndAFourthMakesItTheIntervalAlone() {
        // BB 30:1 to 30:2; SSH 189:6:2 to 3; SA 189:6 with Avnei Shoham p. רמה and Minchas Shaul p. שלג; DT p. עד.
        (PresetId.bases - PresetId.CHABAD).map(Presets::of).forEach { settings ->
            val key = settings.preset.key
            val h = everyFourWeeks(times = 3)
            val offered = h.timeline("2027-03-01", "2027-03-31", settings)
            assertTrue(offered.kavuahs.isEmpty(), key)
            val weekday = offered.suggestion(KavuaKind.DAY_OF_WEEK)
            assertEquals(4 to false, weekday.value to weekday.lechumra, key)
            h.decide(weekday, KavuaChoice.ACCEPTED)
            val set = h.timeline("2027-03-01", "2027-03-31", settings)
            assertEquals(listOf("kavua-weekday"), set.kinds("day of 2027-03-28"), key)
            assertTrue(set.kavuahs.single().cancelsOnahBeinonis, key)
            h.sighting("2027-03-28T10:00")
            val fourth = h.timeline("2027-03-28", "2027-04-30", settings)
            assertEquals(listOf("kavua-haflagah29"), fourth.kinds("day of 2027-04-25"), key)
            assertTrue(fourth.kavuahs.single { it.pattern.kind == KavuaKind.DAY_OF_WEEK }.gaveWay, key)
        }
    }

    /** Synthetic: as many Sundays four weeks apart as [days], each with its hefsek so many days later. */
    private fun sundaysWithAHefsekAfter(vararg days: Int) =
        History().apply {
            days.forEachIndexed { i, later ->
                val sunday = firstSunday.plusDays(i * 28)
                sighting("${sunday}T10:00")
                hefsek("${sunday.plusDays(later)}T15:00")
            }
        }

    @Test
    fun forChabadThreePeriodsOnOneWeekdayAreKeptLechumraUntilTheFourth() {
        // TK 24:77: only lechumra, so the onah beinonis and the haflagah stay beside it, with nothing to ask.
        val chabad = Presets.of(PresetId.CHABAD)
        val three = sundaysWithAHefsekAfter(5, 5, 5).timeline("2027-03-05", "2027-03-31", chabad)
        val weekday = three.kavuahs.single()
        assertEquals(KavuaKind.DAY_OF_WEEK to 4, weekday.pattern.kind to weekday.pattern.value)
        assertTrue(weekday.pattern.lechumra && !weekday.cancelsOnahBeinonis)
        assertTrue("kavua-weekday" in three.kinds("day of 2027-03-28"))
        assertTrue("beinonis30" in three.kinds("day of 2027-03-29"))
        assertEquals(emptyList(), three.ravQuestions())
        // TK 24:78: from the fourth the interval alone, counted by the onahs from the end of the flow.
        val fourth = sundaysWithAHefsekAfter(5, 5, 5, 5).timeline("2027-03-28", "2027-04-30", chabad)
        assertTrue(fourth.kavuahs.single { it.pattern.kind == KavuaKind.DAY_OF_WEEK }.gaveWay)
        assertEquals(listOf("kavua-haflagah46-onahs"), fourth.kinds("day of 2027-04-25"))
        // Four whose flows were not of one length: no interval in onahs, and the weekday vest in full is offered.
        val uneven = sundaysWithAHefsekAfter(5, 7, 5, 5).timeline("2027-03-28", "2027-04-30", chabad)
        assertFalse(uneven.suggestion(KavuaKind.DAY_OF_WEEK).lechumra)
    }

    @Test
    fun forChabadTheWeekdayVestIsKeptAgainBesideTheIntervalOnceAPeriodComesOnTheWeekdayAlone() {
        // "תחשוש מספק הן לווסת ההפלגה והן לווסת הסירוג" (TK 24:79, p. תרמב). The fourth flow was two days longer, so the
        // fifth Sunday, 25 April, was not onah 46 from it.
        val chabad = Presets.of(PresetId.CHABAD)
        val h = sundaysWithAHefsekAfter(5, 5, 5, 7, 6)
        val t = h.timeline("2027-05-01", "2027-05-31", chabad)
        val weekday = t.kavuahs.single { it.pattern.kind == KavuaKind.DAY_OF_WEEK }
        assertTrue(weekday.pattern.lechumra && !weekday.gaveWay && !weekday.uprootedBy(h.at("2027-05-23T10:00")))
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
        val three = sundaysWithAHefsekAfter(5, 5, 5).timeline("2027-03-05", "2027-03-31")
        h.decide(three.suggestion(KavuaKind.DAY_OF_WEEK), KavuaChoice.ACCEPTED)
        h.mikvah("2027-04-09T22:00")
        h.sighting("2027-04-11T10:00")
        h.hefsek("2027-04-15T15:00")
        h.mikvah("2027-04-22T22:00")
        h.sighting("2027-04-25T10:00")
        val t = h.timeline("2027-05-01", "2027-05-31")
        assertTrue(t.kavuahs.single { it.pattern.kind == KavuaKind.DAY_OF_WEEK }.gaveWay)
        assertTrue("kavua-weekday" !in t.kinds("day of 2027-05-23"))
    }

    @Test
    fun byTheOptionOfFourAWeekdayVestIsOfferedOnlyFromTheFourthPeriod() {
        val four =
            customVestos {
                it.copy(
                    weekdayVest = WeekdayVest.FOUR_PERIODS,
                    kavuaActivation = KavuaActivation.CONFIRM_ALL,
                )
            }

        fun offered(times: Int) =
            everyFourWeeks(times).timeline("2027-03-28", "2027-04-30", four).kavuaSuggestions.map { it.kind }
        assertTrue(KavuaKind.DAY_OF_WEEK !in offered(times = 3))
        assertTrue(KavuaKind.DAY_OF_WEEK in offered(times = 4))
    }

    @Test
    fun aFullVestKavuaFromFindingsIsFollowedByPeriodsLikeAnyOther() {
        // Synthetic: findings 28 days apart set a haflagah in full (TH 1, 8:37); three periods off it uproot it.
        val settings =
            customVestos(PresetId.OVADIA_YOSEF) {
                it.copy(kavuaUprooting = KavuaUprooting.BY_ITSELF, kavuaActivation = KavuaActivation.AUTOMATIC_SIMPLE)
            }

        fun findings() =
            History().apply {
                listOf("2027-01-03", "2027-01-30", "2027-02-26", "2027-03-25").map(LocalDate::parse).forEach { d ->
                    bloodOnBedikah("${d}T10:00")
                    hefsek("${d.plusDays(5)}T13:00")
                    mikvah("${d.plusDays(12)}T23:30")
                }
            }
        val h = findings()
        val set = h.timeline(settings, LocalDate(2027, 4, 1), LocalDate(2027, 4, 30)).kavuahs.single()
        assertTrue(set.pattern.fromFindings && !set.pattern.lechumra)
        assertTrue(set.cancelsOnahBeinonis)
        listOf("2027-04-29", "2027-06-01", "2027-07-05").forEach { h.sighting("${it}T10:00") }
        val after = h.timeline(settings, LocalDate(2027, 7, 1), LocalDate(2027, 8, 31)).kavuahs.single()
        assertNotNull(after.uprootedFrom, "uprooted by three periods off it")
        // A flow the day after a finding is that finding's period: the interval still counts from the finding.
        // So too weeks into a wait that a stain began (ADR 0129).
        for (before in listOf<History.() -> Unit>({}, { spotting("2027-04-04T10:00", ShailahOutcome.NIDDAH) })) {
            val flow =
                findings().apply {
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
        val t = h.timeline("2027-04-28", "2027-05-31", askedEachTime(RavQuestion.WEEKDAY_VEST))
        assertTrue(t.kavuahs.single { it.pattern.kind == KavuaKind.DAY_OF_WEEK }.run { pattern.lechumra && gaveWay })
        assertEquals(emptyList(), t.kinds("day of 2027-05-23"))
        assertEquals(listOf("kavua-haflagah29"), t.kinds("day of 2027-05-26"))
    }

    @Test
    fun withinThe24MonthsAWeekdayVestStaysBesideTheIntervalItsFourthPeriodSets() {
        // Both are kept only lechumra then (BB 22 s.k. יב), so neither gives way to the other.
        val h = everyFourWeeks().apply { add(EntryType.BIRTH, "2026-11-01T10:00") }
        val kept = h.timeline("2027-04-01", "2027-04-30").kavuahs
        assertEquals(setOf(KavuaKind.DAY_OF_WEEK, KavuaKind.HAFLAGAH), kept.map { it.pattern.kind }.toSet())
        assertTrue(kept.all { it.pattern.lechumra && !it.gaveWay }, "$kept")
    }

    @Test
    fun bloodOnABedikahThreeTimesOnOneDateSetsAVestKavuaInFull() {
        // Synthetic: blood on a bedikah on 10 Shevat, 10 Adar I and 10 Adar II 5787 (BB 10:7, "כמו בראיה גמורה").
        val first = LocalDate(2027, 1, 18)
        val h = History()
        (0..2).map { first.plusHebrewMonths(it) }.forEach { d ->
            h.bloodOnBedikah("${d}T10:00")
            h.hefsek("${d.plusDays(5)}T13:00")
            h.mikvah("${d.plusDays(12)}T23:30")
        }
        val fourth = first.plusHebrewMonths(3)
        val t = h.timeline("$fourth", "$fourth")
        assertEquals(listOf("kavua-hachodesh10"), t.kinds("day of $fourth"))
        val kavua = t.kavuahs.single()
        assertNull(kavua.pattern.lechumraBy)
        assertTrue(kavua.cancelsOnahBeinonis)
        // By the stricter option it is kept lechumra, cancelling nothing.
        val lechumra = customVestos { it.copy(findingsSetAVest = FindingsSetAVest.LECHUMRA) }
        val stricter = h.timeline(lechumra, fourth, fourth).kavuahs.single()
        assertEquals(RavQuestion.FINDINGS_SET_A_VEST, stricter.pattern.lechumraBy)
        assertFalse(stricter.cancelsOnahBeinonis)
        val noVest = customVestos { it.copy(findingsSetAVest = FindingsSetAVest.NO_VEST) }
        assertTrue(h.timeline(noVest, fourth, fourth).kinds("day of $fourth").isEmpty())
    }

    @Test
    fun withConfirmAllAPatternIsOnlyASuggestionUntilAccepted() {
        val h = every28Days()
        val before = h.timeline("2027-04-01", "2027-04-30", confirmAll)
        assertTrue(before.kavuahs.isEmpty())
        val haflagah = before.suggestion(KavuaKind.HAFLAGAH)
        assertEquals(listOf("sighting-1", "sighting-2", "sighting-3", "sighting-4"), haflagah.sightingIds)
        // Not a kavua yet: the ordinary haflagah and onah beinonis are kept.
        assertEquals(listOf("haflagah28"), before.onah("day of 2027-04-21")!!.kinds())
        assertTrue("beinonis30" in before.onah("day of 2027-04-23")!!.kinds())

        h.decide(haflagah, KavuaChoice.ACCEPTED)
        val after = h.timeline("2027-04-01", "2027-04-30", confirmAll)
        assertEquals(listOf("kavua-haflagah28"), after.onah("day of 2027-04-21")!!.kinds())
        assertFalse(after.kavuahs.single().automatic)
        assertTrue("beinonis30" !in after.kinds("day of 2027-04-23"), "a kavua cancels onah beinonis")
        assertTrue(after.kavuaSuggestions.isEmpty())
    }

    @Test
    fun anIgnoredPatternIsNotOfferedAgainAndAnIgnoredSimpleOneIsNotSet() {
        val h = every28Days()
        val haflagah = h.timeline("2027-04-01", "2027-04-30", confirmAll).suggestion(KavuaKind.HAFLAGAH)
        h.decide(haflagah, KavuaChoice.IGNORED)
        assertTrue(h.timeline("2027-04-01", "2027-04-30", confirmAll).kavuaSuggestions.none { it == haflagah })
        val standard = h.timeline("2027-04-01", "2027-04-30")
        assertTrue(standard.kavuahs.isEmpty(), "ignoring a simple kavua stops it being set by itself")
        // A fifth matching sighting continues the same pattern, which stays ignored.
        h.sighting("2027-04-21T10:00")
        assertTrue(h.timeline("2027-05-01", "2027-05-31").kavuahs.isEmpty())
    }

    @Test
    fun eachKavuaHasItsOwnOnahBeinonisSwitch() {
        val h = every28Days()
        val haflagah = h.timeline("2027-04-01", "2027-04-30", confirmAll).suggestion(KavuaKind.HAFLAGAH)
        h.decide(haflagah, KavuaChoice.ACCEPTED, cancelsOnahBeinonis = false)
        val t = h.timeline("2027-04-01", "2027-04-30", confirmAll)
        assertFalse(t.kavuahs.single().cancelsOnahBeinonis)
        assertTrue("beinonis30" in t.onah("day of 2027-04-23")!!.kinds())
        // With no switch of its own, a kavua cancels onah beinonis (Code of Jewish Family Purity, p. 79).
        assertTrue(
            every28Days()
                .timeline("2027-04-01", "2027-04-30")
                .kavuahs
                .single()
                .cancelsOnahBeinonis,
        )
    }

    @Test
    fun dilugHaflagahStepsTheInterval() {
        // Intervals of 26, 27 and 28 days: the next is 29.
        val h = History().apply { sightings("10:00", "2027-01-03", "2027-01-28", "2027-02-23", "2027-03-22") }
        val dilug = h.timeline("2027-04-01", "2027-04-30").suggestion(KavuaKind.DILUG_HAFLAGAH)
        assertEquals(26, dilug.value)
        assertEquals(1, dilug.step)
        h.decide(dilug, KavuaChoice.ACCEPTED)
        val t = h.timeline("2027-04-01", "2027-04-30")
        assertEquals(listOf("kavua-dilug-haflagah"), t.onah("day of 2027-04-19")!!.kinds())
        // The period that set it sets no other vest.
        assertNull(t.onah("day of 2027-04-18"))
    }

    @Test
    fun dilugYomHachodeshStepsTheDateEachMonth() {
        val first = hebrewDay(5, LocalDate(2027, 1, 1))
        val dates = (0..2).map { first.plusHebrewMonths(it).plusDays(it) }
        val h = History().apply { sightings("10:00", dates) }
        val dilug = h.timeline("$first", "${dates.last()}").suggestion(KavuaKind.DILUG_YOM_HACHODESH)
        assertEquals(5, dilug.value)
        assertEquals(1, dilug.step)
        h.decide(dilug, KavuaChoice.ACCEPTED)
        val next = dates.last().plusHebrewMonths(1).plusDays(1) // the 8th of the next month
        val t = h.timeline("$next", "$next")
        assertEquals(listOf("kavua-dilug-hachodesh"), t.onah("day of $next")!!.kinds())
    }

    @Test
    fun sirugIsTheSameDateEverySecondMonth() {
        val first = hebrewDay(10, LocalDate(2027, 1, 1))
        val dates = (0..2).map { first.plusHebrewMonths(it * 2) }
        val h = History().apply { sightings("10:00", dates) }
        val sirug = h.timeline("$first", "${dates.last()}").suggestion(KavuaKind.SIRUG)
        assertEquals(10, sirug.value)
        h.decide(sirug, KavuaChoice.ACCEPTED)
        val next = dates.last().plusHebrewMonths(2)
        val skipped = dates.last().plusHebrewMonths(1)
        val t = h.timeline("$skipped", "$next")
        assertTrue("kavua-sirug" in t.onah("day of $next")!!.kinds())
        assertTrue(
            t
                .onah("day of $skipped")
                ?.kinds()
                .orEmpty()
                .none { it == "kavua-sirug" },
        )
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
        assertEquals(listOf("haflagah:31:0:day:sighting-1"), t.kavuahs.map { it.pattern.key })
        assertEquals(listOf("kavua-haflagah31"), t.kinds("day of 2027-08-17"))
    }

    @Test
    fun anIntervalKavuaNeedsTheFirstSightingInTheSameOnahToo() {
        // 28 days each time, by day, but the first at night: no kavua (SA 189:13).
        val h = History()
        h.sighting("2027-01-03T03:00")
        h.sightings("10:00", "2027-01-30", "2027-02-26", "2027-03-25")
        val t = h.timeline("2027-01-01", "2027-04-30")
        assertTrue(t.kavuahs.isEmpty() && t.kavuaSuggestions.none { it.kind == KavuaKind.HAFLAGAH })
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
        assertTrue(kavua.pattern.lechumra && !kavua.cancelsOnahBeinonis)
        assertTrue("kavua-equal-onahs" in t.kinds("night of 2027-04-22"))
        // Beside it, the vestos of every period, and nothing to ask.
        assertTrue("haflagah28" in t.kinds("day of 2027-04-22") && "beinonis30" in t.kinds("day of 2027-04-24"))
        assertTrue(t.kavuaSuggestions.isEmpty() && t.flags.none { it.question != null }, "${t.flags}")
        // Never kept before it is set, nor for a minhag that counts days alone.
        val three = every56Onahs(times = 3).timeline("2027-02-28", "2027-04-15", ashkenazi)
        assertTrue(three.kavuahs.isEmpty())
        PresetId.bases.filter { PresetId.GENERAL_ASHKENAZI !in listOf(it, it.root) }.forEach {
            val theirs = every56Onahs(times = 4).timeline("2027-03-27", "2027-04-30", Presets.of(it))
            assertTrue(theirs.kavuahs.isEmpty() && theirs.kavuaSuggestions.isEmpty(), it.key)
        }
    }

    @Test
    fun forChabadEqualIntervalsInOnahsSetAVestInFullThoughTheFirstPeriodWasInTheOtherOnah() {
        // "רק כאשר כל שלושת ההפלגות ... תהיינה באותו מספר עונות" (TK 24:47, p. תרכד), as SAH 189 s.k. 36: the first by
        // night, then three by day, each in onah 46 from the night after the hefsek.
        val h = History()
        h.sighting("2027-01-03T03:00")
        h.hefsek("2027-01-07T16:00")
        for (day in listOf("2027-01-30", "2027-02-26", "2027-03-25").map(LocalDate::parse)) {
            h.sighting("${day}T10:00")
            h.hefsek("${day.plusDays(4)}T16:00")
        }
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
        assertTrue(aside.onahs.none { "kavua-equal-onahs" in it.kinds() })
        // Onah 56 from 3 July by day is the night after 30 July; onah 56 from then is the day of 27 August.
        h.sighting("2027-07-30T22:00")
        val back = h.timeline("2027-07-31", "2027-08-31", passes)
        assertNull(back.kavuahs.single().uprootedFrom)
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
        val back = missedAndSeenAgain().timeline("2027-06-18", "2027-07-31", passes)
        assertEquals(listOf("kavua-haflagah20"), back.kinds("day of 2027-07-06"))
        assertNull(back.kavuahs.single().uprootedFrom)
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
        assertNull(t.kavuahs.single().uprootedFrom)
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
        assertNull(t.kavuahs.single().uprootedFrom)
        assertEquals(listOf("kavua-haflagah28"), t.kinds("day of 2027-07-11"))
        assertTrue(t.onahs.none { onah -> onah.kinds().any { it.startsWith("beinonis") } })
    }

    /** A kavua on the 15th: 15 Sivan, 15 Tammuz and 15 Av 5787, by day. */
    private fun onThe15th() = History().apply { sightings("10:00", "2027-06-20", "2027-07-20", "2027-08-18") }

    /** Then periods on 20 Elul, 22 Tishrei and 19 Cheshvan miss the 15th three times, and one comes on 15 Kislev. */
    private fun missedThe15thAndSeenAgain() =
        onThe15th().apply { sightings("10:00", "2027-09-22", "2027-10-23", "2027-11-19", "2027-12-15") }

    /** Or periods on 13 Elul, 14 Tishrei and 13 Cheshvan, each still flowing on the 15th (p. 91). */
    private fun soonerThanThe15th() = onThe15th().apply { sightings("10:00", "2027-09-15", "2027-10-15", "2027-11-13") }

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
        // The accepted dilug of 26, 27 and 28 days misses three times (33, 36 and 34 days), then a period comes
        // on its next step, 29 days: it stays set aside.
        val h = History().apply { sightings("10:00", "2027-01-03", "2027-01-28", "2027-02-23", "2027-03-22") }
        h.decide(h.timeline("2027-04-01", "2027-04-30").suggestion(KavuaKind.DILUG_HAFLAGAH), KavuaChoice.ACCEPTED)
        h.sightings("10:00", "2027-04-23", "2027-05-28", "2027-06-30", "2027-07-28")
        val t = h.timeline("2027-07-29", "2027-08-31", passes)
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
    fun aPatternKeyIsStableAsTheRunGrows() {
        val h = every28Days()
        val key = h.timeline("2027-04-01", "2027-04-30", confirmAll).suggestion(KavuaKind.HAFLAGAH).key
        h.sighting("2027-04-21T10:00")
        assertEquals(key, h.timeline("2027-05-01", "2027-05-31", confirmAll).suggestion(KavuaKind.HAFLAGAH).key)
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
        assertEquals(10, t.suggestion(KavuaKind.SIRUG).value)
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

    /** Whether the one vest kavua of [settings], or the one of [kind], is set aside by the entries at [time]. */
    private fun History.isSetAsideBy(
        time: String,
        settings: HalachicSettings = gone,
        kind: KavuaKind? = null,
    ): Boolean =
        timeline(time.take(10), time.take(10), settings)
            .kavuahs
            .single { kind == null || (it.pattern.kind == kind && !it.pattern.lechumra) }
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
        val findings = goneNeedingABedikah { it.copy(findingsSetAVest = FindingsSetAVest.FULL) }.uprootedByPasses()
        val h = History()
        for (month in listOf("2027-01-03", "2027-01-30", "2027-02-26", "2027-03-25").map(LocalDate::parse)) {
            h.bloodOnBedikah("${month}T10:00")
            h.hefsek("${month.plusDays(4)}T13:00")
            h.mikvah("${month.plusDays(11)}T23:30")
        }
        for (day in listOf(21, 25, 26, 27)) h.bloodOnBedikah("2027-04-${day}T10:00")
        assertFalse(h.isSetAsideBy("2027-04-28T10:00", findings))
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

        fun period(
            date: String,
            hefsek: Boolean = true,
        ) {
            h.sighting("2027-${date}T10:00")
            if (hefsek) h.hefsek("${LocalDate.parse("2027-$date").plusDays(4)}T13:00")
        }
        // Every 28 days; then two later, one on it but for bleeding again, and one later, which sets it aside.
        for (date in listOf("01-03", "01-30", "02-26", "03-25", "04-30", "06-05", "06-13", "07-02")) period(date)
        period("08-10", hefsek = false)
        assertTrue(h.isSetAsideBy("2027-08-10T10:00", inOnahs))
        // Two with no hefsek before them, and one on it.
        period("09-05", hefsek = false)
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
        h.sightings("10:00", "2027-05-18", "2027-06-03", "2027-06-20")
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
    fun everyKindOfVestKavuaIsGoneAfterThreeSoonerPeriods() {
        fun check(
            kind: KavuaKind,
            set: List<LocalDate>,
        ) {
            val h = History().apply { sightings("10:00", set) }
            h.decide(h.timeline("${set.last()}", "${set.last()}", confirmAll).suggestion(kind), KavuaChoice.ACCEPTED)
            val sooner = listOf(15, 32, 48).map { set.last().plusDays(it) }
            h.sightings("10:00", sooner.take(2))
            assertFalse(h.isSetAsideBy("${sooner[1]}T10:00", goneNeedsBedikah, kind), "$kind after two")
            h.sighting("${sooner[2]}T10:00")
            assertTrue(h.isSetAsideBy("${sooner[2]}T10:00", goneNeedsBedikah, kind), "$kind after three")
        }

        fun dates(vararg days: String) = days.map(LocalDate::parse)
        check(KavuaKind.DILUG_HAFLAGAH, dates("2027-01-03", "2027-01-28", "2027-02-23", "2027-03-22"))
        check(KavuaKind.DAY_OF_WEEK, dates("2027-01-03", "2027-01-31", "2027-02-28"))
        val fifth = hebrewDay(5, LocalDate(2027, 1, 1))
        check(KavuaKind.DILUG_YOM_HACHODESH, (0..2).map { fifth.plusHebrewMonths(it).plusDays(it) })
        check(KavuaKind.SIRUG, (0..2).map { fifth.plusHebrewMonths(it * 2) })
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
        fun sirug() =
            History().apply {
                on(date(0), date(1, 2), date(2), date(3, 3), date(4))
                decide(timeline("$nisan", "${date(5)}").suggestion(KavuaKind.SIRUG), KavuaChoice.ACCEPTED)
            }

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

    private fun byDay(vararg dates: LocalDate) = History().apply { sightings("10:00", dates.toList()) }

    private fun Timeline.keptForRoshChodesh() = onahs.filter { "kavua-rosh-chodesh" in it.kinds() }.map { "${it.slot}" }

    @Test
    fun threeRoshChodeshInARowOnThe30thAndOnThe1stSetAVestOfRoshChodeshOnBothItsDays() {
        // "ראתה א' ניסן ול' ניסן וא' סיון, קבעה וסת לר"ח לחוש לב' ימי ר"ח" (SSH 189:6:4, p. שצד); DTH 7:39, p. 112.
        (PresetId.bases - PresetId.CHABAD).forEach {
            val t =
                byDay(roshChodeshNissan, thirtiethOfNissan, roshChodeshSivan)
                    .timeline("2027-06-07", "2027-09-30", Presets.of(it))
            assertEquals(listOf("rosh-chodesh"), t.kavuahs.map { k -> k.pattern.kind.key }, it.key)
            // 30 Sivan and 1 Tammuz; 1 Av alone, after a month of 29 days; 30 Av and 1 Elul.
            val kept = listOf("2027-07-05", "2027-07-06", "2027-08-04", "2027-09-02", "2027-09-03")
            assertEquals(kept.map { day -> "day of $day" }, t.keptForRoshChodesh(), it.key)
            assertTrue(t.kavuahs.single().cancelsOnahBeinonis && t.kavuaSuggestions.isEmpty(), it.key)
        }
        // "אף אחד לא הביאו" (TK 24:35 n. 69).
        val chabad =
            byDay(roshChodeshNissan, thirtiethOfNissan, roshChodeshSivan)
                .timeline("2027-06-07", "2027-09-30", Presets.of(PresetId.CHABAD))
        assertTrue(chabad.kavuahs.isEmpty() && chabad.kavuaSuggestions.isEmpty())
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
                .let { t -> (t.kavuahs.map { it.pattern } + t.kavuaSuggestions).map { it.kind.key } }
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
        val h = byDay(roshChodeshNissan, thirtiethOfNissan, roshChodeshSivan)
        // Tammuz, Av and Elul passed; then 30 Tishrei, with Kislev and Teves of two days next.
        h.sighting("2027-10-31T10:00")
        val kept = h.timeline("2027-11-01", "2027-12-31", rules).keptForRoshChodesh()
        assertEquals(listOf("2027-11-30", "2027-12-01", "2027-12-30", "2027-12-31").map { "day of $it" }, kept)
    }

    @Test
    fun aRoshChodeshOfTwoDaysThatPassesIsOnePass() {
        val rules = Presets.of(PresetId.MORDECHAI_ELIYAHU).uprootedByPasses()
        val h = byDay(roshChodeshNissan, thirtiethOfNissan, roshChodeshSivan)
        // Tammuz of two days, Av of one, Elul of two: the third pass ends with 1 Elul.
        val t = h.timeline("2027-06-07", "2027-10-10", rules)
        assertEquals("day of 2027-09-03", t.keptForRoshChodesh().last())
        assertNotNull(t.kavuahs.single().uprootedFrom)
        // A period on either day begins the count of passes again.
        h.sighting("2027-09-02T10:00")
        val seen = h.timeline("2027-09-03", "2027-10-10", rules)
        assertEquals(listOf("day of 2027-10-02"), seen.keptForRoshChodesh())
        // The first of its days still in a flow that came between, with the hefsek on it: not a pass.
        val inAFlow = byDay(roshChodeshNissan, thirtiethOfNissan, roshChodeshSivan, LocalDate(2027, 6, 28))
        inAFlow.hefsek("2027-07-05T17:00")
        assertEquals(
            "day of 2027-10-02",
            inAFlow.timeline("2027-07-06", "2027-10-10", rules).keptForRoshChodesh().last(),
        )
    }

    @Test
    fun aPeriodOnTheFirstOfItsTwoDaysIsOnTheVestOfRoshChodeshAndNoChange() {
        // By R. Mordechai Willig three changes end a vest kavua: two came, and then 30 Av.
        val h = byDay(roshChodeshNissan, thirtiethOfNissan, roshChodeshSivan)
        h.sightings("10:00", "2027-07-20", "2027-08-17", "2027-09-02")
        val t = h.timeline("2027-09-03", "2027-10-10", Presets.of(PresetId.MORDECHAI_WILLIG))
        assertEquals(listOf("day of 2027-10-02"), t.keptForRoshChodesh())
    }

    @Test
    fun aRoshChodeshOfTwoDaysCountsAsAPassOnlyWithABedikahOnBoth() {
        // General Ashkenazi asks for a bedikah in the onah for a pass to count.
        val h = byDay(roshChodeshNissan, thirtiethOfNissan, roshChodeshSivan)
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
