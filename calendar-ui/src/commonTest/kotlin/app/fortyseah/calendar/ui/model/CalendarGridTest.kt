package app.fortyseah.calendar.ui.model

import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.holidayPicture
import app.fortyseah.zmanim.KosherZmanim
import app.fortyseah.zmanim.hebrewMonthDays
import app.fortyseah.zmanim.plusDays
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.JewishCalendar
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CalendarGridTest {
    private val zmanim = KosherZmanim()
    private val today = LocalDate(2026, 12, 12)

    @Test
    fun gridIsWholeWeeksFromSunday() {
        val g = plainGrid(YearMonth(2026, 12).days, today)
        // December 2026 starts on a Tuesday and ends on a Thursday.
        assertEquals(5, g.weeks.size)
        assertTrue(g.weeks.all { it.size == 7 })
        assertEquals(
            DayOfWeek.SUNDAY,
            g.weeks
                .first()
                .first()
                .date.dayOfWeek,
        )
        assertEquals(
            LocalDate(2026, 11, 29),
            g.weeks
                .first()
                .first()
                .date,
        )
        assertTrue(
            g.weeks
                .flatten()
                .single { it.isToday }
                .date == LocalDate(2026, 12, 12),
        )
    }

    @Test
    fun hebrewMonthsRunFromTheFirstToTheLastHebrewDay() {
        // Teves 5787 has 29 days: 1 Teves is Friday 11 December 2026.
        val tevet = hebrewMonthDays(LocalDate(2026, 12, 12))
        assertEquals(LocalDate(2026, 12, 11)..LocalDate(2027, 1, 8), tevet)
        assertEquals(LocalDate(2027, 1, 9), hebrewMonthAt(LocalDate(2026, 12, 12), 1).start)
        assertEquals(
            LocalDate(2026, 12, 10),
            hebrewMonthAt(LocalDate(2026, 12, 12), -1).endInclusive,
        )
        assertEquals(tevet, hebrewMonthAt(LocalDate(2027, 1, 8), 0))
    }

    @Test
    fun hebrewMonthsBetweenIsTheOffsetOfTheMonthADayFallsIn() {
        val today = LocalDate(2026, 12, 12)
        assertEquals(0, hebrewMonthsBetween(today, LocalDate(2027, 1, 8)))
        assertEquals(1, hebrewMonthsBetween(today, LocalDate(2027, 1, 9)))
        assertEquals(-1, hebrewMonthsBetween(today, LocalDate(2026, 12, 10)))
        listOf(-3, 2, 7).forEach { offset ->
            val start = hebrewMonthAt(today, offset).start
            assertEquals(offset, hebrewMonthsBetween(today, start))
        }
    }

    @Test
    fun civilMonthsCountFromTodaysMonth() {
        val today = LocalDate(2026, 12, 12)
        assertEquals(YearMonth(2027, 2).days, monthAt(today, 2, hebrew = false))
        assertEquals(-13, monthsBetween(today, LocalDate(2025, 11, 30), hebrew = false))
    }

    /** The calendar's picker offers the first day of its earliest page to the last of its latest: both reachable. */
    @Test
    fun theEdgesOfTheCalendarsReachAreItsFirstAndLastPages() {
        val today = LocalDate(2026, 12, 12)
        for (hebrew in listOf(false, true)) {
            val first = monthAt(today, -120, hebrew).start
            val last = monthAt(today, 120, hebrew).endInclusive
            assertEquals(-120, monthsBetween(today, first, hebrew), "hebrew=$hebrew")
            assertEquals(120, monthsBetween(today, last, hebrew), "hebrew=$hebrew")
            assertEquals(-121, monthsBetween(today, first.plusDays(-1), hebrew), "hebrew=$hebrew")
        }
    }

    @Test
    fun aHebrewMonthGridCarriesHebrewDaysAndTheParsha() {
        val days = hebrewMonthDays(LocalDate(2026, 12, 12))
        val grid = plainGrid(days, today)
        val cells = grid.weeks.flatten()
        val first = cells.first { it.date == LocalDate(2026, 12, 11) }
        assertEquals(1, first.day.hebrewDate.dayOfMonth)
        assertTrue(first.inMonth)
        assertEquals(false, cells.first { it.date == LocalDate(2026, 12, 10) }.inMonth)
        assertEquals(JewishCalendar.Parsha.VAYIGASH, cells.first { it.date == LocalDate(2026, 12, 19) }.day.parsha)
        assertNull(cells.first { it.date == LocalDate(2026, 12, 18) }.day.parsha)
    }

    /** A week's marks as text: a picture, "=" for Yom Tov's line, "-" for a thinner one, "." for none. */
    private fun marksOf(sunday: LocalDate): String {
        val week = List(7) { zmanim.calendarDay(sunday.plusDays(it), inIsrael = false) }
        return holidayMarks(week).joinToString(" ") { mark ->
            val picture = mark?.picture?.takeIf { mark.first }?.name
            picture ?: mark?.let { if (it.isYomTov) "=" else "-" } ?: "."
        }
    }

    @Test
    fun aHolidayIsItsPictureThenALineAndThePictureAgainInANewWeek() {
        // Pesach 5787 is Thursday April 22 to Thursday April 29, 2027.
        assertEquals(". . . . MATZAH = -", marksOf(LocalDate(2027, 4, 18)))
        assertEquals("MATZAH - - = = . .", marksOf(LocalDate(2027, 4, 25)))
        // Succos 5787: Hoshana Rabba is the sukkah's last line, and Shemini Atzeres and Simchas Torah share a scroll.
        assertEquals("SUKKAH - - - - - TORAH", marksOf(LocalDate(2026, 9, 27)))
        assertEquals("TORAH . . . . . .", marksOf(LocalDate(2026, 10, 4)))
        // Tisha B'Av 5787, Thursday August 12, 2027, has a thin line and no picture; Tu B'Av, that Wednesday, nothing.
        assertEquals(". . . . - . .", marksOf(LocalDate(2027, 8, 8)))
        assertEquals(". . . . . . .", marksOf(LocalDate(2027, 8, 15)))
    }

    @Test
    fun everyHolidayHasItsOwnPicture() {
        // Each on its first day in 5787, by KosherKotlin's own names.
        val pictures =
            mapOf(
                "Rosh Hashana" to LocalDate(2026, 9, 12),
                "Yom Kippur" to LocalDate(2026, 9, 21),
                "Succos" to LocalDate(2026, 9, 26),
                "Shemini Atzeres" to LocalDate(2026, 10, 3),
                "Chanukah 1" to LocalDate(2026, 12, 5),
                "Purim" to LocalDate(2027, 3, 23),
                "Pesach" to LocalDate(2027, 4, 22),
                "Shavuos" to LocalDate(2027, 6, 11),
            ).map { (name, date) ->
                val day = zmanim.calendarDay(date, inIsrael = false)
                assertEquals(name, day.names(inHebrew = false).single())
                day.holidayPicture
            }
        assertEquals(
            listOf(
                LineIcon.SHOFAR,
                LineIcon.GLOSSARY,
                LineIcon.SUKKAH,
                LineIcon.TORAH,
                LineIcon.MENORAH,
                LineIcon.HAMANTASCH,
                LineIcon.MATZAH,
                LineIcon.LUCHOS,
            ),
            pictures,
        )
    }

    @Test
    fun aDayOfTheGridHasWhenShabbosBeginsAndEnds() {
        val week = plainGrid(YearMonth(2026, 12).days, today).weeks[1].associateBy { it.date.dayOfWeek }
        assertTrue(week.getValue(DayOfWeek.FRIDAY).restTime!!.begins)
        assertFalse(week.getValue(DayOfWeek.SATURDAY).restTime!!.begins)
        assertNull(week.getValue(DayOfWeek.THURSDAY).restTime)
    }
}
