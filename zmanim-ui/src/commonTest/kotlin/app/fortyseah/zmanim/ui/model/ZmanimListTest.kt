package app.fortyseah.zmanim.ui.model

import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.fairbanks
import app.fortyseah.testing.TestPlaces.london
import app.fortyseah.testing.chabadClock
import app.fortyseah.testing.everyShita
import app.fortyseah.testing.startingShitos
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.KosherZmanim
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Measure
import app.fortyseah.zmanim.Shita
import app.fortyseah.zmanim.TimeRules
import app.fortyseah.zmanim.TwilightRule
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.plusDays
import app.fortyseah.zmanim.roundedEarlier
import app.fortyseah.zmanim.roundedLater
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours

class ZmanimListTest {
    private val rules = TimeRules(TwilightRule.DegreesBelowHorizon(8.5), 40)
    private val zmanim = KosherZmanim(rules)

    private val clock = HalachicClock(rules)

    private fun list(
        date: LocalDate,
        luach: Map<LuachZman, List<Shita>> = emptyMap(),
    ): List<ZmanRow> = zmanimDay(date, brooklyn, clock, luach).rows

    private fun titles(
        date: LocalDate,
        luach: Map<LuachZman, List<Shita>> = emptyMap(),
    ): List<StringResource> = list(date, luach).map { it.title }

    private fun titles(vararg zmanim: Zman) = zmanim.map { it.title }

    @Test
    fun weekdayFridayShabbos() {
        assertEquals(titles(Zman.SUNRISE, Zman.SUNSET, Zman.NIGHTFALL), titles(LocalDate(2026, 12, 9)))
        assertEquals(
            titles(Zman.SUNRISE, Zman.CANDLE_LIGHTING, Zman.SUNSET, Zman.NIGHTFALL),
            titles(LocalDate(2026, 12, 11)),
        )
        assertEquals(titles(Zman.SUNRISE, Zman.SUNSET, Zman.HAVDALAH), titles(LocalDate(2026, 12, 12)))
    }

    @Test
    fun luachTimesTakeTheirPlaceByTheClock() {
        val rows = list(LocalDate(2026, 12, 9), everyShita)
        assertEquals(rows.sortedBy { it.at }, rows)
        val dawn = rows.filter { it.title == LuachZman.DAWN.title }
        assertEquals(
            LuachZman.DAWN.shitos
                .map(How::ByShita)
                .toSet(),
            dawn.map { it.how }.toSet(),
        )
        // With one shita alone there is none to name.
        assertNull(rows.single { it.title == LuachZman.MIDDAY.title }.how)
        assertEquals(LuachZman.DAWN.title, rows.first().title)
    }

    @Test
    fun aHavdalahLaterThanNightfallHasARowOfItsOwn() {
        fun rows(
            date: LocalDate,
            clock: HalachicClock,
        ) = zmanimDay(date, brooklyn, clock, emptyMap()).rows
        val shabbos = LocalDate(2026, 12, 12)
        val rows = rows(shabbos, chabadClock)
        assertEquals(titles(Zman.SUNRISE, Zman.SUNSET, Zman.NIGHTFALL, Zman.HAVDALAH), rows.map { it.title })
        assertEquals(How.AfterSunset(Measure.Degrees(8.5)), rows.last().how)
        val ends = checkNotNull(KosherZmanim(chabadClock.rules).day(shabbos, brooklyn).havdalah)
        assertTrue(ends < ends.roundedLater(), "$ends has seconds to round")
        assertEquals(ends.roundedLater(), rows.last().at)
        assertFalse(Zman.HAVDALAH.title in rows(LocalDate(2026, 12, 9), chabadClock).map { it.title })
        // In Fairbanks in June the sun reaches neither, and neither takes the other's measure.
        val neither = zmanimDay(LocalDate(2026, 6, 20), fairbanks, chabadClock, emptyMap()).rows.takeLast(2)
        assertEquals(listOf(null, null), neither.map { it.at })
        assertEquals(listOf(6.0, 8.5).map { How.AfterSunset(Measure.Degrees(it)) }, neither.map { it.how })
        // Sooner than a nightfall she set, it waits for that, so there is one row again.
        val late = HalachicClock(chabadClock.rules.copy(nightfall = TimeRules().nightfall))
        assertEquals(titles(Zman.SUNRISE, Zman.SUNSET, Zman.HAVDALAH), rows(shabbos, late).map { it.title })
    }

    @Test
    fun aTimeTheSunDoesNotReachComesLast() {
        // London at midsummer: the sun sets, but never gets 16.1° below the horizon, so there is no dawn.
        val june = LocalDate(2026, 6, 21)
        val rows = zmanimDay(june, london, clock, startingShitos).rows
        assertEquals(LuachZman.DAWN.title, rows.last().title)
        assertNull(rows.last().at)
        assertTrue(rows.dropLast(1).all { it.at != null })
    }

    @Test
    fun eachCalendarRowSaysHowItIsFound() {
        val rows = list(LocalDate(2026, 12, 11)).associate { it.title to it.how }
        assertEquals(How.SeaLevel, rows[Zman.SUNRISE.title])
        assertEquals(How.BeforeSunset(40), rows[Zman.CANDLE_LIGHTING.title])
        assertEquals(How.AfterSunset(Measure.Degrees(8.5)), rows[Zman.NIGHTFALL.title])
    }

    @Test
    fun yomTovNextToShabbos() {
        // Pesach 2027 begins Thursday April 22 in the diaspora: Thu and Fri are Yom Tov, then Shabbos.
        assertTrue(Zman.CANDLE_LIGHTING.title in titles(LocalDate(2027, 4, 21)))
        val thursday = titles(LocalDate(2027, 4, 22))
        assertTrue(Zman.CANDLE_LIGHTING.title !in thursday && Zman.HAVDALAH.title !in thursday)
        // On Friday candles for Shabbos are lit before sunset, though it is Yom Tov.
        val friday = titles(LocalDate(2027, 4, 23))
        assertTrue(Zman.CANDLE_LIGHTING.title in friday && Zman.HAVDALAH.title !in friday)
        // On Shabbos 19 May 2029, the eve of Shavuos, candles are lit after nightfall.
        assertTrue(Zman.CANDLE_LIGHTING.title !in titles(LocalDate(2029, 5, 19)))
        assertTrue(Zman.HAVDALAH.title in titles(LocalDate(2027, 4, 24)))
    }

    @Test
    fun theTimesOfSomeDaysOnlyAreListedOnThoseAlone() {
        fun listed(zman: LuachZman) =
            List(30) { LocalDate(2027, 4, 9).plusDays(it) }.filter { date ->
                zman.title in titles(date, mapOf(zman to zman.shitos.take(1)))
            }
        // Erev Pesach 5787, then seven days after the molad of Nissan and halfway from it to the next.
        val dates =
            mapOf(
                LuachZman.LATEST_EATING_CHAMETZ to LocalDate(2027, 4, 21),
                LuachZman.LATEST_BURNING_CHAMETZ to LocalDate(2027, 4, 21),
                LuachZman.EARLIEST_KIDDUSH_LEVANA to LocalDate(2027, 4, 13),
                LuachZman.LATEST_KIDDUSH_LEVANA to LocalDate(2027, 4, 21),
            )
        assertEquals(dates.mapValues { listOf(it.value) }, dates.mapValues { listed(it.key) })
    }

    @Test
    fun everyRowIsToTheMinuteOnItsStrictSide() {
        val date = LocalDate(2026, 12, 9)
        val times = zmanim.day(date, brooklyn)
        val exact = listOf(times.sunrise, times.sunset, times.nightfall).map { checkNotNull(it) }
        val shown = listOf(exact[0].roundedLater(), exact[1].roundedEarlier(), exact[2].roundedLater())
        assertEquals(shown, list(date).map { it.at })
        assertEquals(shown, clock.boundaries(date, brooklyn).keyRows().map { it.at })
    }

    @Test
    fun nextIsTheFirstStillToCome() {
        val date = LocalDate(2026, 12, 9)
        val times = zmanim.day(date, brooklyn)
        val rows = list(date)
        assertEquals(Zman.SUNSET.title, nextZman(rows, times.sunrise!! + 1.hours)?.title)
        assertNull(nextZman(rows, times.nightfall!! + 1.hours))
    }
}
