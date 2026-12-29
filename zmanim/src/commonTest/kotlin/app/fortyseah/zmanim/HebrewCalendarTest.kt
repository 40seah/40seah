package app.fortyseah.zmanim

import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewDateFormatter
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewMonth
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.JewishCalendar
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.JewishDate
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HebrewCalendarTest {
    private val zmanim = KosherZmanim()

    private fun abroad(date: LocalDate) = zmanim.calendarDay(date, inIsrael = false)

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
    fun aDayYearsLaterIsTheSameHebrewDate() {
        fun twoYearsAfter(
            month: HebrewMonth,
            day: Int,
        ) = zmanim.hebrewDate(JewishDate(5785, month, day).gregorianLocalDate.plusHebrewYears(2))
        // 5787 is a leap year, and 5785 and 5786 are not. An Adar becomes Adar II.
        assertEquals(HebrewLocalDate(5787, HebrewMonth.ADAR_II, 14), twoYearsAfter(HebrewMonth.ADAR, 14))
        assertEquals(HebrewLocalDate(5787, HebrewMonth.NISSAN, 1), twoYearsAfter(HebrewMonth.NISSAN, 1))
        // A 30th stays one where that month has it, whatever the months between have.
        assertEquals(HebrewLocalDate(5787, HebrewMonth.KISLEV, 30), twoYearsAfter(HebrewMonth.KISLEV, 30))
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
        assertTrue(abroad(secondDay).isYomTov)
        val inIsrael = zmanim.calendarDay(secondDay, inIsrael = true)
        assertFalse(inIsrael.isYomTov)
        assertEquals(JewishCalendar.CHOL_HAMOED_PESACH, inIsrael.holiday)
    }

    @Test
    fun roshHashanaIsTwoDaysEverywhere() {
        val secondDay = LocalDate(2026, 9, 13)
        assertTrue(zmanim.calendarDay(secondDay, inIsrael = true).isYomTov)
        assertTrue(abroad(secondDay).isYomTov)
    }

    /** The names are KosherKotlin's own; this pins which ones a day gets, not how they are spelled. */
    @Test
    fun aDayHasItsHolidaysNameAndItsRoshChodeshs() {
        val library = HebrewDateFormatter()
        // 30 Kislev 5785 is the sixth day of Chanukah and the first of Rosh Chodesh Teves.
        val both = LocalDate(2024, 12, 31)
        val expected = JewishCalendar(both).let { listOf(library.formatYomTov(it), library.formatRoshChodesh(it)) }
        assertTrue(expected.none(String::isEmpty))
        val day = abroad(both)
        assertEquals(expected, day.names(inHebrew = false))
        assertEquals(2, day.names(inHebrew = true).size)
        assertTrue(day.names(inHebrew = true).none { name -> name.any { it in 'a'..'z' } })
        assertEquals(emptyList(), abroad(LocalDate(2026, 12, 15)).names(inHebrew = false))
    }

    @Test
    fun yomKippurAndTishaBav() {
        assertTrue(abroad(LocalDate(2026, 9, 21)).isYomKippur)
        // 9 Av 5786 is Thursday 23 July 2026.
        val tishaBav = abroad(LocalDate(2026, 7, 23))
        assertTrue(tishaBav.isTishaBav)
        assertFalse(tishaBav.isRestDay)
    }

    @Test
    fun shabbosIsARestDay() {
        val shabbos = abroad(LocalDate(2026, 12, 12))
        assertTrue(shabbos.isShabbos)
        assertTrue(shabbos.isRestDay)
        assertFalse(abroad(LocalDate(2026, 12, 11)).isRestDay)
    }

    @Test
    fun parshaOnShabbosOnly() {
        // Shabbos 9 Teves 5787 reads Vayigash; Friday has no reading of its own.
        assertEquals(
            JewishCalendar.Parsha.VAYIGASH,
            abroad(LocalDate(2026, 12, 19)).parsha,
        )
        assertNull(abroad(LocalDate(2026, 12, 18)).parsha)
        // Rosh Hashana 5787 falls on Shabbos: a Yom Tov reading, not a parsha.
        assertNull(abroad(LocalDate(2026, 9, 12)).parsha)
    }

    @Test
    fun theOmerHasItsDayAndItsWholeWeeksAndDays() {
        // The night of Sunday 16 May 2027 counts the 25th, which goes with Monday's daytime.
        val omer = abroad(LocalDate(2027, 5, 17)).omer!!
        assertEquals(listOf(25, 3, 4), listOf(omer.day, omer.weeks, omer.days))
        assertEquals(Omer(1), abroad(LocalDate(2027, 4, 23)).omer)
        assertEquals(Omer(49), abroad(LocalDate(2027, 6, 10)).omer)
        assertNull(abroad(LocalDate(2027, 4, 22)).omer)
        assertNull(abroad(LocalDate(2027, 6, 11)).omer)
    }

    @Test
    fun chanukahHasEightDays() {
        // 25 Kislev 5787 is Shabbos 5 December 2026.
        val days = (-1..8).map { abroad(LocalDate(2026, 12, 5).plusDays(it)).dayOfChanukah }
        assertEquals(listOf(null, 1, 2, 3, 4, 5, 6, 7, 8, null), days)
    }

    @Test
    fun theMoladOfShabbosMevorchimIsTheComingMonths() {
        // Shabbos Mevorchim of Adar II 5787, whose molad KosherKotlin gives on a day of that month.
        val shabbos = abroad(LocalDate(2027, 3, 6))
        assertTrue(shabbos.isShabbosMevorchim)
        assertFalse(abroad(LocalDate(2027, 3, 13)).isShabbosMevorchim)

        fun JewishDate.announced() = listOf(gregorianLocalDate, moladHours, moladMinutes, moladChalakim)
        assertEquals(LocalDate(2027, 3, 8), shabbos.comingMolad.gregorianLocalDate)
        assertEquals(JewishCalendar(LocalDate(2027, 3, 13)).molad.announced(), shabbos.comingMolad.announced())
        // The day itself stays as it was.
        assertEquals(LocalDate(2027, 3, 6), shabbos.date)
    }

    @Test
    fun veseinTalUmatarStartsByTheTekufahAbroadAndInCheshvanInIsrael() {
        val abroad = LocalDate(2027, 12, 5)
        val inIsrael = LocalDate(2027, 11, 6) // 6 Cheshvan 5788
        for ((date, israel) in listOf(abroad to false, inIsrael to true)) {
            val days = (-1..1).map { zmanim.calendarDay(date.plusDays(it), israel) }
            assertEquals(listOf(false, true, false), days.map { it.isVeseinTalUmatarStartingTonight })
        }
    }

    @Test
    fun dafYomiHasTheLibrarysNames() {
        // KosherKotlin's own: a cycle of the Bavli began on 5 January 2020, of the Yerushalmi on 14 November 2022.
        val berachos = abroad(LocalDate(2020, 1, 5))
        assertEquals("Berachos 2", berachos.reading(Limud.DAF_YOMI_BAVLI, inHebrew = false))
        assertEquals("ברכות ב׳", berachos.reading(Limud.DAF_YOMI_BAVLI, inHebrew = true))
        val yerushalmi = abroad(LocalDate(2022, 11, 14))
        assertEquals("Berachos 1", yerushalmi.reading(Limud.DAF_YOMI_YERUSHALMI, inHebrew = false))
        assertEquals("ברכות א׳", yerushalmi.reading(Limud.DAF_YOMI_YERUSHALMI, inHebrew = true))
        assertEquals(
            "No Daf Today",
            abroad(LocalDate(2026, 9, 21)).reading(Limud.DAF_YOMI_YERUSHALMI, inHebrew = false),
        )
    }

    @Test
    fun theDaysOtherLearningHasLimudimsNames() {
        val day = abroad(LocalDate(2026, 12, 29))
        assertEquals(
            listOf("Sukkah 37b", "Negaim 12:1-2", "Vows 6", "Rebels 4-6"),
            OTHER_THAN_THE_DAF.map { day.reading(it, inHebrew = false) },
        )
        assertEquals(
            listOf("סוכה ל״ז ב", "נגעים 12:1-2", "הלכות נדרים פרק ו", "הלכות ממרים פרק 4-6"),
            OTHER_THAN_THE_DAF.map { day.reading(it, inHebrew = true) },
        )
    }

    @Test
    fun learningBeforeItsCycleBeganIsNone() {
        for ((limud, first) in FIRST_DAYS) {
            assertNull(abroad(first.eveningBefore()).reading(limud, inHebrew = false), "$limud")
            assertNotNull(abroad(first).reading(limud, inHebrew = false), "$limud")
        }
        assertEquals(Limud.entries.toSet(), FIRST_DAYS.keys)
    }

    private companion object {
        val OTHER_THAN_THE_DAF = Limud.entries - Limud.DAF_YOMI_BAVLI - Limud.DAF_YOMI_YERUSHALMI

        /** The first day anyone learned each. */
        val FIRST_DAYS =
            mapOf(
                Limud.DAF_YOMI_BAVLI to LocalDate(1923, 9, 11),
                Limud.DAF_YOMI_YERUSHALMI to LocalDate(1980, 2, 2),
                Limud.AMUD_YOMI to LocalDate(2023, 10, 16),
                Limud.MISHNA_YOMIS to LocalDate(1947, 5, 20),
                Limud.RAMBAM_ONE_PEREK to LocalDate(1984, 4, 29),
                Limud.RAMBAM_THREE_PERAKIM to LocalDate(1984, 4, 29),
            )
    }
}
