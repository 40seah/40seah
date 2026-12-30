package app.fortyseah.engine.rules

import app.fortyseah.engine.Engine
import app.fortyseah.testing.History
import app.fortyseah.testing.fastestCpuTime
import app.fortyseah.testing.scaledBudget
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.plusDays
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

/** The build plan's bar: a 5-year history computes in under 50 ms of CPU time on the JVM (scaled to the machine). */
class SpeedTest {
    @Test
    fun fiveYearsInUnder50Milliseconds() {
        val h = History()
        var date = LocalDate(2022, 1, 2)
        var n = 0
        while (date < LocalDate(2027, 1, 1)) {
            h.sighting("${date}T${(8 + n % 12).toString().padStart(2, '0')}:15")
            h.hefsek("${date.plusDays(5)}T14:00")
            for (d in 6..12) {
                h.bedikah("${date.plusDays(d)}T08:00")
                h.bedikah("${date.plusDays(d)}T15:00")
            }
            h.mikvah("${date.plusDays(12)}T21:00")
            date = date.plusDays(26 + n % 6)
            n++
        }

        // The second counts every cycle she has had for each date, and by the others a bedikah may count after sunset.
        val presets =
            listOf(
                PresetId.CHASSIDISH,
                PresetId.MORDECHAI_WILLIG,
                PresetId.SHULCHAN_ARUCH,
                PresetId.OVADIA_YOSEF,
            )
        for (preset in presets) {
            assertQuick("$preset, 5 years, ${h.entries.size} entries ($n cycles)") {
                Engine.computeTimeline(
                    h.entries,
                    Presets.of(preset),
                    h.place,
                    LocalDate(2026, 12, 1),
                    LocalDate(2027, 2, 28),
                    left = emptyList(),
                )
            }
        }
    }

    @Test
    fun aDaysCardIsAsQuickWhereEveryHefsekWasJustAfterSunset() {
        // Synthetic, under R. Ovadia Yosef: the day of each such hefsek depends on its cycle, however old.
        val rules = Presets.of(PresetId.OVADIA_YOSEF)
        val clock = HalachicClock(rules.time)
        val h = History()
        for (date in generateSequence(LocalDate(2022, 1, 2)) { it.plusDays(28) }.takeWhile { it.year < 2027 }) {
            h.sighting("${date}T08:15")
            h.add(EntryType.HEFSEK, clock.bedikahDeadline(date.plusDays(5), h.place) + 5.minutes)
            h.mikvah("${date.plusDays(12)}T22:30")
        }
        val today = LocalDate(2027, 1, 20)
        assertQuick("A day's card, 5 years") {
            Engine.snapshot(h.entries, rules, h.place, h.at("${today}T12:00"), clock).day(today)
        }
    }

    private fun assertQuick(
        what: String,
        run: () -> Unit,
    ) {
        repeat(WARM_UP) { run() }
        val budget = scaledBudget(BUDGET)
        val best = fastestCpuTime(budget, block = run)
        println("$what: fastest = $best, budget $budget")
        assertTrue(best < budget, "$what took $best, budget $budget")
        assertTrue(best > Duration.ZERO)
    }

    private companion object {
        const val WARM_UP = 20
        val BUDGET = 50.milliseconds
    }
}
