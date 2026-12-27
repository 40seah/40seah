package app.fortyseah.zmanim

import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewDateFormatter
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewMonth
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.JewishCalendar
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HebrewCalendarTest {
    private val zmanim = KosherZmanim()

    @Test
    fun hebrewDatesOfKnownDays() {
        // Rosh Hashana 5787 (a leap year) is Shabbos, 12 September 2026.
        assertEquals(
            HebrewLocalDate(5787, HebrewMonth.TISHREI, 1),
            zmanim.hebrewDate(LocalDate(2026, 9, 12)),
        )
        // 15 Nissan 5786, first day of Pesach, is Thursday 2 April 2026.
        assertEquals(
            HebrewLocalDate(5786, HebrewMonth.NISSAN, 15),
            zmanim.hebrewDate(LocalDate(2026, 4, 2)),
        )
        // 5784 was a leap year: Purim (14 Adar II) was 24 March 2024.
        assertEquals(
            HebrewLocalDate(5784, HebrewMonth.ADAR_II, 14),
            zmanim.hebrewDate(LocalDate(2024, 3, 24)),
        )
    }

    @Test
    fun aMonthKnowsItsLength() {
        // Cheshvan and Kislev vary: 29 and 30 days in 5786, 30 and 30 in 5785.
        assertEquals(29, zmanim.hebrewDate(LocalDate(2025, 11, 1)).monthLength)
        assertEquals(30, zmanim.hebrewDate(LocalDate(2025, 12, 1)).monthLength)
        assertEquals(30, zmanim.hebrewDate(LocalDate(2024, 11, 15)).monthLength)
        // Adar has 30 days as Adar I of a leap year and 29 otherwise.
        assertEquals(30, zmanim.hebrewDate(LocalDate(2024, 2, 20)).monthLength)
        assertEquals(29, zmanim.hebrewDate(LocalDate(2026, 2, 20)).monthLength)
    }

    @Test
    fun aDayMonthsLaterStaysOnThe29thOnceAMonthHadNo30th() {
        val first = LocalDate(2024, 2, 9) // 30 Shevat 5784, a leap year: Adar I has 30 days, Adar II 29 and Nissan 30.
        assertEquals(30, zmanim.hebrewDate(first).dayOfMonth)
        val later = (1..3).map { zmanim.hebrewDate(first.plusHebrewMonths(it)) }
        assertEquals(
            listOf(
                HebrewLocalDate(5784, HebrewMonth.ADAR, 30),
                HebrewLocalDate(5784, HebrewMonth.ADAR_II, 29),
                HebrewLocalDate(5784, HebrewMonth.NISSAN, 29),
            ),
            later,
        )
    }

    @Test
    fun hebrewNumeralsOfDaysAndYears() {
        val days = mapOf(1 to "א׳", 10 to "י׳", 11 to "י״א", 15 to "ט״ו", 16 to "ט״ז", 29 to "כ״ט", 30 to "ל׳")
        days.forEach { (day, letters) -> assertEquals(letters, hebrewNumeral(day)) }
        assertEquals("טו", hebrewNumeral(15, marks = false))
        assertEquals("ל", hebrewNumeral(30, marks = false))
        // Years leave out the thousands.
        assertEquals("תשפ״ז", hebrewNumeral(5787))
        assertEquals("תת״ק", hebrewNumeral(900))
        assertEquals("ו׳ אלפים", hebrewNumeral(6000))
        assertFailsWith<IllegalArgumentException> { hebrewNumeral(0) }
    }

    @Test
    fun pesachIsOneDayInIsraelAndTwoOutside() {
        val secondDay = LocalDate(2026, 4, 3)
        assertTrue(zmanim.calendarDay(secondDay, inIsrael = false).isYomTov)
        val inIsrael = zmanim.calendarDay(secondDay, inIsrael = true)
        assertFalse(inIsrael.isYomTov)
        assertEquals(JewishCalendar.CHOL_HAMOED_PESACH, inIsrael.holiday)
    }

    @Test
    fun roshHashanaIsTwoDaysEverywhere() {
        val secondDay = LocalDate(2026, 9, 13)
        assertTrue(zmanim.calendarDay(secondDay, inIsrael = true).isYomTov)
        assertTrue(zmanim.calendarDay(secondDay, inIsrael = false).isYomTov)
    }

    /** The names are KosherKotlin's own; this pins which ones a day gets, not how they are spelled. */
    @Test
    fun aDayHasItsHolidaysNameAndItsRoshChodeshs() {
        val library = HebrewDateFormatter()
        // 30 Kislev 5785 is the sixth day of Chanukah and the first of Rosh Chodesh Teves.
        val both = LocalDate(2024, 12, 31)
        val expected = JewishCalendar(both).let { listOf(library.formatYomTov(it), library.formatRoshChodesh(it)) }
        assertTrue(expected.none(String::isEmpty))
        val day = zmanim.calendarDay(both, inIsrael = false)
        assertEquals(expected, day.names(inHebrew = false))
        assertEquals(2, day.names(inHebrew = true).size)
        assertTrue(day.names(inHebrew = true).none { name -> name.any { it in 'a'..'z' } })
        assertEquals(emptyList(), zmanim.calendarDay(LocalDate(2026, 12, 15), inIsrael = false).names(inHebrew = false))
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
        // Shabbos 9 Teves 5787 reads Vayigash; Friday has no reading of its own.
        assertEquals(
            JewishCalendar.Parsha.VAYIGASH,
            zmanim.calendarDay(LocalDate(2026, 12, 19), inIsrael = false).parsha,
        )
        assertNull(zmanim.calendarDay(LocalDate(2026, 12, 18), inIsrael = false).parsha)
        // Rosh Hashana 5787 falls on Shabbos: a Yom Tov reading, not a parsha.
        assertNull(zmanim.calendarDay(LocalDate(2026, 9, 12), inIsrael = false).parsha)
    }
}
