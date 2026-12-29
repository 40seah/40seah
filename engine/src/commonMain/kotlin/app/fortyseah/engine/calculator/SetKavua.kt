package app.fortyseah.engine.calculator

import app.fortyseah.engine.rules.Kavua
import app.fortyseah.engine.rules.KavuaKind
import app.fortyseah.engine.rules.KavuaPattern
import app.fortyseah.engine.rules.OnahSlot
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.Reason
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/** A pattern the engine keeps: accepted by the user, or set by itself. */
internal class SetKavua(
    val pattern: KavuaPattern,
    val setSlot: OnahSlot,
    val setAt: Instant,
    private val automatic: Boolean,
    val cancelsOnahBeinonis: Boolean,
    private val pauses: List<Pause>,
    private val flows: Flows,
) {
    /** For intervals: the interval expected after each source while in effect. */
    val nextInterval: Map<OnahSlot, Int>
        field = LinkedHashMap<OnahSlot, Int>()

    /** For calendar patterns: every expected onah, from the one after the setting sighting, until uprooted. */
    val repeats: List<OnahSlot>
        field = mutableListOf()

    /** The periods on it: the one that set it, and each that came on it while it was in effect. */
    val hits: Set<OnahSlot>
        field = mutableSetOf(setSlot)

    /** In order, where misses, changes or another kavua set it aside, each until a period on it brought it back, if any. */
    private val aside = mutableListOf<Stretch>()

    /** Set by sightings in the months after a birth: kept in them too. */
    val withinBirthMonths get() = pattern.lechumraBy == RavQuestion.KAVUA_WITHIN_24_MONTHS

    /** Set within the months after the birth [pause] stops vestos for, and so kept in them. */
    private fun setWithin(pause: Stretch): Boolean = withinBirthMonths && setSlot in pause

    /** Its onahs that passed with no period and no bedikah, which did not count toward uprooting it. */
    val unchecked: List<OnahSlot>
        field = mutableListOf()

    /**
     * Whether it keeps onah beinonis off on [slot]: not after a pass with no bedikah and no period on it since,
     * when whether it still stands is in doubt, so both are kept.
     */
    fun cancelsAt(slot: OnahSlot): Boolean = cancelsOnahBeinonis && inEffectAt(slot) && !inDoubtAt(slot)

    /**
     * Whether, by `STRAY_AND_BEINONIS_KEPT`, onah beinonis is kept beside it after the flow [s]: one off it, or one
     * after which its next onah is before [day30], so that onah beinonis comes only once it passed.
     */
    fun leavesBeinonisAfter(
        s: Source,
        day30: LocalDate,
    ): Boolean {
        val next = nextInterval[s.slot]?.let { after(s, it) } ?: repeats.firstOrNull { it > s.slot }
        return s.slot !in hits || (next != null && next.dayDate < day30)
    }

    /** Whether a pass with no bedikah, and no period on it since, leaves it in doubt on [slot]. */
    private fun inDoubtAt(slot: OnahSlot): Boolean =
        unchecked.any { pass -> pass < slot && hits.none { it > pass && it <= slot } }

    /** From the pregnancy to the end of the months after a birth, a kavua set before waits (DT p. 94). */
    private val waits: List<Stretch> =
        pauses
            .filter { it.kavuaUntil != null && setSlot < it.from }
            .map { p -> Stretch(p.from).also { it.until = p.kavuaUntil } }

    fun waitsAt(slot: OnahSlot): Boolean = waits.any { slot in it }

    /** Where it is set aside now, if nothing brings it back. */
    val uprootedAt: OnahSlot? get() = aside.lastOrNull()?.takeIf { it.isOpen }?.from

    /** Set aside by the entries themselves, by [slot]; not only if nothing more is entered. */
    fun uprootedBy(slot: OnahSlot): Boolean = uprootedAt.let { it != null && it <= slot }

    fun inEffectAt(slot: OnahSlot): Boolean = slot >= setSlot && aside.none { slot in it } && !waitsAt(slot)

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

    fun setAside(from: OnahSlot) {
        aside += Stretch(from)
    }

    /** Changes ended it, by the setting: nothing brings it back. */
    var isGone = false
        private set

    /** It is gone for good from [from], or from where it was set aside before. */
    fun endForGood(from: OnahSlot) {
        if (uprootedAt == null) setAside(from)
        isGone = true
    }

    /** It gave way to another vest kavua of the same days, and no period since brought it back. */
    private var gaveWay = false

    /**
     * It gives way from [from] to another vest kavua of the same days: the same in full, or a fixed interval; one kept
     * lechumra comes back beside the [interval], from doubt, with a period on it alone (TK 24:79).
     */
    fun giveWay(
        from: OnahSlot,
        interval: SetKavua? = null,
    ) {
        val back = interval?.takeIf { pattern.lechumra }?.let { hits.firstOrNull { it > from && it !in interval.hits } }
        if (back == null) {
            setAside(from)
            gaveWay = true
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

    fun toKavua(windows: OnahWindows) =
        Kavua(
            pattern,
            automatic,
            cancelsOnahBeinonis,
            setAt,
            uprootedAt?.let { windows.of(it).start },
            // Only where the doubt changes something: a kavua that cancels onah beinonis.
            inDoubt =
                cancelsOnahBeinonis &&
                    unchecked.maxOrNull()?.let { inDoubtAt(maxOf(it, hits.max()).plusOnahs(1)) } == true,
            gaveWay = gaveWay,
        )

    fun reason(
        interval: Int,
        from: OnahSlot,
    ): Reason =
        when (pattern.kind) {
            KavuaKind.HAFLAGAH -> Reason.KavuaHaflagah(interval, from, pattern)
            KavuaKind.YOM_HACHODESH -> Reason.KavuaHachodesh(pattern)
            else -> Reason.Kavua(pattern)
        }

    /** Whether vestos are stopped for it on [slot]: one set within the months after a birth is not paused by them. */
    fun pausedAt(slot: OnahSlot): Boolean = pauses.any { slot in it && !setWithin(it) }

    /**
     * Whether, a vest kavua of a date or a weekday, it is stopped on [slot]: it is kept again once the months after a
     * birth end, or at once after a miscarriage, and one set within those months is not stopped by them.
     */
    fun datesPausedAt(slot: OnahSlot): Boolean = pauses.any { it.stopsDatesOn(slot) && !setWithin(it) }
}
