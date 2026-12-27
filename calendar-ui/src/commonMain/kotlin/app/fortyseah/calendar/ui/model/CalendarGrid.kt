package app.fortyseah.calendar.ui.model

import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.holidayPicture
import app.fortyseah.zmanim.CalendarDay
import app.fortyseah.zmanim.RestTime
import app.fortyseah.zmanim.hebrewDate
import app.fortyseah.zmanim.hebrewMonthDays
import app.fortyseah.zmanim.plusDays
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateRange
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.monthsUntil
import kotlinx.datetime.plus
import kotlinx.datetime.yearMonth

/**
 * A day of a holiday, marked by its [picture], if it has one, on the [first] of its days in a week and by a line on the
 * rest, thicker on Yom Tov; [last] is its last day in the week.
 */
data class HolidayMark(
    val picture: LineIcon?,
    val isYomTov: Boolean,
    val first: Boolean,
    val last: Boolean,
)

/** Each day's mark in a [week]; none on a day whose holiday or fast has neither a picture nor, as Tisha B'Av, a line. */
internal fun holidayMarks(week: List<CalendarDay>): List<HolidayMark?> =
    week.mapIndexed { i, day ->
        val picture = day.holidayPicture
        if (picture == null && !day.isTishaBav) return@mapIndexed null

        fun goesOnTo(other: CalendarDay?) = picture != null && other?.holidayPicture == picture
        HolidayMark(picture, day.isYomTov, !goesOnTo(week.getOrNull(i - 1)), !goesOnTo(week.getOrNull(i + 1)))
    }

/** A day of the month, with what the app itself knows of it in [own], for what it draws behind the day. */
data class DayCell<out T>(
    val day: CalendarDay,
    /** False for the days of the previous and next month that fill the first and last weeks. */
    val inMonth: Boolean,
    val own: T,
    val isToday: Boolean,
    val holiday: HolidayMark?,
    /** When Shabbos or Yom Tov begins or ends on it. */
    val restTime: RestTime?,
) {
    val date: LocalDate get() = day.date
}

/**
 * A month as the calendar shows it: whole weeks from Sunday. Its own days run from [first] to [last]: a civil
 * month or a Hebrew one.
 */
data class MonthGrid<out T>(
    val weeks: List<List<DayCell<T>>>,
    /** The Hebrew dates of the month's first and last days, for the header ("Kislev – Tevet 5787"). */
    val hebrewFirst: HebrewLocalDate,
    val hebrewLast: HebrewLocalDate,
    val first: LocalDate,
    val last: LocalDate,
)

/** The Hebrew month [offset] months from the one [today] falls in. */
internal fun hebrewMonthAt(
    today: LocalDate,
    offset: Int,
): ClosedRange<LocalDate> {
    var days = hebrewMonthDays(today)
    repeat(kotlin.math.abs(offset)) { days = adjacentHebrewMonth(days, offset > 0) }
    return days
}

/** How many Hebrew months [date] is from the one [today] falls in: the offset [hebrewMonthAt] takes. */
internal fun hebrewMonthsBetween(
    today: LocalDate,
    date: LocalDate,
): Int {
    var days = hebrewMonthDays(today)
    var months = 0
    while (date > days.endInclusive) {
        days = adjacentHebrewMonth(days, forward = true)
        months++
    }
    while (date < days.start) {
        days = adjacentHebrewMonth(days, forward = false)
        months--
    }
    return months
}

/** The days of the month [offset] months from [today]'s: a civil month, or with [hebrew] a Hebrew month. */
fun monthAt(
    today: LocalDate,
    offset: Int,
    hebrew: Boolean,
): ClosedRange<LocalDate> =
    if (hebrew) hebrewMonthAt(today, offset) else today.yearMonth.plus(offset, DateTimeUnit.MONTH).days

/** How many months [date] is from [today]'s, in Hebrew months with [hebrew]: the offset [monthAt] takes. */
internal fun monthsBetween(
    today: LocalDate,
    date: LocalDate,
    hebrew: Boolean,
): Int = if (hebrew) hebrewMonthsBetween(today, date) else today.yearMonth.monthsUntil(date.yearMonth)

/** The Hebrew month after the one running over [days], or with [forward] false the one before it. */
private fun adjacentHebrewMonth(
    days: ClosedRange<LocalDate>,
    forward: Boolean,
): ClosedRange<LocalDate> = hebrewMonthDays(if (forward) days.endInclusive.plusDays(1) else days.start.plusDays(-1))

/** The days to calculate for a month running over [days]: whole weeks, Sunday to Shabbos. */
private fun gridRange(days: ClosedRange<LocalDate>): LocalDateRange {
    // ISO numbers the days Monday 1 to Sunday 7.
    val back = days.start.dayOfWeek.isoDayNumber % 7
    val forward = (6 - days.endInclusive.dayOfWeek.isoDayNumber).mod(7)
    return days.start.plusDays(-back)..days.endInclusive.plusDays(forward)
}

/**
 * The month running over [days] as the calendar draws it, [today] marked: [calendarDay] says what kind of day each is,
 * [restTime] when Shabbos or Yom Tov begins or ends on it, and [own] what the app adds.
 */
fun <T> spanGrid(
    days: ClosedRange<LocalDate>,
    today: LocalDate,
    calendarDay: (LocalDate) -> CalendarDay,
    restTime: (LocalDate) -> RestTime?,
    own: (LocalDate) -> T,
): MonthGrid<T> {
    val weeks =
        gridRange(days).map(calendarDay).chunked(DayOfWeek.entries.size) { week ->
            week.zip(holidayMarks(week)) { day, mark ->
                DayCell(
                    day = day,
                    inMonth = day.date in days,
                    own = own(day.date),
                    isToday = day.date == today,
                    holiday = mark,
                    restTime = restTime(day.date),
                )
            }
        }
    return MonthGrid(
        weeks = weeks,
        hebrewFirst = days.start.hebrewDate(),
        hebrewLast = days.endInclusive.hebrewDate(),
        first = days.start,
        last = days.endInclusive,
    )
}
