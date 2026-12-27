package app.fortyseah.design.text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import app.fortyseah.design.res.Res
import app.fortyseah.design.res.adar_one
import app.fortyseah.design.res.am
import app.fortyseah.design.res.date_day_month
import app.fortyseah.design.res.date_line
import app.fortyseah.design.res.hebrew_date
import app.fortyseah.design.res.hebrew_months
import app.fortyseah.design.res.hebrew_numerals
import app.fortyseah.design.res.month_year
import app.fortyseah.design.res.months_full
import app.fortyseah.design.res.months_short
import app.fortyseah.design.res.months_span
import app.fortyseah.design.res.pm
import app.fortyseah.design.res.span_two
import app.fortyseah.design.res.two_parts
import app.fortyseah.design.res.weekdays
import app.fortyseah.design.res.weekdays_short
import app.fortyseah.zmanim.CalendarDay
import app.fortyseah.zmanim.hebrewNumeral
import app.fortyseah.zmanim.parshaName
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewMonth
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.JewishCalendar
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format.Padding
import kotlinx.datetime.format.char
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/** English's code: the app's language when the phone's is none of its own, and the one its text is first written in. */
const val ENGLISH = "en"

/** The app's languages, English first. */
val APP_LANGUAGES = listOf(ENGLISH, "he", "yi")

/** The app's language, "en", "he" or "yi", for a language code, current or old (Android reports iw and ji). */
fun appLanguageOf(code: String): String =
    when (code) {
        "iw", "he" -> "he"
        "ji", "yi" -> "yi"
        else -> ENGLISH
    }

/** Whether times are written on the 24 hour clock: the phone's own setting, which `App` provides. */
val LocalUses24HourClock = staticCompositionLocalOf { false }

/** A clock time on the clock the phone is set to: "4:29 PM" or "16:29"; with [marked] false, no AM or PM: "4:29". */
@Composable
fun timeText(
    time: LocalTime,
    marked: Boolean = true,
): String =
    clockText(
        time,
        is24Hour = LocalUses24HourClock.current,
        am = stringResource(Res.string.am),
        pm = stringResource(Res.string.pm),
        marked,
    )

/** The clock time of [instant] in [tz]. */
@Composable
fun timeText(
    instant: Instant,
    tz: TimeZone,
): String = timeText(instant.toLocalDateTime(tz).time)

/** [time] as "16:29", or as "4:29 PM" with the language's own [am] and [pm], or none. The one place a time is built. */
fun clockText(
    time: LocalTime,
    is24Hour: Boolean,
    am: String,
    pm: String,
    marked: Boolean = true,
): String =
    if (is24Hour) {
        twentyFourHour.format(time)
    } else {
        LocalTime
            .Format {
                amPmHour(Padding.NONE)
                char(':')
                minute()
                if (marked) {
                    char(' ')
                    amPmMarker(am, pm)
                }
            }.format(time)
    }

private val twentyFourHour =
    LocalTime.Format {
        hour(Padding.NONE)
        char(':')
        minute()
    }

@Composable
fun weekdayText(day: DayOfWeek): String = stringArrayResource(Res.array.weekdays)[day.isoDayNumber - 1]

@Composable
fun shortWeekdayText(day: DayOfWeek): String = stringArrayResource(Res.array.weekdays_short)[day.isoDayNumber - 1]

/** A short civil date: "Thu, Dec 17". */
@Composable
fun shortDateText(date: LocalDate): String =
    stringResource(Res.string.two_parts, shortWeekdayText(date.dayOfWeek), dayMonthText(date))

/** A civil date in a sentence, with no day of the week: "Dec 17". */
@Composable
fun dayMonthText(date: LocalDate): String {
    val month = stringArrayResource(Res.array.months_short)[date.month.ordinal]
    return stringResource(Res.string.date_day_month, month, date.day.toString())
}

/** A short civil date of [instant] in [tz]. */
@Composable
fun shortDateText(
    instant: Instant,
    tz: TimeZone,
): String = shortDateText(instant.toLocalDateTime(tz).date)

/** A short civil date and a time of [instant] in [tz]: "Sat, Dec 12, 3:10 AM". */
@Composable
fun dateTimeText(
    instant: Instant,
    tz: TimeZone,
): String = stringResource(Res.string.two_parts, shortDateText(instant, tz), timeText(instant, tz))

/** A Hebrew date without the year: "1 Tevet", or "א׳ טבת" in Hebrew and Yiddish. */
@Composable
fun hebrewDateText(date: HebrewLocalDate): String =
    stringResource(Res.string.hebrew_date, hebrewNumber(date.dayOfMonth), hebrewMonthName(date))

/** A Hebrew month's name: "Tevet", with Adar of a leap year as Adar I. */
@Composable
fun hebrewMonthName(date: HebrewLocalDate): String =
    if (date.month == HebrewMonth.ADAR && date.isJewishLeapYear) {
        stringResource(Res.string.adar_one)
    } else {
        stringArrayResource(Res.array.hebrew_months)[date.month.value - 1]
    }

/** "December 2026". */
@Composable
fun civilMonthYear(date: LocalDate): String = monthYear(civilMonthName(date), date.year.toString())

/** "Tevet 5787". */
@Composable
fun hebrewMonthYear(date: HebrewLocalDate): String = monthYear(hebrewMonthName(date), hebrewNumber(date.year.toInt()))

/** The civil months a stretch of days spans: "November – December 2026", or one month. */
@Composable
fun civilSpan(
    first: LocalDate,
    last: LocalDate,
): String = monthsSpan(civilMonthName(first), civilMonthName(last), first.year.toString(), last.year.toString())

/** The Hebrew months a stretch of days spans: "Kislev – Tevet 5787", or one month. */
@Composable
fun hebrewSpan(
    first: HebrewLocalDate,
    last: HebrewLocalDate,
): String =
    monthsSpan(
        hebrewMonthName(first),
        hebrewMonthName(last),
        hebrewNumber(first.year.toInt()),
        hebrewNumber(last.year.toInt()),
    )

@Composable
private fun civilMonthName(date: LocalDate): String = stringArrayResource(Res.array.months_full)[date.month.ordinal]

@Composable
private fun monthYear(
    month: String,
    year: String,
): String = stringResource(Res.string.month_year, month, year)

/** One month, two in a year, or "Elul 5786 – Tishrei 5787" across a new year, in either calendar. */
@Composable
private fun monthsSpan(
    first: String,
    last: String,
    firstYear: String,
    lastYear: String,
): String =
    when {
        firstYear != lastYear -> {
            stringResource(
                Res.string.span_two,
                monthYear(first, firstYear),
                monthYear(last, lastYear),
            )
        }

        first == last -> {
            monthYear(last, lastYear)
        }

        else -> {
            stringResource(Res.string.months_span, first, last, lastYear)
        }
    }

/** A day or year of a Hebrew date: in Hebrew letters where the language writes them so, else in digits. */
@Composable
fun hebrewNumber(number: Int): String = if (writesHebrew()) hebrewNumeral(number) else number.toString()

/** Whether the language writes Hebrew dates, holidays and parshiyos in Hebrew letters. */
@Composable
private fun writesHebrew(): Boolean = stringResource(Res.string.hebrew_numerals) == "true"

/** A day's holiday or fast and its Rosh Chodesh, by KosherKotlin's names (ADR 0109); null on a day with neither. */
@Composable
fun holidayText(day: CalendarDay): String? =
    day.names(writesHebrew()).takeIf { it.isNotEmpty() }?.let { dateLineText(it) }

/** A parsha's name, KosherKotlin's own. */
@Composable
fun parshaText(parsha: JewishCalendar.Parsha): String = parshaName(parsha, writesHebrew())

/** Two parts of one line, joined: "Friday · 26 Kislev" or "4:29 PM · Brooklyn, NY". */
@Composable
fun dateLineText(
    first: String,
    second: String,
): String = stringResource(Res.string.date_line, first, second)

/** One line of all the [parts], joined as two are; there must be one at least. */
@Composable
fun dateLineText(parts: List<String>): String = parts.reduce { line, part -> dateLineText(line, part) }

/** The day card's heading: the civil and Hebrew dates, "Sun, Dec 6 · 26 Kislev". */
@Composable
fun dayTitleText(
    date: LocalDate,
    hebrewDate: HebrewLocalDate,
): String = dateLineText(shortDateText(date), hebrewDateText(hebrewDate))
