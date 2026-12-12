package app.fortyseah.engine.time

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HebrewCalendarTest {
    private val zmanim = KosherZmanim()

    @Test
    fun hebrewDatesOfKnownDays() {
        // Rosh Hashana 5787 (a leap year) is Shabbos, 12 September 2026.
        assertEquals(
            HebrewDate(5787, HebrewMonth.TISHREI, 1, isLeapYear = true),
            zmanim.hebrewDate(LocalDate(2026, 9, 12)),
        )
        // 15 Nisan 5786, first day of Pesach, is Thursday 2 April 2026.
        assertEquals(
            HebrewDate(5786, HebrewMonth.NISAN, 15, isLeapYear = false),
            zmanim.hebrewDate(LocalDate(2026, 4, 2)),
        )
        // 5784 was a leap year: Purim (14 Adar II) was 24 March 2024.
        assertEquals(
            HebrewDate(5784, HebrewMonth.ADAR_II, 14, isLeapYear = true),
            zmanim.hebrewDate(LocalDate(2024, 3, 24)),
        )
    }

    @Test
    fun pesachIsOneDayInIsraelAndTwoOutside() {
        val secondDay = LocalDate(2026, 4, 3)
        assertEquals(YomTov.PESACH, zmanim.calendarDay(secondDay, inIsrael = false).yomTov)
        assertNull(zmanim.calendarDay(secondDay, inIsrael = true).yomTov)
    }

    @Test
    fun roshHashanaIsTwoDaysEverywhere() {
        val secondDay = LocalDate(2026, 9, 13)
        assertEquals(YomTov.ROSH_HASHANA, zmanim.calendarDay(secondDay, inIsrael = true).yomTov)
        assertEquals(YomTov.ROSH_HASHANA, zmanim.calendarDay(secondDay, inIsrael = false).yomTov)
    }

    @Test
    fun yomKippurAndTishaBav() {
        assertTrue(zmanim.calendarDay(LocalDate(2026, 9, 21), inIsrael = false).isYomKippur)
        // 9 Av 5786 is Thursday 23 July 2026.
        val tishaBav = zmanim.calendarDay(LocalDate(2026, 7, 23), inIsrael = false)
        assertTrue(tishaBav.isTishaBav)
        assertFalse(tishaBav.isRestDay)
    }

    @Test
    fun shabbosIsARestDay() {
        val shabbos = zmanim.calendarDay(LocalDate(2026, 12, 12), inIsrael = false)
        assertTrue(shabbos.isShabbos)
        assertTrue(shabbos.isRestDay)
        assertFalse(zmanim.calendarDay(LocalDate(2026, 12, 11), inIsrael = false).isRestDay)
    }

    @Test
    fun parshaOnShabbosOnly() {
        // Shabbos 9 Tevet 5787 reads Vayigash; Friday has no reading of its own.
        assertEquals(Parsha.VAYIGASH, zmanim.parsha(LocalDate(2026, 12, 19), inIsrael = false))
        assertNull(zmanim.parsha(LocalDate(2026, 12, 18), inIsrael = false))
        // Rosh Hashana 5787 falls on Shabbos: a Yom Tov reading, not a parsha.
        assertNull(zmanim.parsha(LocalDate(2026, 9, 12), inIsrael = false))
    }
}
