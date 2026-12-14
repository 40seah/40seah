package app.fortyseah.ui.text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.intl.Locale
import app.fortyseah.data.BedikahSlot
import app.fortyseah.data.ShailahKind
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.KavuaKind
import app.fortyseah.engine.rules.KavuaPattern
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.engine.time.Onah
import app.fortyseah.engine.time.hebrewNumeral
import app.fortyseah.ui.model.OnahReason
import app.fortyseah.ui.model.SUNSET_SLOT
import app.fortyseah.ui.model.StatusLine
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.adar_one
import app.fortyseah.ui.res.am
import app.fortyseah.ui.res.answer_ask_rav
import app.fortyseah.ui.res.answer_niddah
import app.fortyseah.ui.res.answer_ok
import app.fortyseah.ui.res.date_short
import app.fortyseah.ui.res.date_time
import app.fortyseah.ui.res.day_title
import app.fortyseah.ui.res.hebrew_date
import app.fortyseah.ui.res.hebrew_months
import app.fortyseah.ui.res.hebrew_numerals
import app.fortyseah.ui.res.kavua_dilug_hachodesh
import app.fortyseah.ui.res.kavua_dilug_haflagah
import app.fortyseah.ui.res.kavua_hachodesh
import app.fortyseah.ui.res.kavua_haflagah
import app.fortyseah.ui.res.kavua_line
import app.fortyseah.ui.res.kavua_sirug
import app.fortyseah.ui.res.kavua_weekday
import app.fortyseah.ui.res.month_year
import app.fortyseah.ui.res.months_full
import app.fortyseah.ui.res.months_short
import app.fortyseah.ui.res.months_span
import app.fortyseah.ui.res.onah_when_day
import app.fortyseah.ui.res.onah_when_night
import app.fortyseah.ui.res.pm
import app.fortyseah.ui.res.reason_haflagah
import app.fortyseah.ui.res.reason_onah_beinonis
import app.fortyseah.ui.res.reason_or_zarua
import app.fortyseah.ui.res.reason_veses_kavua
import app.fortyseah.ui.res.reason_yom_hachodesh
import app.fortyseah.ui.res.shailah_kind_bedikah
import app.fortyseah.ui.res.shailah_kind_other
import app.fortyseah.ui.res.shailah_kind_stain
import app.fortyseah.ui.res.shailah_pending
import app.fortyseah.ui.res.slot_after_onah
import app.fortyseah.ui.res.slot_afternoon
import app.fortyseah.ui.res.slot_morning
import app.fortyseah.ui.res.span_two
import app.fortyseah.ui.res.status_after_nightfall
import app.fortyseah.ui.res.status_bedikah_missing
import app.fortyseah.ui.res.status_bedikah_needed
import app.fortyseah.ui.res.status_before_mikvah
import app.fortyseah.ui.res.status_day_of_seven
import app.fortyseah.ui.res.status_day_onah
import app.fortyseah.ui.res.status_earliest_hefsek
import app.fortyseah.ui.res.status_hefsek_by
import app.fortyseah.ui.res.status_hefsek_today
import app.fortyseah.ui.res.status_kavua_suggested
import app.fortyseah.ui.res.status_mikvah_night
import app.fortyseah.ui.res.status_mikvah_tonight
import app.fortyseah.ui.res.status_next_onah
import app.fortyseah.ui.res.status_next_onah_today
import app.fortyseah.ui.res.status_next_onah_tonight
import app.fortyseah.ui.res.status_night_onah
import app.fortyseah.ui.res.status_onah_times
import app.fortyseah.ui.res.status_onah_times_reason
import app.fortyseah.ui.res.status_predictions_paused
import app.fortyseah.ui.res.status_prepare_after_shabbos
import app.fortyseah.ui.res.status_prepare_after_yomtov
import app.fortyseah.ui.res.status_prepare_shabbos
import app.fortyseah.ui.res.status_prepare_yomtov
import app.fortyseah.ui.res.status_separated_day
import app.fortyseah.ui.res.status_seven_days_begin
import app.fortyseah.ui.res.status_shailah_pending
import app.fortyseah.ui.res.type_bedikah
import app.fortyseah.ui.res.type_birth
import app.fortyseah.ui.res.type_hefsek
import app.fortyseah.ui.res.type_mikvah
import app.fortyseah.ui.res.type_miscarriage
import app.fortyseah.ui.res.type_pregnancy
import app.fortyseah.ui.res.type_shailah
import app.fortyseah.ui.res.type_sighting
import app.fortyseah.ui.res.weekdays
import app.fortyseah.ui.res.weekdays_short
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewMonth
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format.Padding
import kotlinx.datetime.format.char
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/** Languages written right to left, by both their current and their old ISO codes (Android reports the old). */
private val RTL_LANGUAGES = setOf("he", "iw", "yi", "ji")

/** Whether the language in use is written right to left. */
fun isRtl(locale: Locale): Boolean = locale.language in RTL_LANGUAGES

/** Whether times are written on the 24 hour clock: the phone's own setting, which `App` provides. */
val LocalUses24HourClock = staticCompositionLocalOf { false }

/** A clock time on the clock the phone is set to: "4:29 PM" or "16:29". */
@Composable
fun timeText(time: LocalTime): String =
    clockText(
        time,
        is24Hour = LocalUses24HourClock.current,
        am = stringResource(Res.string.am),
        pm = stringResource(Res.string.pm),
    )

/** The clock time of [instant] in [tz]. */
@Composable
fun timeText(
    instant: Instant,
    tz: TimeZone,
): String = timeText(instant.toLocalDateTime(tz).time)

/** [time] as "16:29", or as "4:29 PM" with the language's own [am] and [pm]. The one place a clock time is built. */
internal fun clockText(
    time: LocalTime,
    is24Hour: Boolean,
    am: String,
    pm: String,
): String =
    if (is24Hour) {
        twentyFourHour.format(time)
    } else {
        LocalTime
            .Format {
                amPmHour(Padding.NONE)
                char(':')
                minute()
                char(' ')
                amPmMarker(am, pm)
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
fun shortDateText(date: LocalDate): String {
    val weekday = shortWeekdayText(date.dayOfWeek)
    val month = stringArrayResource(Res.array.months_short)[date.month.ordinal]
    return stringResource(Res.string.date_short, weekday, month, date.day.toString())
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
): String = stringResource(Res.string.date_time, shortDateText(instant, tz), timeText(instant, tz))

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
fun hebrewNumber(number: Int): String =
    if (stringResource(Res.string.hebrew_numerals) == "true") hebrewNumeral(number) else number.toString()

@Composable
fun typeName(type: EntryType): String = stringResource(typeNameResource(type))

fun typeNameResource(type: EntryType): StringResource =
    when (type) {
        EntryType.SIGHTING -> Res.string.type_sighting
        EntryType.HEFSEK -> Res.string.type_hefsek
        EntryType.MIKVAH -> Res.string.type_mikvah
        EntryType.SHAILAH -> Res.string.type_shailah
        EntryType.BEDIKAH -> Res.string.type_bedikah
        EntryType.PREGNANCY -> Res.string.type_pregnancy
        EntryType.BIRTH -> Res.string.type_birth
        EntryType.MISCARRIAGE -> Res.string.type_miscarriage
    }

/** What a shailah is about: "Stain". */
@Composable
fun kindName(kind: ShailahKind): String =
    stringResource(
        when (kind) {
            ShailahKind.STAIN -> Res.string.shailah_kind_stain
            ShailahKind.BEDIKAH -> Res.string.shailah_kind_bedikah
            ShailahKind.OTHER -> Res.string.shailah_kind_other
        },
    )

/** A bedikah's name: "Morning", "Afternoon" or "After onah". */
@Composable
fun slotName(slot: BedikahSlot): String =
    when {
        slot !is BedikahSlot.OfDay -> stringResource(Res.string.slot_after_onah)
        slot.number == SUNSET_SLOT -> stringResource(Res.string.slot_afternoon)
        else -> stringResource(Res.string.slot_morning)
    }

/** A shailah's answer as a choice: "Ask rav", "OK" or "Niddah". */
@Composable
fun answerName(outcome: ShailahOutcome): String =
    stringResource(
        when (outcome) {
            ShailahOutcome.PENDING -> Res.string.answer_ask_rav
            ShailahOutcome.CONTINUE -> Res.string.answer_ok
            ShailahOutcome.NIDDAH -> Res.string.answer_niddah
        },
    )

/** A shailah's state in a line about it: "pending", "OK" or "Niddah". */
@Composable
fun answerState(outcome: ShailahOutcome): String =
    if (outcome == ShailahOutcome.PENDING) stringResource(Res.string.shailah_pending) else answerName(outcome)

@Composable
private fun reasonText(reason: OnahReason): String =
    stringResource(
        when (reason) {
            OnahReason.ONAH_BEINONIS -> Res.string.reason_onah_beinonis
            OnahReason.HAFLAGAH -> Res.string.reason_haflagah
            OnahReason.YOM_HACHODESH -> Res.string.reason_yom_hachodesh
            OnahReason.VESES_KAVUA -> Res.string.reason_veses_kavua
            OnahReason.OR_ZARUA -> Res.string.reason_or_zarua
        },
    )

/** One status line in the user's language. */
@Composable
fun statusText(
    line: StatusLine,
    tz: TimeZone,
): String =
    when (line) {
        is StatusLine.Separated -> {
            stringResource(Res.string.status_separated_day, line.day.toString())
        }

        is StatusLine.EarliestHefsek -> {
            stringResource(Res.string.status_earliest_hefsek, shortDateText(line.date))
        }

        StatusLine.HefsekToday -> {
            stringResource(Res.string.status_hefsek_today)
        }

        is StatusLine.HefsekBy -> {
            stringResource(Res.string.status_hefsek_by, timeText(line.deadline, tz))
        }

        StatusLine.SevenDaysBegin -> {
            stringResource(Res.string.status_seven_days_begin)
        }

        is StatusLine.DayOfSeven -> {
            stringResource(Res.string.status_day_of_seven, line.day.toString())
        }

        is StatusLine.MikvahNight -> {
            stringResource(Res.string.status_mikvah_night, shortDateText(line.night, tz))
        }

        StatusLine.MikvahTonight -> {
            stringResource(Res.string.status_mikvah_tonight)
        }

        is StatusLine.AfterNightfall -> {
            stringResource(Res.string.status_after_nightfall, timeText(line.at, tz))
        }

        StatusLine.BeforeMikvah -> {
            stringResource(Res.string.status_before_mikvah)
        }

        is StatusLine.OnahNow -> {
            onahName(line.onah)
        }

        is StatusLine.OnahTimes -> {
            val start = timeText(line.start, tz)
            val end = timeText(line.end, tz)
            if (line.reason == null) {
                stringResource(Res.string.status_onah_times, start, end)
            } else {
                stringResource(Res.string.status_onah_times_reason, start, end, reasonText(line.reason))
            }
        }

        is StatusLine.NextOnahToday -> {
            stringResource(
                if (line.onah == Onah.NIGHT) Res.string.status_next_onah_tonight else Res.string.status_next_onah_today,
                timeText(line.start, tz),
            )
        }

        is StatusLine.NextOnah -> {
            val weekday = weekdayText(line.date.dayOfWeek)
            val whenText =
                stringResource(
                    if (line.onah == Onah.NIGHT) Res.string.onah_when_night else Res.string.onah_when_day,
                    weekday,
                )
            stringResource(Res.string.status_next_onah, whenText)
        }

        StatusLine.ShailahPending -> {
            stringResource(Res.string.status_shailah_pending)
        }

        StatusLine.PredictionsPaused -> {
            stringResource(Res.string.status_predictions_paused)
        }

        StatusLine.BedikahNeeded -> {
            stringResource(Res.string.status_bedikah_needed)
        }

        StatusLine.KavuaSuggested -> {
            stringResource(Res.string.status_kavua_suggested)
        }

        is StatusLine.PrepareMikvah -> {
            val p = line.preparation
            stringResource(
                when {
                    p.after && p.yomTov -> Res.string.status_prepare_after_yomtov
                    p.after -> Res.string.status_prepare_after_shabbos
                    p.yomTov -> Res.string.status_prepare_yomtov
                    else -> Res.string.status_prepare_shabbos
                },
            )
        }

        is StatusLine.BedikahMissing -> {
            stringResource(Res.string.status_bedikah_missing, line.day)
        }

        is StatusLine.Cautioned -> {
            stringResource(line.caution.text)
        }
    }

/** A kavua pattern in words: its onah and what repeats, such as "Day onah · every 28 days". */
@Composable
fun kavuaText(pattern: KavuaPattern): String {
    val step = if (pattern.step > 0) "+${pattern.step}" else "${pattern.step}"
    val what =
        when (pattern.kind) {
            KavuaKind.HAFLAGAH -> {
                stringResource(Res.string.kavua_haflagah, pattern.value.toString())
            }

            KavuaKind.YOM_HACHODESH -> {
                stringResource(Res.string.kavua_hachodesh, pattern.value.toString())
            }

            KavuaKind.DAY_OF_WEEK -> {
                stringResource(Res.string.kavua_weekday, pattern.value.toString())
            }

            KavuaKind.SIRUG -> {
                stringResource(Res.string.kavua_sirug, pattern.value.toString())
            }

            KavuaKind.DILUG_HAFLAGAH -> {
                stringResource(Res.string.kavua_dilug_haflagah, pattern.value.toString(), step)
            }

            KavuaKind.DILUG_YOM_HACHODESH -> {
                stringResource(Res.string.kavua_dilug_hachodesh, pattern.value.toString(), step)
            }
        }
    return stringResource(Res.string.kavua_line, onahName(pattern.onah), what)
}

@Composable
fun onahName(onah: Onah): String =
    stringResource(if (onah == Onah.NIGHT) Res.string.status_night_onah else Res.string.status_day_onah)

/** The day card's heading: the civil and Hebrew dates, "Sun, Dec 6 · 26 Kislev". */
@Composable
fun dayTitleText(
    date: LocalDate,
    hebrewDate: HebrewLocalDate,
): String = stringResource(Res.string.day_title, shortDateText(date), hebrewDateText(hebrewDate))
