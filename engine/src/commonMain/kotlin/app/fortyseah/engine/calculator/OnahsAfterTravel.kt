package app.fortyseah.engine.calculator

import app.fortyseah.engine.rules.OnahAfterTravel
import app.fortyseah.engine.rules.OnahSlot
import app.fortyseah.engine.rules.PlaceLeft
import app.fortyseah.engine.rules.Reason
import app.fortyseah.engine.rules.slot
import app.fortyseah.engine.rules.withoutMistakes
import app.fortyseah.places.Place
import app.fortyseah.places.onAnotherClock
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.OnahWindow

/** The times an onah is kept, and the places whose times it begins and ends by; null for where she is. */
internal data class KeptWindow(
    val window: OnahWindow,
    val beginsBy: Place?,
    val endsBy: Place?,
    /** The onah it begins in where she is: its own, or an earlier one by [beginsBy]. */
    val beginsIn: OnahSlot,
)

/** The times of the onahs she keeps at [place], having [left] others for it, by [rule]; [seenAt]: each entry's place. */
internal class OnahsAfterTravel(
    private val rule: OnahAfterTravel,
    private val clock: HalachicClock,
    private val windows: OnahWindows,
    private val place: Place,
    private val left: List<PlaceLeft>,
    private val seenAt: Map<String, Place>,
) {
    /** The times [slot], kept for [reasons], is kept; one kept only before a vest goes by where she is. */
    fun of(
        slot: OnahSlot,
        reasons: List<Reason>,
    ): KeptWindow {
        val here = windows.of(slot)
        val vests = reasons.filter { it !is Reason.Before && !it.asksOnlyForABedikah }
        // Where she is comes first, so it is the one taken where another place's time is the same.
        val all = listOf(Times(null, here)) + byPlacesLeft(slot, here, vests) + byWhereSheSaw(slot, here, vests)
        val first = all.minBy { it.window.start }
        val last = all.maxBy { it.window.end }
        val approximate = first.window.isApproximate || last.window.isApproximate
        val window = OnahWindow(first.window.start, last.window.end, approximate)
        val beginsIn = if (first.place == null) slot else clock.classify(window.start, place).slot
        return KeptWindow(window, first.place, last.place, beginsIn)
    }

    /**
     * By each place she left while [slot] was on, there or here: from when it begins [here] until it ends there. A place
     * she left before that, for a stop on the way, does not count (Vestos Behalacha 184:4, siman 11, p. רסז).
     */
    private fun byPlacesLeft(
        slot: OnahSlot,
        here: OnahWindow,
        vests: List<Reason>,
    ): List<Times> {
        val limited = rule.onlyKavuaAndBeinonis && vests.none { it is Reason.Kavua || it is Reason.OnahBeinonis }
        if (!rule.untilEndedInBoth || limited || vests.isEmpty()) return emptyList()
        return left.withoutMistakes().mapNotNull { (from, at) ->
            elsewhere(slot, here, from)
                ?.takeIf { (_, there) ->
                    val begins = if (rule.onlyCutShort) here.start else minOf(here.start, there.start)
                    at >= begins && at < maxOf(here.end, there.end)
                }?.let { it.copy(window = it.window.copy(start = here.start)) }
        }
    }

    /** By where the sighting was that an interval among [vests] is counted from, whole. */
    private fun byWhereSheSaw(
        slot: OnahSlot,
        here: OnahWindow,
        vests: List<Reason>,
    ): List<Times> {
        if (!rule.intervalsByBoth) return emptyList()
        return vests.mapNotNull { it.countedFrom }.mapNotNull { elsewhere(slot, here, seenAt.getValue(it)) }
    }

    /** The times of [slot] at [from], or null where clocks show the same time as [here]. */
    private fun elsewhere(
        slot: OnahSlot,
        here: OnahWindow,
        from: Place,
    ): Times? = if (onAnotherClock(from.timeZone, place, here.start)) Times(from, windows.of(slot, from)) else null

    /** The sighting the interval of this vest is counted from; null where it is kept for none. */
    private val Reason.countedFrom: String?
        get() =
            when (this) {
                is Reason.Haflagah -> sightingId
                is Reason.Kavua -> sightingId
                else -> null
            }

    /** An onah's times at another [place], or where she is with none. */
    private data class Times(
        val place: Place?,
        val window: OnahWindow,
    )
}
