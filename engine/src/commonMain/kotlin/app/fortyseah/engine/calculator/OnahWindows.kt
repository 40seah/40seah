package app.fortyseah.engine.calculator

import app.fortyseah.engine.rules.Kept
import app.fortyseah.engine.rules.OnahSlot
import app.fortyseah.engine.rules.OnahTimes
import app.fortyseah.places.Place
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.OnahWindow
import kotlin.time.Instant

/** The times of the onahs, where the user is now or at a place given. */
internal class OnahWindows(
    private val clock: HalachicClock,
    private val times: OnahTimes,
    private val place: Place,
) {
    /** The times of [slot] [at] a place, by default where the user is now, widened by [OnahTimes]. */
    fun of(
        slot: OnahSlot,
        at: Place = place,
    ): OnahWindow {
        var window = clock.onahWindow(slot.dayDate, slot.onah, at)
        val edges = times.edges
        if (slot.onah == Onah.DAY && (edges.dayFromDawn || edges.dayToNightfall)) {
            val day = clock.boundaries(slot.dayDate, at)
            window =
                OnahWindow(
                    if (edges.dayFromDawn) day.dawn else window.start,
                    if (edges.dayToNightfall) day.nightfall else window.end,
                    window.isApproximate || (edges.dayFromDawn && day.dawnIsApproximate),
                )
        }
        val short = OnahTimes.TWELVE_HOURS - (window.end - window.start)
        if (times.twelveHours == Kept.NOT_KEPT || !short.isPositive()) return window
        val start = window.start - short / ONAH_ENDS
        return window.copy(start = start, end = start + OnahTimes.TWELVE_HOURS)
    }

    private companion object {
        /** An onah's two ends, which share equally what it lacks of [OnahTimes.TWELVE_HOURS]. */
        const val ONAH_ENDS = 2
    }
}

/**
 * Whether [here] at [hereAt] comes before [there] at [thereAt] on another clock, neither a fallback: the case to ask
 * a rav (ADRs 0082, 0084). Clocks compare by UTC offset: two zones on one clock are one.
 */
internal fun soonerOnAnotherClock(
    hereAt: Place,
    here: Instant,
    thereAt: Place,
    there: Instant,
    approximate: Boolean,
): Boolean = !approximate && here < there && hereAt.timeZone.offsetAt(here) != thereAt.timeZone.offsetAt(here)
