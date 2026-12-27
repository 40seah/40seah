package app.fortyseah.ui.model

import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.holidayPicture
import app.fortyseah.engine.Engine
import app.fortyseah.engine.facts.Shade
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.SeparatedBy
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.sampleCycle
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
import kotlin.time.Instant

class CalendarGridTest {
    private val tz = brooklyn.timeZone
    private val settings = Presets.of(PresetId.CHASSIDISH)
    private val zmanim = KosherZmanim(settings.time)

    private val entries = sampleCycle().entries

    /** The engine's answer on Saturday, Dec 12, whose tints the grid draws. */
    private val snapshot = Engine.snapshot(entries, settings, brooklyn, Instant.parse("2026-12-12T17:00:00Z"))

    private fun grid(month: YearMonth): MonthGrid = spanGrid(month.days, false, snapshot)

    @Test
    fun gridIsWholeWeeksFromSunday() {
        val g = grid(YearMonth(2026, 12))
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
        // Tevet 5787 has 29 days: 1 Tevet is Friday 11 December 2026.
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
        val grid = spanGrid(days, true, snapshot)
        val cells = grid.weeks.flatten()
        val first = cells.first { it.date == LocalDate(2026, 12, 11) }
        assertEquals(1, first.day.hebrewDate.dayOfMonth)
        assertTrue(first.inMonth)
        assertEquals(false, cells.first { it.date == LocalDate(2026, 12, 10) }.inMonth)
        assertEquals(JewishCalendar.Parsha.VAYIGASH, cells.first { it.date == LocalDate(2026, 12, 19) }.day.parsha)
        assertNull(cells.first { it.date == LocalDate(2026, 12, 18) }.day.parsha)
        assertTrue(grid.hebrew)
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
        val week = grid(YearMonth(2026, 12)).weeks[1].associateBy { it.date.dayOfWeek }
        assertTrue(week.getValue(DayOfWeek.FRIDAY).restTime!!.begins)
        assertFalse(week.getValue(DayOfWeek.SATURDAY).restTime!!.begins)
        assertNull(week.getValue(DayOfWeek.THURSDAY).restTime)
    }

    @Test
    fun aBandIsRoundedWhereItsStretchBeginsEndsOrMeetsTheWeeksEdge() {
        val niddah = Shade(0f, 0.76f, SeparatedBy.NIDDAH)
        val seven = Shade(0.76f, 1f, SeparatedBy.SEVEN_DAYS)
        val hefsekDay = listOf(niddah, seven)
        // Midweek the niddah band runs in from the day before and meets the seven days: square at both ends.
        assertEquals(
            BandEnds(start = false, end = false),
            bandEnds(hefsekDay, niddah, weekStart = false, weekEnd = false),
        )
        assertEquals(
            BandEnds(start = false, end = false),
            bandEnds(hefsekDay, seven, weekStart = false, weekEnd = false),
        )
        // On Shabbos the seven days' band reaches the end of the week's row, and on Sunday niddah starts one.
        assertEquals(BandEnds(start = false, end = true), bandEnds(hefsekDay, seven, weekStart = false, weekEnd = true))
        assertEquals(
            BandEnds(start = true, end = false),
            bandEnds(hefsekDay, niddah, weekStart = true, weekEnd = false),
        )
        // An onah that starts at sunset and a sighting at midday begin inside the day, with nothing before them.
        val onah = Shade(0.68f, 1f, SeparatedBy.ONAH)
        assertEquals(
            BandEnds(start = true, end = false),
            bandEnds(listOf(onah), onah, weekStart = false, weekEnd = false),
        )
        val ending = Shade(0f, 0.3f, SeparatedBy.ONAH)
        assertEquals(
            BandEnds(start = false, end = true),
            bandEnds(listOf(ending), ending, weekStart = false, weekEnd = false),
        )
    }
}
