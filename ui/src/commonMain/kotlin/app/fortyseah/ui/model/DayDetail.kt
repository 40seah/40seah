package app.fortyseah.ui.model

import app.fortyseah.engine.rules.Cycle
import app.fortyseah.engine.rules.KavuaPattern
import app.fortyseah.engine.rules.Reason
import app.fortyseah.engine.rules.VesesOnah
import app.fortyseah.engine.time.Onah
import app.fortyseah.engine.time.plusDays
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlin.time.Instant

/** One "Why" line on the day card: the rule behind an onah and the entry it counts from. */
sealed interface WhyLine {
    /** Onah beinonis: day [day] (30 or 31) from the sighting on [from]; with [onDate], its Hebrew date. */
    data class OnahBeinonis(
        val day: Int,
        val from: LocalDate?,
        val onDate: Boolean = false,
    ) : WhyLine

    /** Haflagah: the same [days] (or onahs, [inOnahs]) as the last interval, counted from the sighting on [from]. */
    data class Haflagah(
        val days: Int,
        val from: LocalDate?,
        val inOnahs: Boolean = false,
    ) : WhyLine

    /** Yom hachodesh: the Hebrew date of the sighting on [from], a month later, or two when [carried]. */
    data class YomHachodesh(
        val from: LocalDate?,
        val moved: Boolean,
        val carried: Boolean = false,
    ) : WhyLine

    /** Any other veses kavua: a day of the week, sirug or dilug. */
    data class Kavua(
        val pattern: KavuaPattern,
    ) : WhyLine

    /** A fixed interval of [days], set by [times] sightings. */
    data class KavuaInterval(
        val days: Int,
        val times: Int,
    ) : WhyLine

    /** A fixed day [dayOfMonth] of the Hebrew month, set by [times] sightings. */
    data class KavuaDate(
        val dayOfMonth: Int,
        val times: Int,
    ) : WhyLine

    /** Or zarua: the onah before the veses that [of] explains. */
    data class OrZarua(
        val of: WhyLine,
    ) : WhyLine
}

/** An onah on the day card, with its exact times and every reason for it. */
data class OnahDetail(
    val onah: Onah,
    val start: Instant,
    val end: Instant,
    val why: List<WhyLine>,
    val approximate: Boolean,
)

/** Day counts on the day card: the day since the last sighting, and the intervals before it. */
data class DayCounts(
    /** Day n since the period began, counting its first day as 1. */
    val sinceSighting: Int,
    val sightingDate: LocalDate,
    /** The latest intervals between periods, newest first, in days. */
    val intervals: List<Int>,
)

/** Turns the engine's reasons into "Why" lines, naming each sighting by its civil date. */
fun whyLines(
    onah: VesesOnah,
    entryDate: (String) -> LocalDate?,
): List<WhyLine> = onah.reasons.mapNotNull { whyLine(it, entryDate) }

private fun whyLine(
    reason: Reason,
    entryDate: (String) -> LocalDate?,
): WhyLine? =
    when (reason) {
        is Reason.OnahBeinonis -> {
            WhyLine.OnahBeinonis(reason.day, entryDate(reason.sightingId), reason.onDate)
        }

        is Reason.Haflagah -> {
            WhyLine.Haflagah(reason.intervalDays, entryDate(reason.sightingId), reason.inOnahs)
        }

        is Reason.YomHachodesh -> {
            WhyLine.YomHachodesh(entryDate(reason.sightingId), reason.movedFromMissingDay, reason.carried)
        }

        is Reason.Kavua -> {
            WhyLine.Kavua(reason.pattern)
        }

        is Reason.KavuaHaflagah -> {
            WhyLine.KavuaInterval(reason.intervalDays, reason.sightingIds.size)
        }

        is Reason.KavuaHachodesh -> {
            WhyLine.KavuaDate(reason.dayOfMonth, reason.sightingIds.size)
        }

        is Reason.OrZarua -> {
            whyLine(reason.of, entryDate)?.let { WhyLine.OrZarua(it) }
        }

        is Reason.FromEntry, is Reason.SevenDaysEnded, Reason.NoEntries -> {
            null
        }
    }

/** The onahs that touch [date] in [tz], in order. */
fun onahsOn(
    date: LocalDate,
    onahs: List<VesesOnah>,
    tz: TimeZone,
    entryDate: (String) -> LocalDate?,
): List<OnahDetail> =
    onahs
        .filter { it.start < date.plusDays(1).atStartOfDayIn(tz) && it.end > date.atStartOfDayIn(tz) }
        .map { OnahDetail(it.slot.onah, it.start, it.end, whyLines(it, entryDate), it.isApproximate) }

/**
 * The day count on [date]: from the latest period that began on or before it, with the intervals between the
 * periods before that. [cycles] is the whole history, oldest first. Null before the first period.
 */
fun dayCounts(
    date: LocalDate,
    cycles: List<Cycle>,
    maxIntervals: Int = 3,
): DayCounts? {
    val started = cycles.filter { it.startSlot.dayDate <= date && !it.isRestart }
    val last = started.lastOrNull() ?: return null
    val intervals =
        started
            .map { it.startSlot.dayDate }
            .zipWithNext { a, b -> a.daysUntil(b) }
            .reversed()
            .take(maxIntervals)
    return DayCounts(last.startSlot.dayDate.daysUntil(date) + 1, last.startSlot.dayDate, intervals)
}
