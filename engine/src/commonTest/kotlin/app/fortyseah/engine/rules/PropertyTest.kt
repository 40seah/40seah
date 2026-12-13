package app.fortyseah.engine.rules

import app.fortyseah.engine.thorough
import app.fortyseah.engine.time.plusDays
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Properties that hold for any history: generated, irregular histories with restarts and shailahs. */
class PropertyTest {
    /** About [years] of cycles from a seeded generator: intervals of 21 to 40 days, some restarts and shailahs. */
    private fun randomHistory(
        seed: Int,
        years: Int = 2,
    ): History {
        val random = Random(seed)
        val h = History()
        var date = LocalDate(2025, 1, 5)
        val end = date.plus(DatePeriod(years = years))
        while (date < end) {
            h.sighting("${date}T${random.nextInt(0, 24).pad()}:${random.nextInt(0, 60).pad()}")
            val hefsek = date.plusDays(random.nextInt(4, 8))
            h.hefsek("${hefsek}T13:${random.nextInt(0, 60).pad()}")
            when (random.nextInt(10)) {
                0 -> {
                    h.sighting("${hefsek.plusDays(3)}T09:00")
                }

                1 -> {
                    h.shailah("${hefsek.plusDays(2)}T08:00", ShailahOutcome.entries.random(random))
                }

                else -> {
                    h.mikvah("${hefsek.plusDays(7)}T21:30")
                    // Sometimes a bedikah after the onah of the month, so that onahs held until one are tested too.
                    if (random.nextBoolean()) h.add(EntryType.BEDIKAH, "${date.plusDays(random.nextInt(29, 32))}T19:00")
                }
            }
            date = date.plusDays(random.nextInt(21, 41))
        }
        return h
    }

    private fun Int.pad() = toString().padStart(2, '0')

    /** Day 31 of onah beinonis, or its or zarua. */
    private val Reason.isDay31OrItsOrZarua: Boolean
        get() =
            (this is Reason.OnahBeinonis && day == 31 && !onDate) || (this is Reason.OrZarua && of.isDay31OrItsOrZarua)

    // Fewer generated histories where the loops are slow (see `thorough`).
    private val manySeeds = if (thorough) 20 else 2
    private val seeds = if (thorough) 10 else 2

    private val from = "2025-01-01"
    private val to = "2027-03-01"

    @Test
    fun periodsTileAndOnahsNeverOverlap() {
        for (seed in 1..manySeeds) {
            val t = randomHistory(seed).timeline(from, to)
            for ((a, b) in t.periods.zipWithNext()) {
                assertEquals(a.end, b.start, "seed $seed")
                assertTrue(a.start < b.start, "seed $seed")
            }
            for ((a, b) in t.onahs.zipWithNext()) {
                assertTrue(a.slot < b.slot && a.end <= b.start, "seed $seed: $a then $b")
            }
            assertTrue(t.onahs.all { it.start < it.end && it.reasons.isNotEmpty() }, "seed $seed")
        }
    }

    @Test
    fun theOrderOfEntriesDoesNotMatter() {
        for (seed in 1..seeds) {
            val h = randomHistory(seed)
            val shuffled = History().apply { entries += h.entries.shuffled(Random(seed)) }
            assertEquals(h.timeline(from, to), shuffled.timeline(from, to), "seed $seed")
        }
    }

    @Test
    fun recalculatingGivesTheSameResult() {
        val h = randomHistory(7)
        assertEquals(h.timeline(from, to), h.timeline(from, to))
    }

    @Test
    fun aNarrowRangeIsASliceOfAWideOne() {
        val h = randomHistory(3)
        val wide = h.timeline(from, to)
        val narrow = h.timeline("2026-03-01", "2026-04-30")
        assertTrue(wide.onahs.containsAll(narrow.onahs))
        assertTrue(wide.periods.containsAll(narrow.periods))
    }

    @Test
    fun turningOffDay31RemovesOnlyDay31() {
        for (seed in 1..seeds) {
            val h = randomHistory(seed)
            val on = h.timeline(from, to)
            val off =
                h.timeline(
                    from,
                    to,
                    customVestos { it.copy(onahBeinonisDay31 = false) },
                )
            assertEquals(on.periods, off.periods)
            // Whether a bedikah is called for after an onah follows its reasons, so it is left out here.
            val expected =
                on.onahs.mapNotNull { onah ->
                    onah
                        .copy(
                            reasons = onah.reasons.filterNot { it.isDay31OrItsOrZarua },
                            bedikah = null,
                            bedikahAt = null,
                        ).takeIf { it.reasons.isNotEmpty() }
                }
            assertEquals(expected, off.onahs.map { it.copy(bedikah = null, bedikahAt = null) }, "seed $seed")
        }
    }

    @Test
    fun turningOffOrZaruaRemovesOnlyOrZarua() {
        for (seed in 1..seeds) {
            val h = randomHistory(seed)
            val on = h.timeline(from, to)
            val off = h.timeline(from, to, customVestos { it.copy(orZarua = false) })
            val expected =
                on.onahs.mapNotNull { onah ->
                    onah
                        .copy(
                            reasons = onah.reasons.filterNot { it is Reason.OrZarua },
                        ).takeIf { it.reasons.isNotEmpty() }
                }
            assertEquals(expected, off.onahs, "seed $seed")
        }
    }

    @Test
    fun vestosSettingsNeverChangeThePeriods() {
        val h = randomHistory(11)
        val base = h.timeline(from, to).periods
        val custom = Presets.custom()
        val variants =
            listOf(
                custom.vestos.copy(onahBeinonis = false),
                custom.vestos.copy(haflagah = false),
                custom.vestos.copy(yomHachodesh = false),
                custom.vestos.copy(vesesKavua = false),
                custom.vestos.copy(onahBeinonisSpan = OnahBeinonisSpan.FULL_DAY),
            )
        for (v in variants) assertEquals(base, h.timeline(from, to, custom.copy(vestos = v)).periods)
    }

    @Test
    fun theNamedPresetAndAnUnchangedCustomGiveTheSameResult() {
        val h = randomHistory(5)
        assertEquals(h.timeline(from, to), h.timeline(from, to, Presets.custom()))
    }
}
