package app.fortyseah.zmanim

import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.JewishCalendar
import kotlin.time.Instant

/**
 * How much of the moon's month has gone at [instant]: 0 at the molad, when it is dark, and a half when it is full. Each
 * molad is KosherKotlin's, which has no phase of its own.
 */
internal fun moonAt(instant: Instant): Float {
    val before = hebrewMonthDays(instant.utcDate()).start.eveningBefore()
    val molads = (0..MOLADS_AHEAD).map { JewishCalendar(before.plusHebrewMonths(it)).moladAsInstant }
    val (from, until) = molads.zipWithNext().first { (_, next) -> instant < next }
    return ((instant - from) / (until - from)).toFloat()
}

/**
 * From the month before a day's: the molad of the coming month can be in this one, and its own month ends at the next.
 */
private const val MOLADS_AHEAD = 3
