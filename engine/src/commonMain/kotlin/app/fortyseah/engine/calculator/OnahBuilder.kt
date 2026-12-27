package app.fortyseah.engine.calculator

import app.fortyseah.engine.rules.BedikahOnOnah
import app.fortyseah.engine.rules.BeinonisBedikah
import app.fortyseah.engine.rules.BeinonisBedikahDays
import app.fortyseah.engine.rules.Cycle
import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.ONE_BEDIKAH
import app.fortyseah.engine.rules.OnahSlot
import app.fortyseah.engine.rules.Reason
import app.fortyseah.engine.rules.VesesOnah
import app.fortyseah.engine.rules.VestSpan
import app.fortyseah.engine.rules.VestosRules
import app.fortyseah.places.Place
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.OnahWindow
import kotlin.time.Instant

/** Builds the onahs of the timeline from what was projected: their times here, and the bedikah each asks for. */
internal class OnahBuilder(
    private val ves: VestosRules,
    private val clock: HalachicClock,
    private val place: Place,
    private val windows: OnahWindows,
    private val cycles: List<Cycle>,
    private val record: VestRecord,
    /** The bedikah entries in time order. */
    private val bedikahEntries: List<Entry>,
    private val beinonis: BeinonisRules,
) {
    /** The onahs of [found] that reach the range, each with its times, its reasons and the bedikah it asks for. */
    fun build(
        found: Map<OnahSlot, MutableList<Reason>>,
        rangeStart: Instant,
        rangeEnd: Instant,
    ): List<VesesOnah> =
        found.entries
            .sortedBy { it.key }
            .mapNotNull { (slot, reasons) ->
                val window = windows.of(slot)
                if (window.start >= rangeEnd) return@mapNotNull null
                // Only an onah while she is permitted calls for one, and once a period begins, whether or not it
                // counts for vestos, it no longer matters.
                val before = cycles.lastOrNull { it.start < window.start }
                val permitted = before == null || before.mikvahAt?.let { it < window.end } == true
                val bedikah =
                    bedikahAfter(
                        slot,
                        reasons,
                    ).takeIf { permitted && cycles.none { it.start >= window.start } }
                val needsBedikah = bedikah != null
                // At the start and the end of the onah, by the setting, for onah beinonis (DTH 6:8).
                val bedikos =
                    if (reasons.any { it is Reason.OnahBeinonis && beinonisBedikah(slot, it) }) {
                        ves.beinonisBedikah.count
                    } else {
                        ONE_BEDIKAH
                    }
                // An onah kept before a vest that is also a vest of its own lists that vest first.
                val ordered = reasons.sortedBy { it is Reason.Before }
                VesesOnah(
                    slot = slot,
                    hebrewDate = clock.hebrewDate(slot.dayDate),
                    start = window.start,
                    end = window.end,
                    reasons = ordered,
                    isApproximate = window.isApproximate,
                    startsSoonerHere = startsSoonerHere(slot, window),
                    bedikah = bedikah,
                    bedikos = bedikos,
                    bedikahAt =
                        bedikahEntries
                            .map { it.at }
                            .filter { it >= window.start }
                            .getOrNull(bedikos - 1)
                            ?.takeIf { needsBedikah },
                    bedikahAwaitedUntil = bedikah?.awaitedFor?.let { reminderUntil(slot, window.end + it) },
                )
            }
            // An onah before the range still belongs to it while a required bedikah keeps her separated into it.
            .filter { it.end > rangeStart || (it.heldUntil ?: rangeEnd) > rangeStart }

    /** Until when a reminder bedikah after [slot] is asked for: [aDay] after it, or later by the setting. */
    private fun reminderUntil(
        slot: OnahSlot,
        aDay: Instant,
    ): Instant = ves.reminderBedikahUntil.onahsAfter?.let { maxOf(aDay, windows.of(slot.plusOnahs(it)).end) } ?: aDay

    /** Whether [slot], at [window] here, after her latest period, begins sooner on another clock than at its place. */
    private fun startsSoonerHere(
        slot: OnahSlot,
        window: OnahWindow,
    ): Boolean {
        val last = record.sources.lastOrNull()?.takeIf { slot > it.slot } ?: return false
        val there = windows.of(slot, last.place)
        return soonerOnAnotherClock(
            place,
            window.start,
            last.place,
            there.start,
            window.isApproximate || there.isApproximate,
        )
    }

    /**
     * Onah beinonis and a vest kavua require a bedikah after the onah (SA 189:4; Bneh Beisecha 11:1, 11:12); haflagah
     * and yom hachodesh only remind; Or Zarua needs none.
     */
    private fun bedikahAfter(
        slot: OnahSlot,
        reasons: List<Reason>,
    ): BedikahOnOnah? =
        reasons
            .mapNotNull {
                when (it) {
                    is Reason.OnahBeinonis -> BedikahOnOnah.REQUIRED.takeIf { _ -> beinonisBedikah(slot, it) }
                    is Reason.Haflagah, is Reason.YomHachodesh -> BedikahOnOnah.REMINDER_ONLY
                    else -> BedikahOnOnah.REQUIRED.takeIf { _ -> it is Reason.KavuaOnah }
                }
            }.maxOrNull()

    /** Whether onah beinonis [reason] asks for its bedikah after [slot]. */
    private fun beinonisBedikah(
        slot: OnahSlot,
        reason: Reason.OnahBeinonis,
    ): Boolean {
        val onDay = ves.beinonisBedikahDays == BeinonisBedikahDays.DAYS_30_AND_31 || !beinonis.isSecondDay(reason)
        // Once or twice in the onah kept: the day, or the sighting's onah alone.
        val inOnah =
            ves.beinonisBedikah == BeinonisBedikah.EACH_ONAH || slot.onah == Onah.DAY ||
                ves.onahBeinonisSpan == VestSpan.SIGHTING_ONAH
        return onDay && inOnah
    }
}
