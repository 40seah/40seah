package app.fortyseah.ui.model

import app.fortyseah.engine.rules.PeriodKind
import app.fortyseah.engine.rules.Timeline
import app.fortyseah.engine.time.HebrewDate
import app.fortyseah.engine.time.Parsha
import app.fortyseah.engine.time.civilDays
import app.fortyseah.engine.time.plusDays
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.calendar_key_niddah
import app.fortyseah.ui.res.calendar_key_onah
import app.fortyseah.ui.res.calendar_key_seven_days
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.StringResource
import kotlin.time.Instant

/** A civil month, counted from year 0 so months can be paged through by number. */
data class MonthKey(
    val year: Int,
    /** 1 to 12. */
    val month: Int,
) : Comparable<MonthKey> {
    init {
        require(month in 1..12) { "Month must be 1 to 12, was $month" }
    }

    val index: Int get() = year * 12 + (month - 1)

    val firstDay: LocalDate get() = LocalDate(year, month, 1)

    val lastDay: LocalDate get() = plus(1).firstDay.plusDays(-1)

    /** Every day of the month. */
    val days: ClosedRange<LocalDate> get() = firstDay..lastDay

    fun plus(months: Int): MonthKey = ofIndex(index + months)

    override fun compareTo(other: MonthKey): Int = index.compareTo(other.index)

    companion object {
        fun of(date: LocalDate): MonthKey = MonthKey(date.year, date.month.ordinal + 1)

        fun ofIndex(index: Int): MonthKey = MonthKey(index.floorDiv(12), index.mod(12) + 1)
    }
}

/**
 * The light tints of the calendar, matching the entry that began each stretch, in the order they happen, with
 * each one's name in the calendar's key.
 */
enum class Tint(
    val keyName: StringResource,
    private val inPalette: (Palette) -> Int,
) {
    NIDDAH(Res.string.calendar_key_niddah, Palette::niddahTint),
    SEVEN_DAYS(Res.string.calendar_key_seven_days, Palette::sevenDaysTint),
    ONAH(Res.string.calendar_key_onah, Palette::onahTint),
    ;

    /** The tint's color in [p]. */
    fun rgb(p: Palette): Int = inPalette(p)
}

/**
 * A tint across part of a day square. [start] and [end] run from 0 (midnight starting the day) to 1 (the next
 * midnight), in the reading direction, so a shade can begin at sunset or at the time of an entry.
 */
data class Shade(
    val start: Float,
    val end: Float,
    val tint: Tint,
)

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

/** One square of the month grid. */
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
    val parsha: Parsha? = null,
)

/**
 * A month as the calendar shows it: whole weeks from Sunday. A civil month by default; with [hebrew], the Hebrew
 * month whose days run from [first] to [last].
 */
data class MonthGrid(
    val month: MonthKey,
    val weeks: List<List<DayCell>>,
    /** The Hebrew dates of the month's first and last days, for the header ("Kislev – Tevet 5787"). */
    val hebrewFirst: HebrewDate,
    val hebrewLast: HebrewDate,
    val hebrew: Boolean = false,
    val first: LocalDate = month.firstDay,
    val last: LocalDate = month.lastDay,
)

/** The civil days of the Hebrew month that [date] falls in, by the Hebrew date of each day's daytime. */
fun hebrewMonthDays(
    date: LocalDate,
    hebrewDate: (LocalDate) -> HebrewDate,
): ClosedRange<LocalDate> {
    val first = date.plusDays(1 - hebrewDate(date).day)
    // A Hebrew month has 29 or 30 days.
    val thirtieth = first.plusDays(29)
    val last = if (hebrewDate(thirtieth).day == 1) thirtieth.plusDays(-1) else thirtieth
    return first..last
}

/** The Hebrew month [offset] months from the one [today] falls in. */
fun hebrewMonthAt(
    today: LocalDate,
    offset: Int,
    hebrewDate: (LocalDate) -> HebrewDate,
): ClosedRange<LocalDate> {
    var days = hebrewMonthDays(today, hebrewDate)
    repeat(kotlin.math.abs(offset)) { days = adjacentHebrewMonth(days, offset > 0, hebrewDate) }
    return days
}

/** How many Hebrew months [date] is from the one [today] falls in: the offset [hebrewMonthAt] takes. */
fun hebrewMonthsBetween(
    today: LocalDate,
    date: LocalDate,
    hebrewDate: (LocalDate) -> HebrewDate,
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

/** The Hebrew month after the one running over [days], or with [forward] false the one before it. */
private fun adjacentHebrewMonth(
    days: ClosedRange<LocalDate>,
    forward: Boolean,
    hebrewDate: (LocalDate) -> HebrewDate,
): ClosedRange<LocalDate> =
    hebrewMonthDays(if (forward) days.endInclusive.plusDays(1) else days.start.plusDays(-1), hebrewDate)

/** The days to calculate for a month running over [days]: whole weeks, Sunday to Shabbos. */
fun gridRange(days: ClosedRange<LocalDate>): ClosedRange<LocalDate> {
    // ISO numbers the days Monday 1 to Sunday 7.
    val back = days.start.dayOfWeek.isoDayNumber % 7
    val forward = (6 - days.endInclusive.dayOfWeek.isoDayNumber).mod(7)
    return days.start.plusDays(-back)..days.endInclusive.plusDays(forward)
}

/**
 * The grid for a month whose own days are [days]: a civil month, or with [hebrew] a Hebrew month, which also
 * carries each Shabbos's [parsha]. [timeline] is the engine's, and must cover [gridRange]. Each period of
 * separation and each onah becomes a shade placed by its actual start and end times in [tz]. With [now], the
 * future is drawn as if the mikvah is on mikvah night (see [dayShades]).
 */
fun spanGrid(
    days: ClosedRange<LocalDate>,
    hebrew: Boolean,
    timeline: Timeline,
    tz: TimeZone,
    today: LocalDate,
    hebrewDate: (LocalDate) -> HebrewDate,
    parsha: (LocalDate) -> Parsha?,
    now: Instant? = null,
    projection: Timeline? = null,
): MonthGrid {
    val range = gridRange(days)
    val cells = mutableListOf<DayCell>()
    var date = range.start
    while (date <= range.endInclusive) {
        cells +=
            DayCell(
                date = date,
                inMonth = date in days,
                shades = dayShades(date, timeline, tz, now, projection),
                pending = pendingSpans(date, timeline, tz),
                isToday = date == today,
                hebrewDay = hebrewDate(date).day,
                parsha = if (date.dayOfWeek == DayOfWeek.SATURDAY) parsha(date) else null,
            )
        date = date.plusDays(1)
    }
    return MonthGrid(
        MonthKey.of(days.start),
        cells.chunked(7),
        hebrewDate(days.start),
        hebrewDate(days.endInclusive),
        hebrew = hebrew,
        first = days.start,
        last = days.endInclusive,
    )
}

/**
 * The shades on [date]. Separation covers an onah that overlaps it, since it is the stronger state.
 *
 * With [now], the past is drawn from [timeline], what was entered, and the future from [projection], the same
 * entries with the next steps on time (a hefsek at its earliest; see AppModel), or from [timeline] without one.
 * Until a mikvah is entered, the engine keeps the time after mikvah night separated with no end; the future is
 * drawn as if the mikvah is on mikvah night, so that stretch ends at now. Days already past it stay amber.
 */
fun dayShades(
    date: LocalDate,
    timeline: Timeline,
    tz: TimeZone,
    now: Instant? = null,
    projection: Timeline? = null,
): List<Shade> {
    val (start, end) = date.civilDays(tz)

    fun spans(
        source: Timeline,
        from: Instant?,
        to: Instant?,
    ): List<Shade> =
        source.periods.mapNotNull { period ->
            val tint =
                when (period.kind) {
                    PeriodKind.NIDDAH -> Tint.NIDDAH
                    PeriodKind.SEVEN_DAYS, PeriodKind.BEFORE_MIKVAH -> Tint.SEVEN_DAYS
                    PeriodKind.PERMITTED -> return@mapNotNull null
                }
            val open = period.end == null && period.kind == PeriodKind.BEFORE_MIKVAH && now != null
            val a = if (from == null) period.start else maxOf(period.start, from)
            val b = if (open) maxOf(period.start, now) else period.end
            val until =
                if (to == null) {
                    b
                } else if (b == null) {
                    to
                } else {
                    minOf(b, to)
                }
            if (until != null && until <= a) return@mapNotNull null
            clip(a, until, start, end)?.let { Shade(it.start, it.endInclusive, tint) }
        }
    val separation =
        if (now == null) {
            spans(timeline, null, null)
        } else {
            spans(timeline, null, now) + spans(projection ?: timeline, now, null)
        }
    val onahs =
        timeline.onahs
            .mapNotNull { clip(it.start, it.end, start, end) }
            .flatMap { span -> subtract(span, separation.map { it.start..it.end }) }
            .map { Shade(it.start, it.endInclusive, Tint.ONAH) }
    return mergeTouching(separation + onahs).sortedBy { it.start }
}

private fun pendingSpans(
    date: LocalDate,
    timeline: Timeline,
    tz: TimeZone,
): List<ClosedFloatingPointRange<Float>> {
    val (start, end) = date.civilDays(tz)
    return timeline.pendingShailahs.mapNotNull { p -> p.until?.let { clip(p.at, it, start, end) } }
}

/** The part of [from]..[to] inside the day [dayStart]..[dayEnd], as fractions of the day; null if none. */
internal fun clip(
    from: Instant,
    to: Instant?,
    dayStart: Instant,
    dayEnd: Instant,
): ClosedFloatingPointRange<Float>? {
    val length = (dayEnd - dayStart).inWholeMilliseconds.toFloat()
    val a = maxOf(from, dayStart)
    val b = if (to == null) dayEnd else minOf(to, dayEnd)
    if (b <= a || a >= dayEnd) return null
    val s = (a - dayStart).inWholeMilliseconds / length
    val e = (b - dayStart).inWholeMilliseconds / length
    return s.coerceIn(0f, 1f)..e.coerceIn(0f, 1f)
}

/** [span] less every range in [cut]. */
private fun subtract(
    span: ClosedFloatingPointRange<Float>,
    cut: List<ClosedFloatingPointRange<Float>>,
): List<ClosedFloatingPointRange<Float>> {
    var pieces = listOf(span)
    for (c in cut) {
        pieces =
            pieces.flatMap { p ->
                if (c.endInclusive <= p.start || c.start >= p.endInclusive) {
                    listOf(p)
                } else {
                    listOfNotNull(
                        (p.start..c.start).takeIf { c.start > p.start },
                        (c.endInclusive..p.endInclusive).takeIf { c.endInclusive < p.endInclusive },
                    )
                }
            }
    }
    return pieces
}

/** Joins shades of one tint that meet, so a stretch of days draws without seams. */
private fun mergeTouching(shades: List<Shade>): List<Shade> =
    shades
        .groupBy { it.tint }
        .flatMap { (tint, list) ->
            list.sortedBy { it.start }.fold(mutableListOf<Shade>()) { acc, s ->
                val last = acc.lastOrNull()
                if (last != null && s.start <= last.end) {
                    acc[acc.lastIndex] = last.copy(end = maxOf(last.end, s.end))
                } else {
                    acc += s.copy(tint = tint)
                }
                acc
            }
        }
