package app.fortyseah.ui.model

import app.fortyseah.engine.time.KosherZmanim
import app.fortyseah.engine.time.LuachZman
import app.fortyseah.engine.time.Measure
import app.fortyseah.engine.time.Shita
import app.fortyseah.engine.time.TimeRules
import app.fortyseah.engine.time.TwilightRule
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.tromso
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
        val next = LocalDate.fromEpochDays(date.toEpochDays() + 1)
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
        // Tromsø at midsummer: the sun never sets, so never gets 8.5° or 16.1° below the horizon.
        val june = LocalDate(2026, 6, 21)
        val rows =
            zmanimRows(
                zmanim.day(june, tromso),
                rules,
                zmanim.luach(june, tromso, mapOf(LuachZman.DAWN to LuachZman.DAWN.starting)),
                zmanim.calendarDay(june, false),
                zmanim.calendarDay(LocalDate(2026, 6, 22), false),
            )
        val missing = rows.filter { it.at == null }.map { it.title }
        assertTrue(missing.containsAll(listOf(LuachZman.DAWN.title, Zman.NIGHTFALL.title)))
        assertEquals(missing, rows.takeLast(missing.size).map { it.title })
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
