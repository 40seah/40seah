package app.fortyseah.engine.time

import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.JewishDate
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlin.time.Instant

/** The civil date [days] after this one, or before it when [days] is negative. */
fun LocalDate.plusDays(days: Int): LocalDate = plus(days, DateTimeUnit.DAY)

/** The same day [months] Hebrew months later (a missing 30th becomes the 29th): halacha counts no civil months. */
fun LocalDate.plusHebrewMonths(months: Int): LocalDate =
    // KosherKotlin's forward takes 1 or more.
    if (months == 0) this else JewishDate(this).forward(DateTimeUnit.MONTH, months).gregorianLocalDate

/**
 * The civil days from this one through [last] (this day alone by default) in [tz]: from the start of the first to
 * the start of the day after the last.
 */
fun LocalDate.civilDays(
    tz: TimeZone,
    last: LocalDate = this,
): Pair<Instant, Instant> = atStartOfDayIn(tz) to last.plusDays(1).atStartOfDayIn(tz)

/** The civil days of the Hebrew month that [date] falls in, by the Hebrew date of each day's daytime. */
fun hebrewMonthDays(
    date: LocalDate,
    hebrewDate: (LocalDate) -> HebrewLocalDate,
): ClosedRange<LocalDate> {
    val hebrew = hebrewDate(date)
    val first = date.plusDays(1 - hebrew.dayOfMonth)
    return first..first.plusDays(hebrew.monthLength - 1)
}
