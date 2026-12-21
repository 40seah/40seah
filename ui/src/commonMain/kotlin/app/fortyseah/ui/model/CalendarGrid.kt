package app.fortyseah.ui.model

import app.fortyseah.engine.facts.DayTints
import app.fortyseah.engine.facts.Shade
import app.fortyseah.engine.rules.SeparatedBy
import app.fortyseah.engine.time.hebrewMonthDays
import app.fortyseah.engine.time.plusDays
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.calendar_key_niddah
import app.fortyseah.ui.res.calendar_key_onah
import app.fortyseah.ui.res.calendar_key_seven_days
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

data class DayCell(
    val date: LocalDate,
    /** False for the days of the previous and next month that fill the first and last weeks. */
    val inMonth: Boolean,
    val shades: List<Shade>,
    /** Where a shailah is waiting for its answer: a faint hatch over the tint. Same 0 to 1 scale. */
    val pending: List<ClosedFloatingPointRange<Float>>,
    val isToday: Boolean,
    /** The day of the Hebrew month whose daytime falls on [date]. */
    val hebrewDay: Int = 0,
    /** The Torah reading, on a Shabbos that has one. */
    val parsha: JewishCalendar.Parsha? = null,
)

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
    hebrewDate: (LocalDate) -> HebrewLocalDate,
): ClosedRange<LocalDate> {
    var days = hebrewMonthDays(today, hebrewDate)
    repeat(kotlin.math.abs(offset)) { days = adjacentHebrewMonth(days, offset > 0, hebrewDate) }
    return days
}

/** How many Hebrew months [date] is from the one [today] falls in: the offset [hebrewMonthAt] takes. */
fun hebrewMonthsBetween(
    today: LocalDate,
    date: LocalDate,
    hebrewDate: (LocalDate) -> HebrewLocalDate,
): Int {
    var days = hebrewMonthDays(today, hebrewDate)
    var months = 0
    while (date > days.endInclusive) {
        days = adjacentHebrewMonth(days, forward = true, hebrewDate)
        months++
    }
    while (date < days.start) {
        days = adjacentHebrewMonth(days, forward = false, hebrewDate)
        months--
    }
    return months
}

/** The days of the month [offset] months from [today]'s: a civil month, or with [hebrew] a Hebrew month. */
fun monthAt(
    today: LocalDate,
    offset: Int,
    hebrew: Boolean,
    hebrewDate: (LocalDate) -> HebrewLocalDate,
): ClosedRange<LocalDate> =
    if (hebrew) hebrewMonthAt(today, offset, hebrewDate) else today.yearMonth.plus(offset, DateTimeUnit.MONTH).days

/** How many months [date] is from [today]'s, in Hebrew months with [hebrew]: the offset [monthAt] takes. */
fun monthsBetween(
    today: LocalDate,
    date: LocalDate,
    hebrew: Boolean,
    hebrewDate: (LocalDate) -> HebrewLocalDate,
): Int = if (hebrew) hebrewMonthsBetween(today, date, hebrewDate) else today.yearMonth.monthsUntil(date.yearMonth)

/** The Hebrew month after the one running over [days], or with [forward] false the one before it. */
private fun adjacentHebrewMonth(
    days: ClosedRange<LocalDate>,
    forward: Boolean,
    hebrewDate: (LocalDate) -> HebrewLocalDate,
): ClosedRange<LocalDate> =
    hebrewMonthDays(if (forward) days.endInclusive.plusDays(1) else days.start.plusDays(-1), hebrewDate)

/** The days to calculate for a month running over [days]: whole weeks, Sunday to Shabbos. */
fun gridRange(days: ClosedRange<LocalDate>): LocalDateRange {
    // ISO numbers the days Monday 1 to Sunday 7.
    val back = days.start.dayOfWeek.isoDayNumber % 7
    val forward = (6 - days.endInclusive.dayOfWeek.isoDayNumber).mod(7)
    return days.start.plusDays(-back)..days.endInclusive.plusDays(forward)
}

/** The month running over [days] as the calendar draws it, each day with its [tints] from the engine. */
fun spanGrid(
    days: ClosedRange<LocalDate>,
    hebrew: Boolean,
    today: LocalDate,
    hebrewDate: (LocalDate) -> HebrewLocalDate,
    parsha: (LocalDate) -> JewishCalendar.Parsha?,
    tints: (LocalDate) -> DayTints,
): MonthGrid {
    val cells =
        gridRange(days).map { date ->
            val dayTints = tints(date)
            DayCell(
                date = date,
                inMonth = date in days,
                shades = dayTints.shades,
                pending = dayTints.pending,
                isToday = date == today,
                hebrewDay = hebrewDate(date).dayOfMonth,
                parsha = if (date.dayOfWeek == DayOfWeek.SATURDAY) parsha(date) else null,
            )
        }
    return MonthGrid(
        weeks = cells.chunked(7),
        hebrewFirst = hebrewDate(days.start),
        hebrewLast = hebrewDate(days.endInclusive),
        hebrew = hebrew,
        first = days.start,
        last = days.endInclusive,
    )
}
