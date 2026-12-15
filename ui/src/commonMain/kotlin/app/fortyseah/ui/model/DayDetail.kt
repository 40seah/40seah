package app.fortyseah.ui.model

import app.fortyseah.engine.rules.Cycle
import app.fortyseah.engine.rules.KavuaPattern
import app.fortyseah.engine.rules.Reason
import app.fortyseah.engine.rules.VesesOnah
import app.fortyseah.engine.rules.VestStart
import app.fortyseah.engine.time.Onah
import app.fortyseah.engine.time.civilDays
import app.fortyseah.engine.time.dayNumberOn
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlin.time.Instant

/** One "Why" line on the day card: the rule behind an onah and the entry it counts from. */
sealed interface WhyLine {
    /** Onah beinonis: day [day] (30 or 31) from the sighting on [from]. */
    data class OnahBeinonis(
        val day: Int,
        val from: LocalDate?,
    ) : WhyLine

    /** Haflagah: the same [interval] (onahs when [inOnahs]) as the last one, counted from the sighting on [from]. */
    data class Haflagah(
        val interval: Int,
        val from: LocalDate?,
        val inOnahs: Boolean,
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

    /** A fixed [interval] in days (onahs when [inOnahs]), set by [times] sightings. */
    data class KavuaInterval(
        val interval: Int,
        val times: Int,
        val inOnahs: Boolean,
    ) : WhyLine

    /** A fixed day [dayOfMonth] of the Hebrew month, set by [times] sightings. */
    data class KavuaDate(
        val dayOfMonth: Int,
        val times: Int,
    ) : WhyLine

    /** Or Zarua: the onah before the veses that [of] explains. */
    data class OrZarua(
        val of: WhyLine,
    ) : WhyLine

    /** An onah before the veses that [of] explains, kept since bedikos found blood that long before her periods. */
    data class BedikahOnah(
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
            WhyLine.OnahBeinonis(reason.day, entryDate(reason.sightingId))
        }

        is Reason.Haflagah -> {
            WhyLine.Haflagah(reason.interval, entryDate(reason.sightingId), reason.inOnahs)
        }

        is Reason.YomHachodesh -> {
            WhyLine.YomHachodesh(entryDate(reason.sightingId), reason.movedFromMissingDay, reason.carried)
        }

        is Reason.Kavua -> {
            WhyLine.Kavua(reason.pattern)
        }

        is Reason.KavuaHaflagah -> {
            WhyLine.KavuaInterval(reason.interval, reason.sightingIds.size, reason.inOnahs)
        }

        is Reason.KavuaHachodesh -> {
            WhyLine.KavuaDate(reason.dayOfMonth, reason.sightingIds.size)
        }

        is Reason.OrZarua -> {
            whyLine(reason.of, entryDate)?.let { WhyLine.OrZarua(it) }
        }

        is Reason.BedikahOnah -> {
            whyLine(reason.of, entryDate)?.let { WhyLine.BedikahOnah(it) }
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
    date
        .civilDays(tz)
        .let { (start, end) ->
            onahs.filter { it.start < end && it.end > start }
        }.map { OnahDetail(it.slot.onah, it.start, it.end, whyLines(it, entryDate), it.isApproximate) }

/**
 * The day count on [date] from the latest period that began on or before it, with the engine's intervals up to it.
 * [cycles] and [starts] are the whole history, oldest first. Null before the first period.
 */
fun dayCounts(
    date: LocalDate,
    cycles: List<Cycle>,
    starts: List<VestStart>,
    maxIntervals: Int = 3,
): DayCounts? {
    val last = cycles.lastOrNull { it.startSlot.dayDate <= date }?.startSlot?.dayDate ?: return null
    val intervals =
        starts
            .filter { it.slot.dayDate <= date }
            .asReversed()
            .mapNotNull { it.interval }
            .take(maxIntervals)
    return DayCounts(last.dayNumberOn(date), last, intervals)
}
