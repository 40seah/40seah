package app.fortyseah.engine.calculator

import app.fortyseah.engine.rules.Cycle
import app.fortyseah.engine.rules.HaflagahCount
import app.fortyseah.engine.rules.OnahSlot
import app.fortyseah.engine.rules.VestosRules
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.dayNumbered
import app.fortyseah.zmanim.plusDays

/** What the periods' flows give the vestos: where each flow lies, and a haflagah's count in days or in onahs. */
internal class Flows(
    private val ves: VestosRules,
    private val cycles: List<Cycle>,
) {
    /** Each period's flow, from its first onah through the day of its hefsek (or the earliest hefsek day). */
    private val flows: List<ClosedRange<OnahSlot>> by lazy {
        cycles.map { c ->
            val lastDay = c.hefsekDate ?: c.earliestHefsekDate
            c.startSlot..OnahSlot(lastDay, Onah.DAY)
        }
    }

    /** Whether [slot] falls in the flow of a period that began after [after] and before it, so was never tested. */
    fun duringLaterFlow(
        slot: OnahSlot,
        after: OnahSlot,
    ): Boolean = flows.any { slot > it.start && slot <= it.endInclusive && it.start > after }

    /** The haflagah interval before the [j]th of [sources], in days or in onahs by [VestosRules.haflagahCount]. */
    fun intervalAt(
        sources: List<Source>,
        j: Int,
    ): Int? {
        val previous = sources.previousOf(j) ?: return null
        if (!inOnahs) return sources.daysAt(j)
        return countStart(previous)?.onahNumberOn(sources[j].slot)?.takeIf { it > 0 }
    }

    val inOnahs get() = ves.haflagahCount == HaflagahCount.ONAHS_FROM_END_OF_FLOW

    /** The first night after the hefsek of [s]'s period, from which onahs are counted; null before its hefsek. */
    private fun countStart(s: Source): OnahSlot? =
        cycles
            .lastOrNull { it.startSlot <= s.slot }
            ?.hefsekDate
            ?.let { OnahSlot(it.plusDays(1), Onah.NIGHT) }

    /** The onah numbered [interval] in a count from [s]: in days from [origin], or in onahs from its hefsek. */
    fun afterInterval(
        s: Source,
        origin: OnahSlot,
        interval: Int,
    ): OnahSlot? {
        if (!inOnahs) return OnahSlot(origin.dayDate.dayNumbered(interval), origin.onah)
        return countStart(s)?.onahNumbered(interval)
    }
}
