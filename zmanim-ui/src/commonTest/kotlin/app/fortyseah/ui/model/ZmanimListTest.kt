package app.fortyseah.ui.model

import app.fortyseah.engine.time.KosherZmanim
import app.fortyseah.engine.time.TimeRules
import app.fortyseah.testing.TestPlaces.brooklyn
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ZmanimListTest {
    private val zmanim = KosherZmanim(TimeRules())

    private fun rows(
        date: LocalDate,
        full: Boolean = false,
    ): List<Zman> {
        val next = LocalDate.fromEpochDays(date.toEpochDays() + 1)
        return zmanimRows(
            zmanim.day(date, brooklyn),
            zmanim.calendarDay(date, false),
            zmanim.calendarDay(next, false),
            full,
        ).map { it.zman }
    }

    @Test
    fun weekdayFridayShabbos() {
        assertEquals(listOf(Zman.SUNRISE, Zman.SUNSET, Zman.NIGHTFALL), rows(LocalDate(2026, 12, 9)))
        assertEquals(
            listOf(Zman.SUNRISE, Zman.CANDLE_LIGHTING, Zman.SUNSET, Zman.NIGHTFALL),
            rows(LocalDate(2026, 12, 11)),
        )
        assertEquals(
            listOf(Zman.SUNRISE, Zman.SUNSET, Zman.HAVDALAH),
            rows(LocalDate(2026, 12, 12)),
        )
        assertEquals(Zman.entries.toList() - Zman.CANDLE_LIGHTING - Zman.HAVDALAH, rows(LocalDate(2026, 12, 9), true))
    }

    @Test
    fun yomTovNextToShabbos() {
        // Pesach 2027 begins Thursday April 22 in the diaspora: Thu and Fri are Yom Tov, then Shabbos.
        assertTrue(Zman.CANDLE_LIGHTING in rows(LocalDate(2027, 4, 21)))
        val thursday = rows(LocalDate(2027, 4, 22))
        assertTrue(Zman.CANDLE_LIGHTING !in thursday && Zman.HAVDALAH !in thursday)
        assertTrue(Zman.HAVDALAH in rows(LocalDate(2027, 4, 24)))
    }

    @Test
    fun nextIsTheFirstStillToCome() {
        val date = LocalDate(2026, 12, 9)
        val times = zmanim.day(date, brooklyn)
        val list =
            zmanimRows(
                times,
                zmanim.calendarDay(date, false),
                zmanim.calendarDay(LocalDate(2026, 12, 10), false),
                false,
            )
        assertEquals(Zman.SUNSET, nextZman(list, times.sunrise!! + kotlin.time.Duration.parse("1h")))
        assertNull(nextZman(list, times.nightfall!! + kotlin.time.Duration.parse("1h")))
    }
}
