package app.fortyseah.design.text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import app.fortyseah.design.res.Res
import app.fortyseah.design.res.am
import app.fortyseah.design.res.date_day_month
import app.fortyseah.design.res.date_line
import app.fortyseah.design.res.hebrew_date
import app.fortyseah.design.res.hebrew_numerals
import app.fortyseah.design.res.month_year
import app.fortyseah.design.res.months_full
import app.fortyseah.design.res.months_short
import app.fortyseah.design.res.months_span
import app.fortyseah.design.res.motzei_shabbos
import app.fortyseah.design.res.night_of
import app.fortyseah.design.res.pm
import app.fortyseah.design.res.span_two
import app.fortyseah.design.res.two_parts
import app.fortyseah.design.res.weekday_time
import app.fortyseah.design.res.weekdays
import app.fortyseah.design.res.weekdays_short
import app.fortyseah.design.theme.SmallMark
import app.fortyseah.zmanim.CalendarDay
import app.fortyseah.zmanim.hebrewNumeral
import app.fortyseah.zmanim.monthName
import app.fortyseah.zmanim.parshaName
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.JewishCalendar
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format.Padding
import kotlinx.datetime.format.char
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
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
): String {
    val uses24 = LocalUses24HourClock.current
    val clock = clockText(time, uses24)
    return if (marked && !uses24) stringResource(time.amOrPm, clock) else clock
}

/** [time] with its seconds, for one whose name says if it is in the morning: "7:20:13". */
@Composable
fun exactTimeText(time: LocalTime): String = "${timeText(time, marked = false)}:${twoDigits(time.second)}"

/** A stretch of time to the second: "5:32:10". */
fun countdownText(left: Duration): String =
    left.toComponents { hours, minutes, seconds, _ -> "$hours:${twoDigits(minutes)}:${twoDigits(seconds)}" }

private fun twoDigits(number: Int): String = number.toString().padStart(2, '0')

/** The clock time of [instant] in [tz] as a large number, with what marks it small beside it. */
@Composable
fun largeTimeText(
    instant: Instant,
    tz: TimeZone,
): AnnotatedString {
    val time = instant.toLocalDateTime(tz).time
    val whole = timeText(time)
    val number = timeText(time, marked = false)
    val start = whole.indexOf(number)
    val marks = listOf(0 to start, start + number.length to whole.length).filter { (from, to) -> from < to }
    return buildAnnotatedString {
        append(whole)
        marks.forEach { (from, to) ->
            // Compose shrinks twice, on iOS and desktop, what is the first style at its place.
            addStyle(SpanStyle(), from, to)
            addStyle(SmallMark, from, to)
        }
    }
}

/** The clock time of [instant] in [tz]. */
@Composable
fun timeText(
    instant: Instant,
    tz: TimeZone,
): String = timeText(instant.toLocalDateTime(tz).time)

/** The clock time of [instant] in [tz] with no screen open, on the clock the phone is set to: "4:12 PM" or "16:12". */
suspend fun clockTime(
    instant: Instant,
    tz: TimeZone,
    uses24HourClock: Boolean,
): String {
    val time = instant.toLocalDateTime(tz).time
    val clock = clockText(time, uses24HourClock)
    return if (uses24HourClock) clock else getString(time.amOrPm, clock)
}

/** [time] as "16:29" or "4:29", which [amOrPm] marks. The one place a time is built. */
fun clockText(
    time: LocalTime,
    is24Hour: Boolean,
): String = (if (is24Hour) twentyFourHour else twelveHour).format(time)

/** The text that marks a time: "4:29 PM". Not kotlinx's `amPmMarker`: a language's text may hold the time in order. */
val LocalTime.amOrPm: StringResource get() = if (hour < NOON) Res.string.am else Res.string.pm

private const val NOON = 12

private val twelveHour =
    LocalTime.Format {
        amPmHour(Padding.NONE)
        char(':')
        minute()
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

/** The day of the week and the clock time of [instant] in [tz]: "Fri 8:29 PM". */
@Composable
fun weekdayTimeText(
    instant: Instant,
    tz: TimeZone,
): String =
    stringResource(
        Res.string.weekday_time,
        shortWeekdayText(instant.toLocalDateTime(tz).dayOfWeek),
        timeText(instant, tz),
    )

/** A short civil date: "Thu, Dec 17". */
@Composable
fun shortDateText(date: LocalDate): String =
    stringResource(Res.string.two_parts, shortWeekdayText(date.dayOfWeek), dayMonthText(date))

/** A civil date with its whole weekday: "Thursday, Dec 17". */
@Composable
fun weekdayDateText(date: LocalDate): String =
    stringResource(Res.string.two_parts, weekdayText(date.dayOfWeek), dayMonthText(date))

/** The night that begins on the [evening] of a civil date: "Tuesday night", or "Motzei Shabbos". */
@Composable
fun nightText(evening: LocalDate): String =
    if (evening.dayOfWeek == DayOfWeek.SATURDAY) {
        stringResource(Res.string.motzei_shabbos)
    } else {
        stringResource(Res.string.night_of, weekdayText(evening.dayOfWeek))
    }

/** The night that begins on the [evening] of a civil date, with it: "Thursday night, Apr 22". */
@Composable
fun nightDateText(evening: LocalDate): String =
    stringResource(Res.string.two_parts, nightText(evening), dayMonthText(evening))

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

/** A short civil date and a time of [instant] in [tz]: "Shabbos, Dec 12, 3:10 AM". */
@Composable
fun dateTimeText(
    instant: Instant,
    tz: TimeZone,
): String = stringResource(Res.string.two_parts, shortDateText(instant, tz), timeText(instant, tz))

/** A Hebrew date without the year: "1 Teves", or "א׳ טבת" in Hebrew and Yiddish. */
@Composable
fun hebrewDateText(date: HebrewLocalDate): String =
    stringResource(Res.string.hebrew_date, hebrewNumber(date.dayOfMonth), hebrewMonthName(date))

/** A Hebrew month's name, KosherKotlin's own: "Teves", with Adar of a leap year as Adar I. */
@Composable
fun hebrewMonthName(date: HebrewLocalDate): String = monthName(date, writesHebrew())

/** "December 2026". */
@Composable
fun civilMonthYear(date: LocalDate): String = monthYear(civilMonthName(date), date.year.toString())

/** "Teves 5787". */
@Composable
fun hebrewMonthYear(date: HebrewLocalDate): String = monthYear(hebrewMonthName(date), hebrewNumber(date.year.toInt()))

/** The civil months a stretch of days spans: "November – December 2026", or one month. */
@Composable
fun civilSpan(
    first: LocalDate,
    last: LocalDate,
): String = monthsSpan(civilMonthName(first), civilMonthName(last), first.year.toString(), last.year.toString())

/** The Hebrew months a stretch of days spans: "Kislev – Teves 5787", or one month. */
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
fun holidayText(day: CalendarDay): String? = dateLineOrNull(day.names(writesHebrew()))

/** The [day]'s daf of the Bavli by KosherKotlin's names; null before Daf Yomi began. */
@Composable
fun dafYomiBavliText(day: CalendarDay): String? = day.dafYomiBavli(writesHebrew())

/** The Yerushalmi's; null before it began. */
@Composable
fun dafYomiYerushalmiText(day: CalendarDay): String? = day.dafYomiYerushalmi(writesHebrew())

/** A parsha's name, KosherKotlin's own. */
@Composable
fun parshaText(parsha: JewishCalendar.Parsha): String = parshaName(parsha, writesHebrew())

/** Two parts of one line, joined: "Friday · 26 Kislev" or "4:29 PM · Brooklyn, NY". */
@Composable
fun dateLineText(
    first: String,
    second: String,
): String = stringResource(Res.string.date_line, first, second)

/** One line of all the [parts], joined as two are; null when there are none. */
@Composable
fun dateLineOrNull(parts: List<String>): String? = parts.reduceOrNull { line, part -> dateLineText(line, part) }

/** One line of all the [parts], joined as two are; there must be one at least. */
@Composable
fun dateLineText(parts: List<String>): String = checkNotNull(dateLineOrNull(parts))

/** The day card's heading: the civil and Hebrew dates, "Sun, Dec 6 · 26 Kislev". */
@Composable
fun dayTitleText(
    date: LocalDate,
    hebrewDate: HebrewLocalDate,
): String = dateLineText(shortDateText(date), hebrewDateText(hebrewDate))
