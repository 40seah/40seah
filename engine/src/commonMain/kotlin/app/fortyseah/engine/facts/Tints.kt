package app.fortyseah.engine.facts

import app.fortyseah.engine.rules.SeparatedBy
import app.fortyseah.engine.rules.Timeline
import app.fortyseah.zmanim.civilDays
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

/**
 * A tint across part of a day square. [start] and [end] run from 0 (midnight starting the day) to 1 (the next
 * midnight), in the reading direction, so a shade can begin at sunset or at the time of an entry.
 */
data class Shade(
    val start: Float,
    val end: Float,
    val by: SeparatedBy,
)

/** A day's tints, and where a shailah waits for its answer on it (a faint hatch over them), on the same scale. */
data class DayTints(
    val shades: List<Shade>,
    val pending: List<ClosedFloatingPointRange<Float>>,
    /** A bedikah of this day was answered niddah: a little ring, on any kind of day. */
    val bedikahNotClean: Boolean = false,
)

/** [date]'s tints from [timeline]; with [now], the days ahead from [projection], which has the next steps on time. */
internal fun dayTints(
    date: LocalDate,
    timeline: Timeline,
    tz: TimeZone,
    now: Instant? = null,
    projection: Timeline? = null,
): DayTints = DayTints(dayShades(date, timeline, tz, now, projection), pendingSpans(date, timeline, tz, now))

/**
 * Separation covers an overlapping onah. With [now], the past comes from [timeline] and the future from
 * [projection], which has the next steps on time; days already past mikvah night stay amber.
 */
internal fun dayShades(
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
        source.separatedSpans.mapNotNull { span ->
            if (span.by == SeparatedBy.ONAH || span.by == SeparatedBy.SHAILAH) return@mapNotNull null
            val a = if (from == null) span.start else maxOf(span.start, from)
            val until = listOfNotNull(span.end, to).minOrNull()
            if (until != null && until <= a) return@mapNotNull null
            clip(a, until, start, end)?.let { Shade(it.start, it.endInclusive, span.by) }
        }
    val separation =
        if (now == null) {
            spans(timeline, null, null)
        } else {
            spans(timeline, null, now) + spans(projection ?: timeline, now, null)
        }
    // An onah that needs a bedikah after it stays tinted until one is recorded: she is still separated.
    val onahs =
        timeline.separatedSpans
            .filter { it.by == SeparatedBy.ONAH }
            .mapNotNull { span -> clip(span.start, span.end ?: maxOf(span.atLeast, now ?: span.atLeast), start, end) }
            .flatMap { span -> subtract(span, separation.map { it.start..it.end }) }
            .map { Shade(it.start, it.endInclusive, SeparatedBy.ONAH) }
    return mergeTouching(separation + onahs).sortedBy { it.start }
}

/**
 * Where a shailah waits on [date]: up to mikvah night in the seven days, or up to [now] when asked while permitted or
 * once she entered the mikvah, until it is answered.
 */
private fun pendingSpans(
    date: LocalDate,
    timeline: Timeline,
    tz: TimeZone,
    now: Instant?,
): List<ClosedFloatingPointRange<Float>> {
    val (start, end) = date.civilDays(tz)
    return timeline.separatedSpans
        .filter { it.by == SeparatedBy.SHAILAH }
        .mapNotNull { p -> (p.end ?: now)?.let { clip(p.start, it, start, end) } }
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

/** Joins shades of one kind that meet, so a stretch of days draws without seams. */
private fun mergeTouching(shades: List<Shade>): List<Shade> =
    shades
        .groupBy { it.by }
        .values
        .flatMap { list -> list.joinTouching({ it.start }, { it.end }) { s, end -> s.copy(end = end) } }
