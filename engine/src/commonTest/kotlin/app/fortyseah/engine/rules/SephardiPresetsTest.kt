package app.fortyseah.engine.rules

import app.fortyseah.engine.facts.Occasion
import app.fortyseah.engine.facts.OnahReason
import app.fortyseah.engine.facts.RestState
import app.fortyseah.engine.facts.StatusLine
import app.fortyseah.engine.facts.Tone
import app.fortyseah.testing.History
import app.fortyseah.testing.customSeparation
import app.fortyseah.testing.customVestos
import app.fortyseah.testing.findings
import app.fortyseah.testing.flagKinds
import app.fortyseah.testing.hebrewDay
import app.fortyseah.testing.kinds
import app.fortyseah.testing.mikvahNightDate
import app.fortyseah.testing.onah
import app.fortyseah.testing.rulesUnlike
import app.fortyseah.testing.slots
import app.fortyseah.testing.slotsKeptFor
import app.fortyseah.testing.tenthsFromShevat
import app.fortyseah.testing.uprootedByPasses
import app.fortyseah.testing.vestSlots
import app.fortyseah.zmanim.plusDays
import app.fortyseah.zmanim.plusHebrewMonths
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The Shulchan Aruch root, R. Ovadia Yosef and R. Mordechai Eliyahu, each override and each new option,
 * on synthetic histories in Brooklyn. Sources are in docs/presets.
 */
private const val DATE_KAVUA = "kavua-hachodesh10"

class SephardiPresetsTest {
    private val root = Presets.of(PresetId.SHULCHAN_ARUCH)
    private val roy = Presets.of(PresetId.OVADIA_YOSEF)
    private val rme = Presets.of(PresetId.MORDECHAI_ELIYAHU)

    @Test
    fun aPresetFollowsItsOwnPosekOnBedikosAndVestKavua() {
        // A vest kavua uprooted only with a bedikah (THK 16:9; DT p. ע), and R. Ovadia Yosef's three bedikah findings a
        // full vest kavua (TH 1, 8:37).
        assertEquals(KavuaUprooting.STANDS_WITH_NO_BEDIKAH, roy.vestos.kavuaUprooting)
        assertEquals(KavuaUprooting.NEEDS_BEDIKAH, rme.vestos.kavuaUprooting)
        assertEquals(FindingsSetAVest.FULL, roy.vestos.findingsSetAVest)
    }

    @Test
    fun forROvadiaYosefAVestKavuaPassedWithNoBedikahStillKeepsOnahBeinonisOff() {
        // Synthetic: a vest kavua of 26 days, due by day on 3 January. Not uprooted (THK 16:9), so it alone is kept (16:11).
        fun beinonisAfter(
            bedikah: String,
            preset: HalachicSettings,
        ): Boolean {
            val h = History()
            listOf("2026-09-25", "2026-10-20", "2026-11-14", "2026-12-09").forEach { h.sighting("${it}T10:00") }
            h.bedikah(bedikah)
            val t = h.timeline("2027-01-01", "2027-01-31", preset)
            assertTrue("kavua-haflagah26" in t.kinds("day of 2027-01-03"))
            return "beinonis30" in t.kinds("day of 2027-01-07")
        }
        assertFalse(beinonisAfter("2027-01-04T10:00", roy), "after the onah")
        assertFalse(beinonisAfter("2027-01-03T12:00", roy), "in the onah")
        assertTrue(beinonisAfter("2027-01-04T10:00", root), "as before for the root")
    }

    @Test
    fun forRMordechaiEliyahuThreeFindingsAskOnlyForABedikahOnThatDay() {
        // "צריכה לבדוק את עצמה כשיבוא שוב אותו היום, ואם תהיה נקיה תהא מותרת" (DT p. כח).
        val h = findings(tenthsFromShevat(3))
        val fourth = tenthsFromShevat(4).last()
        val t = h.timeline("$fourth", "$fourth", rme)
        assertEquals(emptyList(), t.slots())
        assertEquals("day of $fourth" to true, t.checks.single().run { slot.toString() to bedikahMissing })
        assertEquals(emptyList(), t.ravQuestions())
        assertTrue(
            t.kavuahs
                .single()
                .pattern.bedikahAlone,
        )

        fun lines(at: String) = h.todayView("${fourth}T$at", rme).lines
        assertNull(h.status("${fourth}T10:00", rme).separatedBy)
        assertTrue(StatusLine.BedikahFirst in lines("10:00"))
        assertTrue(StatusLine.BedikahFirst !in lines("22:00"), "its onah is over")

        // She is permitted only once it is clean, so no days are counted under the word.
        fun word(at: String) = h.todayView("${fourth}T$at", rme).run { Triple(tone, afterBedikah, permittedDays) }
        assertEquals(Triple(Tone.PERMITTED, true, null), word("10:00"))
        assertFalse(word("22:00").second)
        val snapshot = h.snapshot(h.at("${fourth.plusDays(-1)}T12:00"), rme)
        val occasions = snapshot.occasions(days = 9)
        val asked = occasions.filterIsInstance<Occasion.BedikahAfterOnah>().first()
        assertEquals(
            t.checks.single().run { Triple(told.start, end, true) },
            Triple(asked.at, asked.ends, asked.inOnah),
        )
        // It is on Shabbos, so the note before that Shabbos has it, and the last days' of Pesach do not.
        val rests = occasions.filterIsInstance<Occasion.Rest>()
        assertEquals(RestState.AllPermitted to t.checks.single().told, rests.first().run { state to bedikahIn })
        assertTrue(rests.size > 1 && rests.drop(1).all { it.bedikahIn == null })
        assertEquals(listOf(true), snapshot.day(fourth).onahs.map { it.bedikahAlone })
        // While a shailah waits, a clean bedikah would not make her permitted.
        assertTrue(
            StatusLine.BedikahFirst !in
                findings(tenthsFromShevat(3)).run {
                    shailah("${fourth}T09:00")
                    todayView("${fourth}T10:00", rme).lines
                },
        )
        // Clean, there is nothing more to ask.
        h.bedikah("${fourth}T11:00")
        assertTrue(StatusLine.BedikahFirst !in lines("12:00"))
        assertEquals(null, h.snapshot(h.at("${fourth}T12:00"), rme).today.afterOnah)
    }

    @Test
    fun aBedikahOnThatDayIsAskedOnlyOnceSheIsPermitted() {
        val fourth = tenthsFromShevat(4).last()

        fun asked(
            findingsAt: String = "10:00",
            at: String = findingsAt,
            more: History.() -> Unit = {},
        ) = findings(tenthsFromShevat(3), findingsAt).apply(more).run {
            val snapshot = snapshot(at("${fourth}T$at"), rme)
            val bedikah = snapshot.occasions(days = 1).filterIsInstance<Occasion.BedikahAfterOnah>().firstOrNull()
            (snapshot.today.afterOnah != null) to bedikah?.takeIf { it.inOnah && it.at < at("${fourth}T23:59") }?.bestOn
        }
        // By day, best in the morning; by night, as the night begins.
        assertEquals(true to fourth, asked())
        assertEquals(true to null, asked("23:00"))
        // Its day has not come, or a period came on it, and there is no more to find out.
        assertEquals(false to fourth, asked(at = "06:00"))
        assertEquals(false to null, asked { sighting("${fourth}T09:00") })
        // The night of her mikvah, only once she has been to it.
        val lastPeriod: History.() -> Unit = {
            sighting("${fourth.plusDays(-12)}T09:00")
            hefsek("${fourth.plusDays(-7)}T13:00")
        }
        assertEquals(false to null, asked("23:00", more = lastPeriod))
        assertEquals(
            true to null,
            asked("23:00") {
                lastPeriod()
                mikvah("${fourth}T22:00")
            },
        )
    }

    @Test
    fun aDayThatAsksOnlyForABedikahIsOnlyThatWhereNoOtherVestIsKept() {
        // A period on 10 Nissan, with 10 Iyar its yom hachodesh: that onah is kept, and its own bedikah asked after it.
        val h = findings(tenthsFromShevat(3))
        val (_, _, _, fourth, fifth) = tenthsFromShevat(5)
        h.sighting("${fourth}T10:00")
        h.hefsek("${fourth.plusDays(5)}T13:00")
        h.mikvah("${fourth.plusDays(12)}T23:30")
        val t = h.timeline("$fifth", "$fifth", rme)
        assertTrue("hachodesh" in t.kinds("day of $fifth"))
        assertEquals(emptyList(), t.checks)
    }

    @Test
    fun aBedikahOnThatDayIsAskedForTooWhereAnotherOnahIsKept() {
        // The flow of the third finding begins that night, so 10 Nissan is the onah before its day 30.
        val (_, _, third, fourth) = tenthsFromShevat(4)
        val h = findings(tenthsFromShevat(3)).apply { sighting("${third}T22:00") }

        fun onah() = h.timeline("$fourth", "$fourth", rme).onah("day of $fourth")!!
        assertEquals(listOf("or-zarua", DATE_KAVUA), onah().kinds())
        assertEquals(BedikahOnOnah.REQUIRED, onah().bedikah)
        assertEquals(SeparatedBy.ONAH, h.status("${fourth}T10:00", rme).separatedBy)
        // It names why she is apart: not the vest that asks only for a bedikah.
        val times = h.todayView("${fourth}T10:00", rme).lines[1] as StatusLine.OnahTimes
        assertEquals(OnahReason.OR_ZARUA, times.reason)
        h.bedikah("${fourth}T11:00")
        assertNotNull(onah().bedikahAt)
        // The night before day 30 is her mikvah night, which that onah does not take, and the third finding's date.
        val onMikvahNight =
            findings(tenthsFromShevat(3), "23:00").apply {
                sighting("${third.plusDays(1)}T10:00")
                sighting("${fourth.plusDays(-12)}T09:00", countsForVestos = false)
                hefsek("${fourth.plusDays(-7)}T13:00")
                mikvah("${fourth}T22:00")
            }
        val t = onMikvahNight.timeline("$fourth", "${fourth.plusDays(1)}", rme)
        assertEquals(listOf("night of $fourth"), t.checks.map { it.slot.toString() })
        assertEquals(listOf("day of ${fourth.plusDays(1)}"), t.slots())
    }

    @Test
    fun theChildrenChangeOnlyTheirOverrides() {
        fun overrides(child: HalachicSettings) = child.rulesUnlike(root).keys
        assertEquals(
            setOf(
                "separation.yom-tov-for-a-visitor",
                "separation.hefsek-after-sunset",
                "separation.bedikah-after-sunset",
                "vestos.onah-after-travel",
                "vestos.long-cycles",
                "vestos.yom-hachodesh-after-new-flow",
                "vestos.kavua-uprooting",
                "vestos.kavua-with-no-period",
                "vestos.during-the-onah",
                "vestos.kavua-after-birth",
                "vestos.bedikah-blood",
                "vestos.findings-set-a-vest",
            ),
            overrides(roy),
        )
        assertEquals(
            setOf(
                "separation.hefsek-earliest-day",
                "separation.bedikah-after-sunset",
                "separation.missed-bedikah-day",
                "vestos.onah-after-travel",
                "vestos.onah-before-beinonis",
                "vestos.long-cycles",
                "vestos.long-cycles-after-a-pause",
                "vestos.beinonis-bedikah",
                "vestos.or-zarua-vestos",
                "vestos.or-zarua-on-mikvah-night",
                "vestos.during-the-onah",
                "vestos.kavua-after-birth",
                "vestos.bedikah-blood",
                "vestos.findings-set-a-vest",
                "vestos.beinonis-in-early-pregnancy",
            ),
            overrides(rme),
        )
        listOf(root, roy, rme).forEach { preset ->
            assertEquals(preset.preset, preset.base)
            assertEquals(preset, SettingsCodec.decode(mapOf(SettingsCodec.PRESET to preset.preset.key)))
        }
    }

    // ---- The Shulchan Aruch root -------------------------------------------------------------------------

    @Test
    fun aNightOnsetKeepsOnlyTheNightOfDay30() {
        // Night of 3 Jan (the Hebrew day of 4 Jan): day 30 is 2 Feb; no Or Zarua onah, no day 31 (SA 189:1, 184:2).
        val t = History().apply { sighting("2027-01-03T22:00") }.timeline("2027-01-25", "2027-02-10", root)
        assertEquals(listOf("night of 2027-02-01"), t.slots())
        assertEquals(listOf("beinonis30", "hachodesh"), t.kinds("night of 2027-02-01"))
    }

    @Test
    fun aShorterCycleUprootsALongerInterval() {
        // Intervals of 31, then 26: the root keeps only the 26 (Shach 189:31); Chassidish keeps the 31 as well.
        val h = History().apply { sightings("10:00", "2027-01-03", "2027-02-02", "2027-02-27") }
        val t = h.timeline("2027-03-01", "2027-04-10", root)
        assertEquals(listOf("haflagah26"), t.kinds("day of 2027-03-24"))
        assertEquals(listOf("hachodesh"), t.kinds("day of 2027-03-29"))
        assertTrue("haflagah31" in h.timeline("2027-03-01", "2027-04-10").kinds("day of 2027-03-29"))
    }

    @Test
    fun theDateOfAnEarlierFlowIsStillKeptOnceAfterANewFlow() {
        // 24 Teves, then a flow on 16 Shevat: 24 Shevat (1 Feb) is still kept by the root (Rema 189:13), not by R.
        // Ovadia Yosef, who keeps only the latest date (YT 189:2).
        val h = History().apply { sightings("10:00", "2027-01-03", "2027-01-25") }
        assertEquals(listOf("hachodesh"), h.timeline("2027-01-26", "2027-03-01", root).kinds("day of 2027-02-01"))
        assertEquals(emptyList(), h.timeline("2027-01-26", "2027-03-01", roy).kinds("day of 2027-02-01"))
        assertEquals(listOf("hachodesh"), h.timeline("2027-01-26", "2027-03-01", roy).kinds("day of 2027-02-24"))
    }

    @Test
    fun theHefsekIsOnDay4ForTheRootAndROvadiaYosefAndDay5ForRMordechaiEliyahu() {
        val h = History().apply { sighting("2027-01-03T22:00") }

        fun earliest(settings: HalachicSettings) =
            h
                .timeline("2027-01-04", "2027-01-04", settings)
                .cycles
                .single()
                .earliestHefsekDate
        assertEquals(LocalDate.parse("2027-01-07"), earliest(root))
        assertEquals(LocalDate.parse("2027-01-07"), earliest(roy))
        assertEquals(LocalDate.parse("2027-01-08"), earliest(rme))
        assertEquals(LocalDate.parse("2027-01-08"), earliest(Presets.of(PresetId.CHASSIDISH)))
    }

    @Test
    fun bloodOnABedikahIsTheOnsetForTheRootAndSetsNoVestForRMordechaiEliyahu() {
        // A bedikah finds blood on 3 Jan and the flow comes on 4 Jan: day 30 counts from the bedikah (SA 190:54), but
        // from the flow for R. Mordechai Eliyahu (DT pp. 36 to 37).
        val h = History().apply { bloodOnBedikah("2027-01-03T10:00").also { sighting("2027-01-04T08:00") } }
        assertEquals(listOf("day of 2027-02-01"), h.timeline("2027-01-30", "2027-02-05", root).slots())
        assertEquals(listOf("day of 2027-02-02"), h.timeline("2027-01-30", "2027-02-05", rme).vestSlots())
    }

    @Test
    fun theOnahBeinonisBedikahIsOnceInTheOnahKept() {
        // One bedikah on the day of day 30 permits her under the root; R. Mordechai Eliyahu needs two (DTH 6:8).
        val h =
            History().apply {
                cycle("2027-01-04T10:00")
                bedikah("2027-02-02T08:00")
            }
        val once = assertNotNull(h.timeline("2027-02-01", "2027-02-03", root).onah("day of 2027-02-02"))
        assertEquals(1, once.bedikos)
        assertNotNull(once.heldUntil)
        val twice = assertNotNull(h.timeline("2027-02-01", "2027-02-03", rme).onah("day of 2027-02-02"))
        assertEquals(2, twice.bedikos)
        assertNull(twice.heldUntil, "one bedikah of two")
        h.bedikah("2027-02-02T16:00")
        assertNotNull(h.timeline("2027-02-01", "2027-02-03", rme).onah("day of 2027-02-02")?.heldUntil)
    }

    @Test
    fun theRootAndRMordechaiEliyahuPrepareForAMikvahNightAfterShabbosThatNight() {
        // Mikvah night on Motzaei Shabbos, 16 Jan: no preparation on the eve (SA 199:4; DT p. 153); the Rema's way
        // prepares on Friday.
        val h = History().apply { sighting("2027-01-05T10:00").also { hefsek("2027-01-09T15:00") } }
        listOf(root, rme).forEach { settings ->
            val t = h.timeline("2027-01-09", "2027-01-17", settings)
            assertEquals(LocalDate.parse("2027-01-16"), t.mikvahNightDate())
            assertNull(t.cycles.single().preparation)
        }
        val before =
            customSeparation(PresetId.SHULCHAN_ARUCH) {
                it.copy(mikvahNightAfterRestDay = MikvahNightAfterRestDay.PREPARE_BEFORE)
            }
        assertEquals(
            LocalDate.parse("2027-01-15"),
            h
                .timeline("2027-01-09", "2027-01-17", before)
                .cycles
                .single()
                .preparation
                ?.date,
        )
    }

    // ---- R. Ovadia Yosef --------------------------------------------------------------------------------

    @Test
    fun threeCyclesFromDay31SetDay30Aside() {
        // Intervals of 31, 33 and 32: R. Ovadia Yosef keeps no day 30 (YT 189:1); the root still does.
        val h = History().apply { sightings("10:00", "2027-01-01", "2027-01-31", "2027-03-04", "2027-04-04") }
        assertEquals(listOf("hachodesh"), h.timeline("2027-04-05", "2027-05-10", roy).kinds("day of 2027-05-03"))
        assertEquals(
            listOf("beinonis30", "hachodesh"),
            h.timeline("2027-04-05", "2027-05-10", root).kinds("day of 2027-05-03"),
        )
        // The older option counts from day 32, so an interval of 31 keeps day 30.
        val fromDay32 =
            customVestos(PresetId.SHULCHAN_ARUCH) { it.copy(onahBeinonisLongCycles = LongCycles.AFTER_THREE_LONG) }
        assertTrue("beinonis30" in h.timeline("2027-04-05", "2027-05-10", fromDay32).kinds("day of 2027-05-03"))
    }

    @Test
    fun aPregnancyEndsTheLongCyclesExemptionWithNothingToAsk() {
        // Synthetic: intervals of 31, 33 and 32 exempt day 30 (YT 189:1); a pregnancy, then a sighting after it,
        // brings it back: the stricter side.
        val h = History().apply { sightings("10:00", "2027-01-01", "2027-01-31", "2027-03-04", "2027-04-04") }
        h.add(EntryType.PREGNANCY, "2027-04-20T10:00")
        h.add(EntryType.MISCARRIAGE, "2027-05-20T10:00")
        h.sighting("2027-06-20T10:00")
        val t = h.timeline(roy, LocalDate(2027, 6, 21), LocalDate(2027, 7, 31))
        assertTrue("beinonis30" in t.kinds("day of 2027-07-19"))
        assertEquals(emptyList(), h.timeline("2027-01-01", "2027-07-31", roy).ravQuestions())
    }

    @Test
    fun longCyclesSetWhileNursingEndInItToo() {
        // Synthetic: by R. Ovadia Yosef her vestos go on after a birth. Three intervals of 36 set day 30 aside, and
        // three of 28 bring it back.
        val h = History().apply { add(EntryType.BIRTH, "2027-01-03T10:00") }
        h.sightings("10:00", "2027-03-01", "2027-04-05", "2027-05-10", "2027-06-14")

        fun day30After(date: String): Boolean {
            val from = LocalDate.parse(date)
            return h.timeline("$from", "${from.plusDays(35)}", roy).slotsKeptFor("beinonis30").isNotEmpty()
        }
        assertFalse(day30After("2027-06-14"))
        h.sightings("10:00", "2027-07-11", "2027-08-07", "2027-09-03")
        assertTrue(day30After("2027-09-03"))
    }

    @Test
    fun forRMordechaiEliyahuLongCyclesLastThroughAPregnancyAndABirth() {
        // Synthetic: three intervals of 35 or 36, then a pregnancy, a birth and a period after it. "האם נשאר לה דינה
        // כבעלת וסת חצי קבוע לענין שפטורה לפרוש ביום עונה בינונית? ת: כן" (DTH 7:95, Q&A לד, p. 130).
        val h = History().apply { sightings("10:00", "2027-01-01", "2027-02-05", "2027-03-12", "2027-04-16") }
        h.add(EntryType.PREGNANCY, "2027-05-20T10:00")
        // Bleeding twice in it, 16 days apart, is no cycle of hers.
        h.sightings("10:00", "2027-06-10", "2027-06-25")
        h.add(EntryType.BIRTH, "2027-12-20T10:00")
        h.sighting("2028-02-10T10:00")

        fun kept(settings: HalachicSettings) = h.timeline("2028-02-11", "2028-03-31", settings).onahs
        val ends =
            customVestos(PresetId.MORDECHAI_ELIYAHU) {
                it.copy(longCyclesAfterAPause = LongCyclesAfterAPause.KEPT_AGAIN)
            }
        // He says so of day 30 alone, and of the rest that she starts anew (7:95), so its date is kept.
        assertEquals(setOf("hachodesh"), kept(rme).flatMap { it.kinds() }.toSet())
        assertTrue(kept(ends).flatMap { it.kinds() }.any { "beinonis" in it })
        // Three cycles past day 31 since the birth, and only the haflagah is kept again.
        h.sightings("10:00", "2028-03-16", "2028-04-21", "2028-05-25")
        val after = h.timeline("2028-05-26", "2028-07-05", rme).onahs.flatMap { it.kinds() }
        assertTrue(after.any { "haflagah35" in it } && after.none { "beinonis" in it || "hachodesh" in it }, "$after")
        assertEquals(emptyList(), h.timeline("2027-01-01", "2028-03-31", rme).ravQuestions())
    }

    /**
     * Flows on the nights of 3 and 27 January (a haflagah of 25), then one on [flow] that does not count for vestos,
     * with its hefsek at [hefsekAt], which sets mikvah night.
     */
    private fun mikvahNightAfter(
        flow: String,
        hefsekAt: String,
    ) = History().apply {
        sighting("2027-01-03T22:00")
        cycle("2027-01-27T22:00")
        sighting(flow, countsForVestos = false)
        hefsek(hefsekAt)
    }

    @Test
    fun onDay30OrAHaflagahMikvahNightStaysInEverySephardiPreset() {
        // Mikvah night on day 30 from 27 January, 25 February, and on 20 February, the haflagah of 25.
        val onDay30 = mikvahNightAfter("2027-02-14T10:00", "2027-02-18T16:00")
        val onHaflagah = mikvahNightAfter("2027-02-09T10:00", "2027-02-13T16:00")
        for (settings in listOf(root, roy, rme)) {
            for ((night, h) in listOf("2027-02-25" to onDay30, "2027-02-20" to onHaflagah)) {
                val t = h.timeline("2027-02-15", "2027-02-28", settings)
                val case = "${settings.base.key}, $night"
                // Relations are permitted that night, so the onah is not kept (THK 2:20).
                assertEquals(emptyList(), t.kinds("night of $night"), case)
                assertEquals(LocalDate.parse(night), t.mikvahNightDate(), case)
                assertEquals(emptyList(), t.flagKinds(), case)
            }
        }
    }

    @Test
    fun onAVestKavuaSheImmersesAndTheyStayApart() {
        // A vest kavua of 10 Nissan, by night (three nights of 10 Shevat, Adar I and Adar II); mikvah night on it.
        val h =
            History().apply {
                sightings("22:00", "2027-01-17", "2027-02-16", "2027-03-18")
                sighting("2027-04-05T10:00")
                hefsek("2027-04-09T16:00")
            }
        for (settings in listOf(root, roy, rme)) {
            val t = h.timeline("2027-04-10", "2027-04-20", settings)
            assertEquals(listOf("kavua-hachodesh10"), t.kinds("night of 2027-04-16"), settings.base.key)
            assertEquals(LocalDate.parse("2027-04-16"), t.mikvahNightDate(), settings.base.key)
            assertEquals(listOf(FlagKind.VEST_ON_MIKVAH_NIGHT), t.flagKinds(), settings.base.key)
        }
    }

    /** Four sightings 28 days apart: a haflagah of 28 set on 25 March, then a flow 32 days later. */
    private fun kavuaThenAStrayFlow() =
        History().apply {
            sightings("10:00", "2027-01-03", "2027-01-30", "2027-02-26", "2027-03-25", "2027-04-25")
            // She checks during the kavua's onah of 21 April, so its pass counts.
            bedikah("2027-04-21T15:00")
        }

    /** Custom: only the kavua is kept beside a stray flow (as one may read THK 16:11, a general statement). */
    private val kavuaOnly =
        customVestos(PresetId.SHULCHAN_ARUCH) { it.copy(besideKavua = BesideKavua.KAVUA_ONLY) }.uprootedByPasses()

    @Test
    fun withKavuaOnlyAFlowBesideAKavuaKeepsItsOwnVestosOnceTheKavuaIsSetAside() {
        // A second stray flow, 33 days on: with one miss to go, the kavua's next onah, 23 June, is its last.
        val h = kavuaThenAStrayFlow().apply { sighting("2027-05-27T10:00") }
        val t = h.timeline("2027-05-28", "2027-07-10", kavuaOnly)
        assertEquals(listOf("kavua-haflagah28"), t.kinds("day of 2027-06-23"))
        assertTrue(t.slotsKeptFor("hachodesh").isNotEmpty(), "${t.slots()}")
        assertTrue(t.slotsKeptFor("haflagah33").isNotEmpty(), "${t.slots()}")
    }

    @Test
    fun withKavuaOnlyAFlowBesideAKavuaSetsNothing() {
        // Only the kavua, 28 days from the stray flow.
        val t = kavuaThenAStrayFlow().timeline("2027-04-26", "2027-06-30", kavuaOnly)
        assertEquals(listOf("day of 2027-05-22"), t.slots())
        assertEquals(listOf("kavua-haflagah28"), t.kinds("day of 2027-05-22"))
    }

    @Test
    fun withinTwentyFourMonthsStoppedNursingLetsAVestKavuaBeSet() {
        val h =
            History().apply {
                add(EntryType.BIRTH, "2027-01-10T10:00")
                sightings("10:00", "2027-05-02", "2027-05-29", "2027-06-25", "2027-07-22")
            }
        // Still nursing: none (TH 1, 2:8; SA 189:33).
        assertEquals(emptyList(), h.timeline("2027-07-23", "2027-08-30", roy).kavuahs, "still nursing")
        h.add(EntryType.STOPPED_NURSING, "2027-04-01T10:00")
        val t = h.timeline("2027-07-23", "2027-08-30", roy)
        assertEquals(listOf(KavuaKind.HAFLAGAH to 28), t.kavuahs.map { it.pattern.kind to it.pattern.value })
        assertEquals(listOf("kavua-haflagah28"), t.kinds("day of 2027-08-18"))
        // The root goes by the 24 months, nursing or not.
        assertEquals(emptyList(), h.timeline("2027-07-23", "2027-08-30", root).kavuahs)
    }

    @Test
    fun sheCountsAsNursingFromTheBirthForTwentyFourMonthsOrUntilSheStops() {
        val h = History().apply { add(EntryType.BIRTH, "2027-01-10T10:00") }
        val nursing = { now: String -> h.status(now, roy).nursing }
        assertEquals(
            listOf(false, true, true, false),
            listOf("2027-01-09T10:00", "2027-01-11T10:00", "2028-12-01T10:00", "2029-01-11T10:00").map(nursing),
        )
        assertEquals(false, h.status("2027-06-01T10:00", root).nursing, "only under WHILE_NURSING")
        h.add(EntryType.STOPPED_NURSING, "2027-04-01T10:00")
        assertEquals(listOf(true, false), listOf("2027-03-31T10:00", "2027-04-02T10:00").map(nursing))
    }

    @Test
    fun afterThreePeriodsThatABedikahFoundBloodBeforeTheOnahBeforeEachVestIsKept() {
        // Each flow comes the morning after a bedikah found blood the night before (THK 2:8).
        val h =
            History().apply {
                listOf("2027-01-02" to "2027-01-03", "2027-01-29" to "2027-01-30", "2027-02-25" to "2027-02-26")
                    .forEach { (bedikah, flow) ->
                        bloodOnBedikah("${bedikah}T22:00")
                        sighting("${flow}T10:00")
                    }
            }
        val t = h.timeline("2027-03-20", "2027-04-05", roy)
        assertEquals(listOf("bedikah-onah"), t.kinds("night of 2027-03-24"))
        assertEquals(listOf("haflagah28"), t.kinds("day of 2027-03-25"))
        assertEquals(listOf("bedikah-onah"), t.kinds("night of 2027-03-26"))
        assertEquals(listOf("beinonis30"), t.kinds("day of 2027-03-27"))
        // Once, the bedikah sets nothing of its own.
        val once = History().apply { bloodOnBedikah("2027-01-02T22:00").also { sighting("2027-01-03T10:00") } }
        assertEquals(listOf("day of 2027-02-01"), once.timeline("2027-01-25", "2027-02-10", roy).vestSlots())
        // Three periods in a row without one end it (inferred from SA 189:2).
        listOf("2027-03-25", "2027-04-22", "2027-05-20").forEach { h.sighting("${it}T10:00") }
        assertEquals(emptyList(), h.timeline("2027-06-01", "2027-07-01", roy).slotsKeptFor("bedikah-onah"))
    }

    @Test
    fun keepThatOnahKeepsTheBedikahsDateAndHaflagahBesideTheFlows() {
        // Custom: a bedikah finds blood the night before a flow 28 days after the last. Both are kept once for their
        // date and haflagah; only the flow keeps onah beinonis.
        val h =
            History().apply {
                sighting("2027-01-03T10:00")
                bloodOnBedikah("2027-01-29T22:00")
                sighting("2027-01-30T10:00")
            }
        val keep = customVestos(PresetId.SHULCHAN_ARUCH) { it.copy(bedikahBlood = BedikahBlood.KEEP_THAT_ONAH) }
        val t = h.timeline("2027-02-20", "2027-03-05", keep)
        assertEquals(listOf("haflagah28"), t.kinds("night of 2027-02-25"))
        assertEquals(listOf("haflagah28"), t.kinds("day of 2027-02-26"))
        assertEquals(listOf("beinonis30"), t.kinds("day of 2027-02-28"))
        assertEquals(listOf("hachodesh"), t.kinds("night of 2027-02-28"))
        assertEquals(listOf("hachodesh"), t.kinds("day of 2027-03-01"))
    }

    // ---- R. Mordechai Eliyahu ---------------------------------------------------------------------------

    @Test
    fun theOnahBeforeOnahBeinonisIsKeptAfterEitherOnset() {
        val day = History().apply { sighting("2027-01-04T10:00") }.timeline("2027-01-25", "2027-02-10", rme)
        assertEquals(listOf("night of 2027-02-01", "day of 2027-02-02"), day.slots())
        assertEquals(listOf("or-zarua"), day.kinds("night of 2027-02-01"))
        val night = History().apply { sighting("2027-01-03T22:00") }.timeline("2027-01-25", "2027-02-10", rme)
        assertEquals(listOf("day of 2027-02-01", "night of 2027-02-01"), night.slots())
        assertEquals(listOf("or-zarua"), night.kinds("day of 2027-02-01"))
    }

    @Test
    fun theOrZaruaOnahIsKeptOnlyBeforeAVestKavua() {
        // No Or Zarua onah before a haflagah or a date; before the kavua's, it is kept (DT p. 67).
        val t = kavuaThenAStrayFlow().timeline("2027-04-20", "2027-06-30", rme)
        assertEquals(listOf("or-zarua"), t.kinds("night of 2027-05-21"))
        assertEquals(listOf("kavua-haflagah28"), t.kinds("day of 2027-05-22"))
        assertNull(t.onah("night of 2027-05-24"))
        assertNull(t.onah("night of 2027-05-25"))
    }

    @Test
    fun aFlowBesideAKavuaKeepsItsDateAndHaflagah() {
        // SA 189:14 and DTH 7:8, as the root; onah beinonis is not kept while the kavua stands.
        listOf(roy, rme).forEach { settings ->
            val t = kavuaThenAStrayFlow().timeline("2027-04-26", "2027-06-30", settings)
            assertEquals(listOf("hachodesh"), t.kinds("day of 2027-05-25"))
            assertEquals(listOf("haflagah32"), t.kinds("day of 2027-05-26"))
            assertEquals(emptyList(), t.slotsKeptFor("beinonis30"))
        }
    }

    @Test
    fun theSameStrayFlowSetsTheSameUnderChassidishAsBefore() {
        // What the engine did before this setting, which Chassidish keeps: the stray flow's date and haflagah.
        val t = kavuaThenAStrayFlow().timeline("2027-04-26", "2027-06-30")
        assertEquals(
            listOf("day of 2027-05-22", "day of 2027-05-25", "day of 2027-05-26"),
            t.vestSlots(),
        )
        assertEquals(listOf("hachodesh"), t.kinds("day of 2027-05-25"))
        assertEquals(listOf("haflagah32"), t.kinds("day of 2027-05-26"))
    }

    @Test
    fun threeCyclesOf32OrMoreDropDay30AndTheDateButKeepTheHaflagah() {
        val h = History().apply { sightings("10:00", "2027-01-01", "2027-02-03", "2027-03-07", "2027-04-10") }
        val t = h.timeline("2027-04-11", "2027-05-16", rme)
        assertEquals(listOf("day of 2027-05-14"), t.slots())
        assertEquals(listOf("haflagah35"), t.kinds("day of 2027-05-14"))
        // Day 31 is inside the range he keeps all three dates for (DT p. 76).
        val inside = History().apply { sightings("10:00", "2027-01-01", "2027-01-31", "2027-03-04", "2027-04-04") }
        assertTrue("beinonis30" in inside.timeline("2027-04-05", "2027-05-10", rme).kinds("day of 2027-05-03"))
    }

    @Test
    fun aVestKavuaSetWhileNursingEndsAtTwentyFourMonths() {
        val h =
            History().apply {
                add(EntryType.BIRTH, "2027-01-10T10:00")
                sightings("10:00", "2027-05-02", "2027-05-29", "2027-06-25", "2027-07-22")
            }
        // Were no period to come, three intervals would end it sooner.
        val settings =
            customVestos(PresetId.MORDECHAI_ELIYAHU) {
                it.copy(kavuaWithNoPeriod = KavuaWithNoPeriod.KEPT_FROM_THE_NEXT_PERIOD)
            }
        val kavua = h.timeline("2027-07-23", "2027-08-30", settings).kavuahs.single()
        assertEquals(KavuaKind.HAFLAGAH to 28, kavua.pattern.kind to kavua.pattern.value)
        val end = LocalDate.parse("2027-01-10").plusHebrewMonths(24)
        assertEquals(end, assertNotNull(kavua.uprootedFrom).toLocalDateTime(h.place.timeZone).date)
    }

    private val birth = LocalDate.parse("2027-11-01")
    private val endOfTwentyFourMonths = birth.plusHebrewMonths(24)

    /** A vest kavua of 10 of the month, by day; a pregnancy, then a birth on 1 Nov 2027 (DT p. 94). */
    private fun dateKavuaThenABirth() =
        History().apply {
            sightings("10:00", "2027-01-18", "2027-02-17", "2027-03-19")
            add(EntryType.PREGNANCY, "2027-04-01T10:00")
            add(EntryType.BIRTH, "${birth}T10:00")
        }

    private fun History.keeps(
        kind: String,
        day: LocalDate,
    ) = kind in timeline(rme.uprootedByPasses(), day, day).kinds("day of $day")

    @Test
    fun aVestKavuaFromBeforeThePregnancyWaitsUntilTwentyFourMonthsAfterTheBirth() {
        val h = dateKavuaThenABirth()
        val kavua = { from: String, to: String -> h.timeline(from, to, rme).slotsKeptFor(DATE_KAVUA) }
        assertEquals(emptyList(), kavua("2028-06-01", "2028-07-31"))
        // It waits as long once her periods come back, six months after the birth.
        h.sighting("2028-05-01T10:00")
        assertEquals(emptyList(), kavua("2028-05-02", "2028-12-31"))
        // A period on the 10th meanwhile is not on it, and keeps its own yom hachodesh.
        val tenth = hebrewDay(10, LocalDate.parse("2028-06-01"))
        h.sighting("${tenth}T10:00")
        assertTrue(h.keeps("hachodesh", hebrewDay(10, tenth.plusDays(1))))
    }

    @Test
    fun afterTwentyFourMonthsADateKavuaFromBeforeThePregnancyStaysOnlyIfSheSeesOnItsFirstDate() {
        // DT p. 94: the 10th is kept on its first date after the 24 months, and stays kavua only if she sees then.
        val h = dateKavuaThenABirth()
        val first = hebrewDay(10, endOfTwentyFourMonths)
        val second = hebrewDay(10, first.plusDays(1))
        assertTrue(h.keeps(DATE_KAVUA, first))
        assertFalse(h.keeps(DATE_KAVUA, second), "she did not see on the first")
        h.sighting("${first}T10:00")
        assertTrue(h.keeps(DATE_KAVUA, second), "she saw on the first")
    }

    @Test
    fun afterTwentyFourMonthsADateKavuaWhoseFirstDateFallsInANewPregnancyIsGoneAfterTheNext() {
        // That date does not count, so the one after the miscarriage is as the first.
        val h = dateKavuaThenABirth()
        val first = hebrewDay(10, endOfTwentyFourMonths)
        h.sighting("${first.plusDays(-20)}T10:00")
        h.hefsek("${first.plusDays(-14)}T16:00")
        h.add(EntryType.MISCARRIAGE, "${first.plusDays(3)}T10:00")
        h.hefsek("${first.plusDays(9)}T17:00")
        val second = hebrewDay(10, first.plusDays(1))
        assertTrue(h.keeps(DATE_KAVUA, second))
        assertFalse(h.keeps(DATE_KAVUA, hebrewDay(10, second.plusDays(1))))
    }

    @Test
    fun afterTwentyFourMonthsADateKavuaWhoseFirstDateFallsInAFlowIsMissedAsUsual() {
        // A flow from two days before its first date: that date is not tested, so the next miss is only the first.
        val h = dateKavuaThenABirth()
        val first = hebrewDay(10, endOfTwentyFourMonths)
        h.sighting("${first.plusDays(-2)}T10:00")
        val second = hebrewDay(10, first.plusDays(1))
        assertTrue(h.keeps(DATE_KAVUA, second))
        assertTrue(h.keeps(DATE_KAVUA, hebrewDay(10, second.plusDays(1))))
    }

    @Test
    fun afterTwentyFourMonthsAHaflagahKavuaFromBeforeThePregnancyIsKeptFromTheFirstPeriodAfterThem() {
        // A haflagah of 28 set before the pregnancy (DT p. 94): not from a period within the 24 months, only from one
        // after them.
        val end = endOfTwentyFourMonths

        fun beforeThePregnancy() =
            History().apply {
                sightings("10:00", "2027-01-03", "2027-01-30", "2027-02-26", "2027-03-25")
                add(EntryType.PREGNANCY, "2027-04-20T10:00")
                add(EntryType.BIRTH, "${birth}T10:00")
            }
        val h = beforeThePregnancy().apply { sighting("${end.plusDays(-10)}T10:00") }
        assertFalse(h.keeps("kavua-haflagah28", end.plusDays(17)), "from the period within the 24 months")
        h.sighting("${end.plusDays(5)}T10:00")
        assertTrue(h.keeps("kavua-haflagah28", end.plusDays(32)), "from the first period after them")
        // Once: "ואם לא יגיע, דינה כבעלת וסת שאינו קבוע" (DT p. פה), though it is one miss alone.
        h.sighting("${end.plusDays(40)}T10:00")
        assertFalse(h.keeps("kavua-haflagah28", end.plusDays(67)), "it did not come on its day")
        // Though more than three intervals passed from the one within them, from which it was not kept.
        val longBefore = beforeThePregnancy().apply { sighting("${end.plusDays(-100)}T10:00") }
        longBefore.sighting("${end.plusDays(5)}T10:00")
        assertTrue(longBefore.keeps("kavua-haflagah28", end.plusDays(32)))
    }

    @Test
    fun aVestKavuaSetWhileNursingGivesWayToItsLastPeriodsOwnVestosAfterTwentyFourMonths() {
        // A birth on 10 January 2027, then a kavua set shortly before the 24 months end (DT p. 94). After them, the
        // last period on it keeps its own yom hachodesh or haflagah, as once a kavua is uprooted.
        val birth = LocalDate.parse("2027-01-10")
        val end = birth.plusHebrewMonths(24)

        fun afterBirth() = History().apply { add(EntryType.BIRTH, "${birth}T10:00") }

        // The 10th of three months in a row; the next 10th is after the end.
        val dates = afterBirth()
        var day = hebrewDay(10, end.plusDays(-90))
        repeat(3) {
            dates.sighting("${day}T10:00")
            day = hebrewDay(10, day.plusDays(1))
        }
        assertTrue(day > end)
        val byDate = dates.timeline(rme, end, day.plusDays(1))
        assertEquals(listOf(KavuaKind.YOM_HACHODESH), byDate.kavuahs.map { it.pattern.kind })
        val tenth = byDate.kinds("day of $day")
        assertTrue("hachodesh" in tenth && "kavua-hachodesh10" !in tenth, "$tenth")

        // Four periods 28 days apart, the last ten days before the end.
        val intervals = afterBirth()
        val last = end.plusDays(-10)
        (3 downTo 0).forEach { intervals.sighting("${last.plusDays(-27 * it)}T10:00") }
        val byInterval = intervals.timeline(rme, end, last.plusDays(30))
        assertEquals(listOf(KavuaKind.HAFLAGAH), byInterval.kavuahs.map { it.pattern.kind })
        val next = byInterval.kinds("day of ${last.plusDays(27)}")
        assertTrue("haflagah28" in next && "kavua-haflagah28" !in next, "$next")
    }

    /** Synthetic: the last mikvah night is that of 8 Shevat 5787, 16 January 2027. */
    private fun earlyPregnancy() =
        History().apply {
            cycle("2027-01-04T10:00")
            add(EntryType.PREGNANCY, "2027-02-20T12:00")
        }

    @Test
    fun aPregnancyStopsVestosAfterNinetyDaysFromTheMikvahNight() {
        // Three Hebrew months end a day sooner, on 8 Nisan, 15 April.
        val h = earlyPregnancy()
        listOf(root, roy, rme).forEach {
            assertNull(h.status("2027-04-15T12:00", it).vestosPausedBy, "${it.preset}")
            assertEquals(EntryType.PREGNANCY, h.status("2027-04-15T22:00", it).vestosPausedBy, "${it.preset}")
        }
    }

    @Test
    fun aPeriodWithinTheNinetyDaysIsKeptOnlyUntilTheyAreOver() {
        // "וזה עד לג' חודשים לעבורה" (DT p. פד). One the day after them is kept on day 30, 15 May.
        fun after(period: String) = earlyPregnancy().apply { sighting("${period}T10:00") }
        listOf(root, roy, rme).forEach {
            assertEquals(
                emptyList(),
                after("2027-04-15").timeline("2027-04-16", "2027-05-31", it).slots(),
                "${it.preset}",
            )
            assertTrue(
                "day of 2027-05-15" in after("2027-04-16").timeline("2027-04-16", "2027-05-31", it).slots(),
                "${it.preset}",
            )
        }
    }

    @Test
    fun days60And90AreKeptInEarlyPregnancy() {
        val h = earlyPregnancy()
        val t = h.timeline("2027-01-30", "2027-04-30", rme)
        assertEquals(listOf("beinonis60"), t.kinds("day of 2027-03-04"))
        assertEquals(listOf("beinonis90"), t.kinds("day of 2027-04-03"))
        assertEquals(listOf("day of 2027-02-02"), h.timeline("2027-01-30", "2027-04-30", root).slots())
    }

    @Test
    fun mikvahNightOnATishaBavPutOffMovesUnlessCustomAsksARav() {
        // 9 Av 5789 is Shabbos, 21 July 2029; the fast is on Sunday. Motzaei Shabbos is mikvah night.
        val h = History().apply { sighting("2029-07-10T10:00").also { hefsek("2029-07-14T15:00") } }
        val moved = h.timeline("2029-07-14", "2029-07-25", rme)
        assertEquals(LocalDate.parse("2029-07-22"), moved.mikvahNightDate())
        assertEquals(emptyList(), moved.ravQuestions())
        val ask = customSeparation(PresetId.MORDECHAI_ELIYAHU) { it.copy(tishaBavPutOff = TishaBavPutOff.ASK_RAV) }
        val stays = h.timeline("2029-07-14", "2029-07-25", ask)
        assertEquals(LocalDate.parse("2029-07-21"), stays.mikvahNightDate())
        assertEquals(listOf(FlagKind.TISHA_BAV_ON_MIKVAH_NIGHT), stays.flagKinds())
    }

    // ---- Options for Custom -----------------------------------------------------------------------------

    @Test
    fun sunriseToNightfallEndsTheDayOnahAtNightfall() {
        val h = History().apply { sighting("2027-01-04T10:00") }
        val edges =
            Presets.custom(PresetId.SHULCHAN_ARUCH).let {
                it.copy(onahTimes = it.onahTimes.copy(edges = OnahEdges.SUNRISE_TO_NIGHTFALL))
            }
        val plain = assertNotNull(h.timeline("2027-02-02", "2027-02-02", root).onah("day of 2027-02-02"))
        val late = assertNotNull(h.timeline("2027-02-02", "2027-02-02", edges).onah("day of 2027-02-02"))
        assertEquals(plain.start, late.start)
        assertEquals(72, (late.end - plain.end).inWholeMinutes)
    }

    @Test
    fun kavuaApartOthersStayAndAskRavCanBeChosenOnChassidish() {
        val apart = customSeparation { it.copy(vestOnahOnMikvahNight = VestOnahOnMikvahNight.KAVUA_APART_OTHERS_STAY) }
        val ask = customSeparation { it.copy(vestOnahOnMikvahNight = VestOnahOnMikvahNight.ASK_RAV) }
        // With the hefsek on day 5, mikvah night is the night of 26 February, the date of 27 January.
        val h = mikvahNightAfter("2027-02-15T10:00", "2027-02-19T16:00")
        val stays = h.timeline("2027-02-15", "2027-02-28", apart)
        assertEquals(LocalDate.parse("2027-02-26"), stays.mikvahNightDate())
        assertTrue(stays.flagKinds().none { it.name.startsWith("VEST") })
        assertTrue(FlagKind.VEST_ON_MIKVAH_NIGHT_ASK_RAV in h.timeline("2027-02-15", "2027-02-28", ask).flagKinds())
    }
}
