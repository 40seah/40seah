package app.fortyseah.engine.rules

import app.fortyseah.testing.History
import app.fortyseah.testing.byDay
import app.fortyseah.testing.flagKinds
import app.fortyseah.testing.hebrewDay
import app.fortyseah.testing.kinds
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.testing.uprootedByPasses
import app.fortyseah.zmanim.plusHebrewMonths
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds

/** The numbers the calculator does not write itself (ADR 0075); histories are synthetic. */
class FixedRulesTest {
    /** Chassidish with its fixed numbers changed: no Custom page or stored value changes them (ADR 0075). */
    private fun fixed(change: (FixedRules) -> FixedRules) =
        Presets.of(PresetId.CHASSIDISH).copy(fixed = change(FixedRules.SHARED))

    @Test
    fun theNumbersAreUnchangedByThisReleaseAndEveryPresetSharesThem() {
        // A change here changes what the engine computes: say so in the pull request, with its source.
        val expected =
            FixedRules(
                cleanDays = 7,
                beinonisDay = 30,
                beinonisSecondDay = 31,
                missingEntriesDays = 14,
                kavuaTimes = 3,
                uprootingMisses = 3,
                sirugMonths = 2,
                nightfallAllowance = 10.seconds,
            )
        assertEquals(expected, FixedRules.SHARED)
        val custom = SettingsCodec.decode(mapOf(SettingsCodec.PRESET to "custom"))
        (PresetId.bases.map(Presets::of) + custom).forEach { assertSame(FixedRules.SHARED, it.fixed, "${it.preset}") }
        // The numbers each option states, a setting's or one the calculator picks, kept on the option.
        // 14 Elul 5784, and 14 Kislev or 90 days after it.
        val lastMikvah = LocalDate(2024, 9, 17)
        assertEquals(
            listOf(LocalDate(2024, 12, 15), LocalDate(2024, 12, 16), null),
            PregnancyStops.entries.map { it.from?.invoke(lastMikvah) },
        )
        // 14 Elul 5786, and two years after it with their leap month, or 24 months.
        val birth = LocalDate(2026, 8, 27)
        assertEquals(
            listOf(LocalDate(2028, 8, 6), LocalDate(2028, 9, 5)),
            MonthsAfterBirth.entries.map { it.end(birth) },
        )
        assertEquals(listOf(null, 3, 3, 3, 3, 3), LongCycles.entries.map { it.cycles })
        assertEquals(listOf(null, null, null, null, 2, 2), LongCycles.entries.map { it.daysAway })
        assertEquals(listOf(null, 3, null), HaflagahKept.entries.map { it.shorter })
        assertEquals(listOf(null, null, null, 3, 3), BedikahBlood.entries.map { it.leadPeriods })
        assertEquals(listOf(null, null, null, 2, 2), BedikahBlood.entries.map { it.leadOnahs })
        assertEquals(listOf(1, 1, 1, 2), BeinonisBedikah.entries.map { it.count })
        assertEquals(listOf(1.days, null), BedikahOnOnah.entries.map { it.awaitedFor })
        assertEquals(1, ONE_BEDIKAH)
        assertEquals(12.hours, OnahTimes.TWELVE_HOURS)
    }

    @Test
    fun theCleanDaysComeFromTheSettings() {
        val h = sampleSeparation()
        assertEquals(
            7,
            h
                .timeline("2026-11-29", "2026-12-20")
                .cycles
                .single()
                .sevenDays.size,
        )
        val longer = h.timeline("2026-11-29", "2026-12-20", fixed { it.copy(cleanDays = 8) }).cycles.single()
        assertEquals(8, longer.sevenDays.size)
    }

    @Test
    fun theDaysOfOnahBeinonisComeFromTheSettings() {
        // One sighting on 3 January: days 30 and 31 are 1 and 2 February.
        val h = History().apply { sighting("2027-01-03T10:00") }
        val usual = h.timeline("2027-01-25", "2027-02-10")
        assertTrue("beinonis30" in usual.kinds("day of 2027-02-01") && "beinonis31" in usual.kinds("day of 2027-02-02"))
        val earlier =
            h.timeline(
                "2027-01-25",
                "2027-02-10",
                fixed { it.copy(beinonisDay = 29, beinonisSecondDay = 30) },
            )
        assertTrue(
            "beinonis29" in earlier.kinds("day of 2027-01-31") && "beinonis30" in earlier.kinds("day of 2027-02-01"),
        )
    }

    @Test
    fun theMissingEntriesDaysComeFromTheSettings() {
        // A second sighting ten days on, with no hefsek between: the same flow, unless ten days start a new period.
        val h = History().apply { sightings("10:00", "2027-01-03", "2027-01-13") }

        fun flagged(settings: HalachicSettings) =
            FlagKind.MISSING_ENTRIES in h.timeline("2027-01-01", "2027-01-31", settings).flagKinds()
        assertFalse(flagged(Presets.of(PresetId.CHASSIDISH)))
        assertTrue(flagged(fixed { it.copy(missingEntriesDays = 10) }))
    }

    @Test
    fun aVestKavuaIsSetByTheTimesTheSettingsGive() {
        // Three sightings 28 days apart: two equal intervals, a haflagah kavua only when two times set one.
        val h = History().apply { sightings("10:00", "2027-01-03", "2027-01-30", "2027-02-26") }

        fun haflagah(settings: HalachicSettings) =
            h.timeline("2027-03-01", "2027-03-31", settings).kavuahs.any { it.pattern.kind == KavuaKind.HAFLAGAH }
        assertFalse(haflagah(Presets.of(PresetId.CHASSIDISH)))
        assertTrue(haflagah(fixed { it.copy(kavuaTimes = 2) }))
    }

    @Test
    fun aVestKavuaIsUprootedByTheMissesTheSettingsGive() {
        // A haflagah of 28 set on 25 March, then a period 33 days on, after its onah of 21 April passed: one miss.
        val h =
            History().apply {
                sightings(
                    "10:00",
                    "2027-01-03",
                    "2027-01-30",
                    "2027-02-26",
                    "2027-03-25",
                    "2027-04-26",
                )
            }
        val last = h.at("2027-04-26T10:00")

        fun uprootedFrom(misses: Int?) =
            h
                .timeline(
                    "2027-04-01",
                    "2027-05-31",
                    (misses?.let { n -> fixed { it.copy(uprootingMisses = n) } } ?: Presets.of(PresetId.CHASSIDISH))
                        .uprootedByPasses(),
                ).kavuahs
                .first { it.pattern.kind == KavuaKind.HAFLAGAH }
                .uprootedFrom
        // One miss of three: only three intervals with nothing entered would end it.
        assertTrue(assertNotNull(uprootedFrom(null)) > assertNotNull(uprootedFrom(2)))
        // One miss uproots it at once; with two, the next onah passing with nothing entered would be the second.
        assertTrue(assertNotNull(uprootedFrom(1)) < last)
        assertTrue(assertNotNull(uprootedFrom(2)) > last)
    }

    @Test
    fun aSirugStepsByTheMonthsTheSettingsGiveWithNoPeriodOnItsDayBetween() {
        val first = hebrewDay(10, LocalDate(2027, 1, 1))
        val dates = (0..2).map { first.plusHebrewMonths(it * 3) }
        val everyThird = fixed { it.copy(sirugMonths = 3) }

        fun history(vararg more: LocalDate) = byDay((dates + more).sorted())

        fun History.sirug(settings: HalachicSettings) =
            timeline("$first", "${dates.last()}", settings)
                .kavuahs
                .map { it.pattern }
                .filter { it.kind == KavuaKind.SIRUG }
        val h = history()
        assertTrue(h.sirug(Presets.of(PresetId.CHASSIDISH)).isEmpty())
        val found = h.sirug(everyThird).single()
        assertEquals(10 to 3, found.value to found.step)
        val next = dates.last().plusHebrewMonths(3)
        val t = h.timeline("${dates.last()}", "$next", everyThird)
        assertTrue("kavua-sirug" in t.kinds("day of $next"))
        assertTrue("kavua-sirug" !in t.kinds("day of ${dates.last().plusHebrewMonths(2)}"))
        // A period on its day in the second month between breaks the chain from the first.
        assertTrue(history(first.plusHebrewMonths(2)).sirug(everyThird).isEmpty())
    }
}
