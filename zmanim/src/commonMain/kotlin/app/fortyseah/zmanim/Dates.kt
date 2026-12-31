package app.fortyseah.zmanim

import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.JewishDate
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateRange
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** The date this instant falls on in UTC, such as for a file's name or a date picker's day. */
fun Instant.utcDate(): LocalDate = toLocalDateTime(TimeZone.UTC).date

/** When clocks in [tz] show this. A time they skip or show twice is read by the clock as it was before the change. */
fun LocalDateTime.instantIn(tz: TimeZone): Instant = toInstant(tz, TransitionHandler.USE_OFFSET_BEFORE)

/** The civil date [days] after this one, or before it when [days] is negative. */
fun LocalDate.plusDays(days: Int): LocalDate = plus(days, DateTimeUnit.DAY)

/** Whether the weekday alone tells which day [date] is, seen from this day: a week on, it would name a nearer one. */
fun LocalDate.weekdayTells(date: LocalDate): Boolean = daysUntil(date) < DateTimeUnit.WEEK.days

/** The civil date of the Hebrew day whose night begins on this civil evening. */
@EngineOnly
fun LocalDate.dayOfNightAfter(): LocalDate = plusDays(1)

/** The civil evening on which this Hebrew day's night begins: the reverse of [dayOfNightAfter]. */
@EngineOnly
fun LocalDate.eveningBefore(): LocalDate = plusDays(-1)

/** The number [date] has in a count that starts with this day as day 1: halacha counts both days (p. 65). */
@EngineOnly
fun LocalDate.dayNumberOn(date: LocalDate): Int = daysUntil(date) + 1

/** The date numbered [number] in a count that starts with this day as day 1: the reverse of [dayNumberOn]. */
@EngineOnly
fun LocalDate.dayNumbered(number: Int): LocalDate = plusDays(number - 1)

/**
 * The same day [months] Hebrew months later, counted month by month: a 30th becomes the 29th in a month without one and
 * stays there. KosherKotlin's `plusMonths(months)` gives the 30th back.
 */
fun LocalDate.plusHebrewMonths(months: Int): LocalDate =
    JewishDate(this).apply { repeat(months) { plusMonths(1) } }.gregorianLocalDate

/** The same Hebrew date [years] years later, the 29th in a month with no 30th; from an Adar, a leap year's Adar II. */
fun LocalDate.plusHebrewYears(years: Int): LocalDate =
    JewishDate(this).plusYears(years, useAdarAlephForLeapYear = false).gregorianLocalDate

/**
 * The civil days from this one through [last] (this day alone by default) in [tz]: from the start of the first to
 * the start of the day after the last.
 */
fun LocalDate.civilDays(
    tz: TimeZone,
    last: LocalDate = this,
): Pair<Instant, Instant> = atStartOfDayIn(tz) to last.plusDays(1).atStartOfDayIn(tz)

/** The civil days of the Hebrew month that [date] falls in. */
fun hebrewMonthDays(date: LocalDate): LocalDateRange {
    val hebrew = date.hebrewDate()
    val first = date.plusDays(1 - hebrew.dayOfMonth)
    return first..first.dayNumbered(hebrew.monthLength)
}
