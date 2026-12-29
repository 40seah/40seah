package app.fortyseah.engine.calculator

import app.fortyseah.engine.rules.BedikahOnOnah
import app.fortyseah.engine.rules.BeinonisBedikah
import app.fortyseah.engine.rules.BestBedikah
import app.fortyseah.engine.rules.Cycle
import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.LeftToRav
import app.fortyseah.engine.rules.ONE_BEDIKAH
import app.fortyseah.engine.rules.OnahSlot
import app.fortyseah.engine.rules.RavLine
import app.fortyseah.engine.rules.Reason
import app.fortyseah.engine.rules.ReminderBedikahUntil
import app.fortyseah.engine.rules.VesesOnah
import app.fortyseah.engine.rules.VestSpan
import app.fortyseah.engine.rules.VestosRules
import app.fortyseah.places.Place
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.OnahWindow
import app.fortyseah.zmanim.plusDays
import kotlin.time.Instant

/** Builds the onahs of the timeline from what was projected: their times here, and the bedikah each asks for. */
internal class OnahBuilder(
    private val ves: VestosRules,
    private val clock: HalachicClock,
    private val place: Place,
    private val windows: OnahWindows,
    private val cycles: List<Cycle>,
    private val record: VestRecord,
    private val bedikahEntries: List<Entry>,
    private val beinonis: BeinonisCount,
    private val openForRav: Set<LeftToRav>,
) {
    /** The onahs of [found] that reach the range, each with its times, its reasons and the bedikah it asks for. */
    fun build(
        found: Map<OnahSlot, List<Reason>>,
        rangeStart: Instant,
        rangeEnd: Instant,
    ): List<VesesOnah> =
        found.entries
            .sortedBy { it.key }
            .mapNotNull { (slot, reasons) ->
                val window = windows.of(slot)
                if (window.start >= rangeEnd) return@mapNotNull null
                // Only an onah that begins while she is permitted calls for one, or her mikvah's where it asks for no
                // more; once a period begins, whether or not it counts for vestos, it no longer matters.
                val by = if (reasons.all(Reason::asksOnlyForABedikah)) window.end else window.start
                val before = cycles.lastOrNull { it.start < window.start }
                val permitted = before == null || before.mikvahAt?.let { it <= by } == true
                val asking =
                    if (permitted && cycles.none { it.start >= window.start }) {
                        reasons.mapNotNull { reason -> bedikahFor(slot, reason)?.let { reason to it } }
                    } else {
                        emptyList()
                    }
                val bedikah = asking.maxOfOrNull { it.second }
                // At the start and the end of the onah, by the setting, for onah beinonis (DTH 6:8).
                val bedikos =
                    if (asking.any { (reason, _) -> reason is Reason.OnahBeinonis }) {
                        ves.beinonisBedikah.count
                    } else {
                        ONE_BEDIKAH
                    }
                // An onah kept before a vest that is also a vest of its own lists that vest first; last what keeps none.
                val ordered = reasons.sortedWith(compareBy({ it.asksOnlyForABedikah }, { it is Reason.Before }))
                VesesOnah(
                    slot = slot,
                    hebrewDate = clock.hebrewDate(slot.dayDate),
                    start = window.start,
                    end = window.end,
                    reasons = ordered,
                    isApproximate = window.isApproximate,
                    startsSoonerHere = RavLine.ONAH_BEGINS_SOONER in openForRav && startsSoonerHere(slot, window),
                    bedikah = bedikah,
                    bedikos = bedikos,
                    bedikahAt =
                        bedikahEntries
                            .map { it.at }
                            .filter { it >= window.start }
                            .getOrNull(bedikos - 1)
                            ?.takeIf { bedikah != null },
                    bedikahAwaitedUntil = bedikah?.awaitedFor?.let { reminderUntil(slot, window.end + it) },
                    bedikahBest = bestBedikah(slot, asking.map { it.first }),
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
     * By the setting, the day onah of the day after [slot]'s, where only day 30 of onah beinonis is [asking] for a
     * bedikah: another vest that asks for one asks as it ends.
     */
    private fun bestBedikah(
        slot: OnahSlot,
        asking: List<Reason>,
    ): BestBedikah? {
        if (!ves.beinonisBedikahDays.bestTheNextDay || asking.isEmpty()) return null
        if (!asking.all { it is Reason.OnahBeinonis && beinonis.isDay30(it) }) return null
        val day = OnahSlot(slot.dayDate.plusDays(1), Onah.DAY)
        return BestBedikah(day.dayDate, windows.of(day).start)
    }

    /**
     * Onah beinonis and a vest kavua require a bedikah after the onah (SA 189:4; Bneh Beisecha 11:1, 11:12); haflagah
     * and yom hachodesh only remind, if they do by the setting; Or Zarua needs none.
     */
    private fun bedikahFor(
        slot: OnahSlot,
        reason: Reason,
    ): BedikahOnOnah? =
        when (reason) {
            is Reason.OnahBeinonis -> {
                beinonisBedikah(slot, reason)
            }

            is Reason.Haflagah, is Reason.YomHachodesh -> {
                BedikahOnOnah.REMINDER_ONLY.takeIf { ves.reminderBedikahUntil != ReminderBedikahUntil.NOT_ASKED }
            }

            is Reason.KavuaOnah -> {
                BedikahOnOnah.REQUIRED
            }

            else -> {
                null
            }
        }

    /** The bedikah onah beinonis [reason] asks for after [slot], if any. */
    private fun beinonisBedikah(
        slot: OnahSlot,
        reason: Reason.OnahBeinonis,
    ): BedikahOnOnah? {
        // Once or twice in the onah kept: the day, or the sighting's onah alone.
        val inOnah =
            ves.beinonisBedikah == BeinonisBedikah.EACH_ONAH || slot.onah == Onah.DAY ||
                ves.onahBeinonisSpan == VestSpan.SIGHTING_ONAH
        val onDay = if (beinonis.isSecondDay(reason)) ves.beinonisBedikahDays.onSecondDay else BedikahOnOnah.REQUIRED
        return onDay.takeIf { inOnah }
    }
}
