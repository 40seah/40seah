package app.fortyseah.engine.calculator

import app.fortyseah.engine.rules.Kavua
import app.fortyseah.engine.rules.KavuaKind
import app.fortyseah.engine.rules.KavuaPattern
import app.fortyseah.engine.rules.OnahSlot
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.Reason
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.dayNumbered
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/** A pattern the engine keeps, set by [sources]. */
internal class SetKavua(
    val pattern: KavuaPattern,
    private val sources: List<Source>,
    private val pauses: List<Pause>,
    private val flows: Flows,
    private val intervalsKept: Int,
    private val passLeavesDoubt: Boolean,
) {
    val setSlot: OnahSlot = sources.last().slot
    val setAt: Instant = sources.last().at

    /** For intervals: the interval expected after each source while in effect. */
    val nextInterval: Map<OnahSlot, Int>
        field = LinkedHashMap<OnahSlot, Int>()

    /** For calendar patterns: every expected onah, from the one after the setting sighting, until uprooted. */
    val repeats: List<OnahSlot>
        field = mutableListOf()

    /** The periods on it: the one that set it, and each that came on it while it was in effect. */
    val hits: Set<OnahSlot>
        field = mutableSetOf(setSlot)

    /** Whether [source] is one of those that set it, or came on it in full since. */
    operator fun contains(source: Source): Boolean = source in sources || cameInFullOn(source.slot)

    /** Whether a period on [slot] came on it while it was a vest kavua in full. */
    fun cameInFullOn(slot: OnahSlot): Boolean = slot in hits && inFullAt(slot)

    /** In order, where it was set aside, each until a period on it brought it back, if any. */
    private val aside = mutableListOf<Stretch>()

    /** Set by sightings in the months after a birth: kept in them too. */
    val withinBirthMonths get() = pattern.lechumraBy == RavQuestion.KAVUA_WITHIN_24_MONTHS

    /** Set within the months after the birth [pause] stops vestos for, and so kept in them. */
    private fun setWithin(pause: Stretch): Boolean = withinBirthMonths && setSlot in pause

    /** Its onahs that passed with no period and no bedikah, which did not count toward uprooting it. */
    val unchecked: List<OnahSlot>
        field = mutableListOf()

    /**
     * Whether it keeps onah beinonis off on [slot], as only it is kept (Code of Jewish Family Purity, p. 79): not one kept
     * only lechumra, nor, by the setting, after a pass with no bedikah and no period on it since, which leaves it in doubt.
     */
    fun cancelsAt(slot: OnahSlot): Boolean = inFullAt(slot) && !inDoubtAt(slot)

    /**
     * Whether, by `STRAY_AND_BEINONIS_KEPT`, onah beinonis is kept beside it after the flow [s]: one off it, or one
     * after which its next onah is before [day30], so that onah beinonis comes only once it passed.
     */
    fun leavesBeinonisAfter(
        s: Source,
        day30: LocalDate,
    ): Boolean = s.slot !in hits || nextAfter(s).let { it != null && it.dayDate < day30 }

    /** Its onah expected next after the period [s], if any. */
    fun nextAfter(s: Source): OnahSlot? =
        nextInterval[s.slot]?.let { after(s, it) } ?: repeats.firstOrNull { it > s.slot }

    /** Whether a pass with no bedikah, and no period on it since, leaves it in doubt on [slot]. */
    private fun inDoubtAt(slot: OnahSlot): Boolean =
        passLeavesDoubt && unchecked.any { pass -> pass < slot && hits.none { it > pass && it <= slot } }

    /** From the pregnancy to the end of the months after a birth, a kavua set before waits (DT p. 94). */
    private val waits: List<Stretch> =
        pauses
            .filter { it.kavuaUntil != null && setSlot < it.from }
            .map { p -> Stretch(p.from).also { it.until = p.kavuaUntil } }

    fun waitsAt(slot: OnahSlot): Boolean = waits.any { slot in it }

    /** Whether it waited, and no more, between the periods on [before] and [slot]. */
    fun waitedBetween(
        before: OnahSlot,
        slot: OnahSlot,
    ): Boolean = waits.any { before < it.from && !it.endsAfter(slot) }

    /** Where it is set aside now, if nothing brings it back. */
    val uprootedAt: OnahSlot? get() = aside.lastOrNull()?.takeIf { it.isOpen }?.from

    fun inEffectAt(slot: OnahSlot): Boolean = slot >= setSlot && aside.none { slot in it } && !waitsAt(slot)

    /** From where it is kept only lechumra though set in full, if anywhere: a step past the end of a month. */
    private var lechumraFrom: OnahSlot? = null

    fun keepLechumra(from: OnahSlot) {
        lechumraFrom = lechumraFrom ?: from
    }

    private fun isLechumraAt(slot: OnahSlot): Boolean =
        pattern.lechumra || lechumraFrom.let { it != null && slot >= it }

    /** Whether it is a vest kavua in full on [slot], and not only lechumra. */
    fun inFullAt(slot: OnahSlot): Boolean = inEffectAt(slot) && !isLechumraAt(slot)

    /**
     * For intervals: the onah numbered [interval] from [s], for one in days in the kavua's own onah, where every
     * period on it must fall (Code of Jewish Family Purity, p. 80).
     */
    fun after(
        s: Source,
        interval: Int,
    ): OnahSlot? =
        if (pattern.kind == KavuaKind.EQUAL_ONAHS) {
            s.slot.onahNumbered(interval)
        } else {
            flows.afterInterval(s, OnahSlot(s.slot.dayDate, pattern.onah), interval)
        }

    /** For intervals: every onah kept from [s] while no period comes, the first of them numbered [interval]. */
    fun onahsAfter(
        s: Source,
        interval: Int,
    ): List<OnahSlot> = after(s, interval)?.let { inARow(it, intervalsKept) }.orEmpty()

    /**
     * The last onah of so many [times] its fixed interval, the first of them [due]. In days they end with the whole last
     * day, so three of 20 with day 58 (BB 8:12).
     */
    fun endOf(
        due: OnahSlot,
        times: Int,
    ): OnahSlot =
        inARow(due, times).last().let {
            if (pattern.inOnahs || pattern.kind == KavuaKind.EQUAL_ONAHS) it else it.copy(onah = Onah.DAY)
        }

    /** So many [times] its fixed interval, the first of them [due], each counted from the one before. */
    private fun inARow(
        due: OnahSlot,
        times: Int,
    ): List<OnahSlot> {
        val n = pattern.value
        return generateSequence(due) {
            when {
                pattern.kind == KavuaKind.EQUAL_ONAHS -> it.onahNumbered(n)
                pattern.inOnahs -> it.plusOnahs(n)
                else -> it.copy(dayDate = it.dayDate.dayNumbered(n))
            }
        }.take(times).toList()
    }

    fun setAside(from: OnahSlot) {
        aside += Stretch(from)
    }

    /** Changes or the end of the month ended it, each by its setting, or a step down to nothing: it never comes back. */
    var isGone = false
        private set

    /** It is gone for good from [from], or from where it was set aside before. */
    fun endForGood(from: OnahSlot) {
        if (uprootedAt == null) setAside(from)
        isGone = true
    }

    /**
     * It gives way from [from] to the same vest kavua in full, or to one [by] which its periods came; kept lechumra, it
     * comes back beside that one, from doubt, with a period on it alone (TK 24:79).
     */
    fun giveWay(
        from: OnahSlot,
        by: SetKavua? = null,
    ) {
        val back = by?.takeIf { pattern.lechumra }?.let { hits.firstOrNull { it > from && it !in by.hits } }
        if (back == null) {
            setAside(from)
        } else {
            // What follow found since then comes after it.
            aside.add(0, Stretch(from).also { it.until = back })
        }
    }

    /** A period came on it [at]: it counts among [hits], and brings it back where it was set aside. */
    fun hit(at: OnahSlot) {
        if (uprootedAt != null) aside.last().until = at
        hits += at
    }

    /** The interval expected [after] a period, while in effect. */
    fun expect(
        after: OnahSlot,
        interval: Int,
    ) {
        nextInterval[after] = interval
    }

    /** Its next expected onah, for a pattern of the calendar. */
    fun repeatOn(slot: OnahSlot) {
        repeats += slot
    }

    /** [onah] passed with no period and no bedikah. */
    fun passedUnchecked(onah: OnahSlot) {
        unchecked += onah
    }

    fun toKavua(windows: OnahWindows) = Kavua(pattern, setAt, uprootedAt?.let { windows.of(it).start })

    /** Why it keeps its onah on [slot], for an interval counted [from] a period. */
    fun reasonOn(
        slot: OnahSlot,
        from: Source?,
    ) = Reason.Kavua(
        if (pattern.lechumra || !isLechumraAt(slot)) pattern else pattern.copy(fromDoubt = true),
        from?.id,
    )

    /** Whether vestos are stopped for it on [slot]: one set within the months after a birth is not paused by them. */
    fun pausedAt(slot: OnahSlot): Boolean = pauses.any { slot in it && !setWithin(it) }

    /**
     * Whether, a vest kavua of a date or a weekday, it is stopped on [slot]: it is kept again once the months after a
     * birth end, or at once after a miscarriage, and one set within those months is not stopped by them.
     */
    fun datesPausedAt(slot: OnahSlot): Boolean = pauses.any { it.stopsDatesOn(slot) && !setWithin(it) }
}
