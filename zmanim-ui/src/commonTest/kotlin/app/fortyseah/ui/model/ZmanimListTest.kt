package app.fortyseah.ui.model

import app.fortyseah.engine.time.KosherZmanim
import app.fortyseah.engine.time.LuachZman
import app.fortyseah.engine.time.Measure
import app.fortyseah.engine.time.Shita
import app.fortyseah.engine.time.TimeRules
import app.fortyseah.engine.time.TwilightRule
import app.fortyseah.engine.time.plusDays
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.london
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours

class ZmanimListTest {
    private val rules = TimeRules(TwilightRule.DegreesBelowHorizon(8.5), 40)
    private val zmanim = KosherZmanim(rules)

    private fun list(
        date: LocalDate,
        luach: Map<LuachZman, List<Shita>> = emptyMap(),
    ): List<ZmanRow> {
        val next = date.plusDays(1)
        return zmanimRows(
            zmanim.day(date, brooklyn),
            rules,
            zmanim.luach(date, brooklyn, luach),
            zmanim.calendarDay(date, false),
            zmanim.calendarDay(next, false),
        )
    }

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
        val every = LuachZman.entries.associateWith { it.shitos }
        val rows = list(LocalDate(2026, 12, 9), every)
        assertEquals(rows.sortedBy { it.at }, rows)
        val dawn = rows.filter { it.title == LuachZman.DAWN.title }
        assertEquals(listOf(How.ByShita(Measure.Degrees(16.1)), How.ByShita(Measure.Minutes(72))), dawn.map { it.how })
        assertTrue(rows.any { it.title == LuachZman.MIDDAY.title })
        assertEquals(LuachZman.DAWN.title, rows.first().title)
    }

    @Test
    fun aTimeTheSunDoesNotReachComesLast() {
        // London at midsummer: the sun sets, but never gets 16.1° below the horizon, so there is no dawn.
        val june = LocalDate(2026, 6, 21)
        val rows =
            zmanimRows(
                zmanim.day(june, london),
                rules,
                zmanim.luach(june, london, LuachZman.entries.associateWith { it.starting }),
                zmanim.calendarDay(june, false),
                zmanim.calendarDay(LocalDate(2026, 6, 22), false),
            )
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
        // On Shabbos before Yom Tov, candles are lit after nightfall.
        val shabbos =
            generateSequence(LocalDate(2027, 1, 2)) { it.plusDays(7) }
                .first { zmanim.calendarDay(it.plusDays(1), false).yomTov != null }
        assertTrue(Zman.CANDLE_LIGHTING.title !in titles(shabbos))
        assertTrue(Zman.HAVDALAH.title in titles(LocalDate(2027, 4, 24)))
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
