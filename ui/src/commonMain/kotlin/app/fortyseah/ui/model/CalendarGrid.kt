package app.fortyseah.ui.model

import app.fortyseah.design.model.Palette
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.holidayPicture
import app.fortyseah.engine.facts.Shade
import app.fortyseah.engine.facts.Snapshot
import app.fortyseah.engine.rules.SeparatedBy
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.calendar_holidays_pictures
import app.fortyseah.ui.res.calendar_holidays_times
import app.fortyseah.ui.res.calendar_key_niddah
import app.fortyseah.ui.res.calendar_key_onah
import app.fortyseah.ui.res.calendar_key_seven_days
import app.fortyseah.ui.res.calendar_state_off
import app.fortyseah.zmanim.CalendarDay
import app.fortyseah.zmanim.RestTime
import app.fortyseah.zmanim.hebrewDate
import app.fortyseah.zmanim.hebrewMonthDays
import app.fortyseah.zmanim.plusDays
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.JewishCalendar
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateRange
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.monthsUntil
import kotlinx.datetime.plus
import kotlinx.datetime.yearMonth
import org.jetbrains.compose.resources.StringResource

/**
 * The light tints of the calendar, matching the entry that began each stretch, in the order they happen, with
 * each one's name in the calendar's key.
 */
enum class Tint(
    private val by: SeparatedBy,
    val keyName: StringResource,
    private val inColors: (StatusColors) -> Int,
) {
    NIDDAH(SeparatedBy.NIDDAH, Res.string.calendar_key_niddah, StatusColors::niddahTint),
    SEVEN_DAYS(SeparatedBy.SEVEN_DAYS, Res.string.calendar_key_seven_days, StatusColors::sevenDaysTint),
    ONAH(SeparatedBy.ONAH, Res.string.calendar_key_onah, StatusColors::onahTint),
    ;

    fun rgb(p: Palette): Int = inColors(p.status)

    companion object {
        /** The tint of a stretch separated [by] that; none for a pending shailah, which is hatched instead. */
        fun of(by: SeparatedBy): Tint? = entries.firstOrNull { it.by == by }
    }
}

/** A shade's colour and key: a shailah's wait is hatched, never a shade. */
val Shade.tint: Tint get() = checkNotNull(Tint.of(by)) { "A shailah is hatched, not tinted" }

/** Whether a tint's band is rounded where it starts and where it ends, in the reading direction. */
data class BandEnds(
    val start: Boolean,
    val end: Boolean,
)

/**
 * How the band of [shade], one of a square's [shades], ends: rounded where its stretch begins or stops inside the
 * day and at the edge of the week, square where it runs on into the next day or meets another tint.
 */
fun bandEnds(
    shades: List<Shade>,
    shade: Shade,
    weekStart: Boolean,
    weekEnd: Boolean,
): BandEnds {
    fun meets(
        a: Float,
        b: Float,
    ) = kotlin.math.abs(a - b) < SAME_MOMENT
    return BandEnds(
        start =
            if (shade.start <
                SAME_MOMENT
            ) {
                weekStart
            } else {
                shades.none { it !== shade && meets(it.end, shade.start) }
            },
        end =
            if (shade.end > 1 - SAME_MOMENT) {
                weekEnd
            } else {
                shades.none {
                    it !== shade &&
                        meets(
                            it.start,
                            shade.end,
                        )
                }
            },
    )
}

/** Two shades closer than this share of a day (under two minutes) touch. */
private const val SAME_MOMENT = 0.001f

/** What the calendar adds for holidays, in the order each tap of its candles goes; [key] is how it is kept. */
enum class HolidayLevel(
    val key: String,
    val stateName: StringResource,
) {
    OFF("off", Res.string.calendar_state_off),
    PICTURES("pictures", Res.string.calendar_holidays_pictures),

    /** The pictures, with candle lighting and when Shabbos or Yom Tov ends. */
    TIMES("times", Res.string.calendar_holidays_times),
    ;

    val next: HolidayLevel get() = entries[(ordinal + 1) % entries.size]

    companion object {
        /** The level kept as [key]; the pictures until she taps the candles. */
        fun of(key: String?): HolidayLevel = entries.firstOrNull { it.key == key } ?: PICTURES
    }
}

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

data class DayCell(
    val day: CalendarDay,
    /** False for the days of the previous and next month that fill the first and last weeks. */
    val inMonth: Boolean,
    val shades: List<Shade>,
    /** Where a shailah is waiting for its answer: a faint hatch over the tint. Same 0 to 1 scale. */
    val pending: List<ClosedFloatingPointRange<Float>>,
    val isToday: Boolean,
    val holiday: HolidayMark?,
    /** When Shabbos or Yom Tov begins or ends on it. */
    val restTime: RestTime?,
    /** The Torah reading, on a Shabbos that has one. */
    val parsha: JewishCalendar.Parsha? = day.parsha,
) {
    val date: LocalDate get() = day.date
}

/**
 * A month as the calendar shows it: whole weeks from Sunday. Its own days run from [first] to [last]: a civil
 * month, or with [hebrew] a Hebrew month.
 */
data class MonthGrid(
    val weeks: List<List<DayCell>>,
    /** The Hebrew dates of the month's first and last days, for the header ("Kislev – Tevet 5787"). */
    val hebrewFirst: HebrewLocalDate,
    val hebrewLast: HebrewLocalDate,
    val hebrew: Boolean,
    val first: LocalDate,
    val last: LocalDate,
)

/** The Hebrew month [offset] months from the one [today] falls in. */
fun hebrewMonthAt(
    today: LocalDate,
    offset: Int,
): ClosedRange<LocalDate> {
    var days = hebrewMonthDays(today)
    repeat(kotlin.math.abs(offset)) { days = adjacentHebrewMonth(days, offset > 0) }
    return days
}

/** How many Hebrew months [date] is from the one [today] falls in: the offset [hebrewMonthAt] takes. */
fun hebrewMonthsBetween(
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
fun monthsBetween(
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
fun gridRange(days: ClosedRange<LocalDate>): LocalDateRange {
    // ISO numbers the days Monday 1 to Sunday 7.
    val back = days.start.dayOfWeek.isoDayNumber % 7
    val forward = (6 - days.endInclusive.dayOfWeek.isoDayNumber).mod(7)
    return days.start.plusDays(-back)..days.endInclusive.plusDays(forward)
}

/** The month running over [days] as the calendar draws it, by what [snapshot] says of each day. */
fun spanGrid(
    days: ClosedRange<LocalDate>,
    hebrew: Boolean,
    snapshot: Snapshot,
): MonthGrid {
    val weeks =
        gridRange(days).map(snapshot::calendarDay).chunked(DayOfWeek.entries.size) { week ->
            week.zip(holidayMarks(week)) { day, mark ->
                val tints = snapshot.tints(day.date)
                DayCell(
                    day = day,
                    inMonth = day.date in days,
                    shades = tints.shades,
                    pending = tints.pending,
                    isToday = day.date == snapshot.date,
                    holiday = mark,
                    restTime = snapshot.restTime(day.date),
                )
            }
        }
    return MonthGrid(
        weeks = weeks,
        hebrewFirst = days.start.hebrewDate(),
        hebrewLast = days.endInclusive.hebrewDate(),
        hebrew = hebrew,
        first = days.start,
        last = days.endInclusive,
    )
}
