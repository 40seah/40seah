package app.fortyseah.engine.facts

import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.hefsekDeadline
import app.fortyseah.testing.REMINDED
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.chassidishClock
import app.fortyseah.testing.mikvahAhead
import app.fortyseah.testing.mikvahDue
import app.fortyseah.testing.nightfall
import app.fortyseah.testing.onah
import app.fortyseah.testing.sampleCycle
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.testing.sampleSighting
import app.fortyseah.testing.sunset
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.plusDays
import app.fortyseah.zmanim.roundedEarlier
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** What the engine tells her to the minute; a screen cuts the seconds, so only what is rounded later has moved. */
class RoundedMinutesTest {
    private val thursday = LocalDate(2026, 12, 10)
    private val friday = thursday.plusDays(1)

    private fun Snapshot.todaysTimes(): List<Instant> =
        today.view.lines.flatMap {
            when (it) {
                is StatusLine.HefsekBy -> listOf(it.deadline)
                is StatusLine.NextHefsek -> listOf(it.deadline)
                is StatusLine.AfterNightfall -> listOf(it.at)
                is StatusLine.MikvahEntered -> listOf(it.at)
                is StatusLine.OnahTimes -> listOf(it.start, it.end)
                is StatusLine.NextOnahToday -> listOf(it.start)
                else -> emptyList()
            }
        }

    private inline fun <reified T : Occasion> Snapshot.next(): T = occasions(1).filterIsInstance<T>().first()

    /** Every time the engine names, by what it is: the exact moment, and what she is told. */
    private fun told(): Map<String, Pair<Instant, Instant>> {
        val hefsekBy = sunset(LocalDate(2026, 12, 3))
        val hefsek = sampleSighting().run { snapshot(at("2026-12-03T10:00")) }
        val awaited = sampleSighting().run { snapshot(at("2026-12-03T19:00")) }
        val nextHefsekBy = chassidishClock.hefsekDeadline(LocalDate(2026, 12, 4), brooklyn)
        val night = nightfall(thursday)
        val due = sampleSeparation().run { snapshot(at("2026-12-10T12:00"), REMINDED) }
        val entered = sampleSeparation().mikvahAhead(thursday).run { snapshot(at("2026-12-10T12:00")) }
        val fridayNight = nightfall(friday)
        val eve = sampleSeparation("2026-12-04T14:00").mikvahAhead(friday).run { snapshot(at("2026-12-11T10:00")) }
        val shabbos = eve.next<Occasion.Rest>()
        val apart = assertIs<RestState.SeparatedPart>(shabbos.state).spans.single()
        val cycle = sampleCycle()
        val onahs = cycle.timeline("2026-12-20", "2027-01-10")
        val onah = onahs.onah("day of 2026-12-28")!!
        val before = cycle.run { snapshot(at("2026-12-27T12:00")) }
        val toCome = onahs.onahs.first { it.start > before.now }
        val during = cycle.run { snapshot(at("2026-12-28T12:00")) }
        val (starts, ends) = during.todaysTimes()
        val onCard = before.day(LocalDate(2026, 12, 28)).onahs.first { it.onah == Onah.DAY }
        val willig = Presets.of(PresetId.MORDECHAI_WILLIG)
        val bestNextDay = cycle.run { snapshot(at("2026-12-28T12:00"), willig) }.next<Occasion.BedikahAfterOnah>()
        val dayAfter = chassidishClock.boundaries(LocalDate(2026, 12, 29), brooklyn).sunrise
        // Day 30 is Friday, 1 January, so its bedikah is best made on Shabbos.
        val onErevShabbos = mikvahDue(LocalDate(2026, 12, 15)).apply { mikvah("2026-12-15T20:00") }
        val bestOnShabbos =
            onErevShabbos.run { snapshot(at("2027-01-01T12:00"), willig) }.next<Occasion.BedikahAfterOnah>()
        return mapOf(
            "hefsek by, Today" to (hefsekBy to hefsek.todaysTimes().single()),
            "hefsek by, reminder" to (hefsekBy to hefsek.next<Occasion.Hefsek>().at),
            "next hefsek by, Today" to (nextHefsekBy to awaited.todaysTimes().single()),
            "bedikah by, reminder" to due.next<Occasion.BedikahDay>().run { sunset(date) to at },
            "onah to come, Today" to (toCome.start to before.todaysTimes().single()),
            "onah starts, Today" to (onah.start to starts),
            "onah ends, Today" to (onah.end to ends),
            "onah starts, day card" to (onah.start to onCard.start),
            "onah ends, day card" to (onah.end to onCard.end),
            "bedikah after the onah, reminder" to (onah.end to during.next<Occasion.BedikahAfterOnah>().at),
            "bedikah best the next day, reminder" to (dayAfter to bestNextDay.at),
            "bedikah best on Shabbos, reminder" to (nightfall(LocalDate(2027, 1, 2)) to bestOnShabbos.at),
            "onah to come, reminder" to (toCome.start to before.next<Occasion.OnahStart>().at),
            "mikvah night, Today" to (night to due.todaysTimes().single()),
            "mikvah entered, Today" to (night to entered.todaysTimes().single()),
            "mikvah night, reminder" to (night to due.next<Occasion.Mikvah>().at),
            "mikvah counts from" to (night to due.mikvahNights.countsFrom!!),
            "apart on Shabbos from" to (shabbos.at to apart.start),
            "apart on Shabbos until" to (fridayNight to apart.endExclusive),
            "mikvah night, before Shabbos" to (fridayNight to shabbos.mikvahNight!!),
        )
    }

    @Test
    fun onlyWhatBeginsOrPermitsIsToldAMinuteLater() {
        val moved = told().mapValues { (_, times) -> times.second - times.first.roundedEarlier() }
        assertEquals(setOf(0.minutes, 1.minutes), moved.values.toSet(), "$moved")
        assertEquals(
            setOf(
                "onah ends, Today",
                "onah ends, day card",
                "bedikah after the onah, reminder",
                "bedikah best the next day, reminder",
                "bedikah best on Shabbos, reminder",
                "mikvah night, Today",
                "mikvah entered, Today",
                "mikvah night, reminder",
                "mikvah counts from",
                "apart on Shabbos until",
                "mikvah night, before Shabbos",
            ),
            moved.filterValues { it == 1.minutes }.keys,
        )
    }
}
