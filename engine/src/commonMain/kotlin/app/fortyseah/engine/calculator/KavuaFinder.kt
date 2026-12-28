package app.fortyseah.engine.calculator

import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.FixedRules
import app.fortyseah.engine.rules.Flag
import app.fortyseah.engine.rules.FlagKind
import app.fortyseah.engine.rules.KavuaActivation
import app.fortyseah.engine.rules.KavuaAfterChanges
import app.fortyseah.engine.rules.KavuaChoice
import app.fortyseah.engine.rules.KavuaDecision
import app.fortyseah.engine.rules.KavuaKind
import app.fortyseah.engine.rules.KavuaPattern
import app.fortyseah.engine.rules.KavuaUprooting
import app.fortyseah.engine.rules.OnahSlot
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.VestosRules
import app.fortyseah.engine.rules.WeekdayVest
import app.fortyseah.zmanim.plusDays
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** Finds the vest kavuas: every pattern, which are kept, and how each is followed, set aside and brought back. */
internal class KavuaFinder(
    private val ves: VestosRules,
    private val fixed: FixedRules,
    /** Her answers, with her rav, to the patterns suggested. */
    private val decided: List<KavuaDecision>,
    private val flags: MutableSet<Flag>,
    private val record: VestRecord,
    private val flows: Flows,
    private val months: MonthDates,
    private val windows: OnahWindows,
    private val kavuaPatterns: KavuaPatterns,
    private val bedikahEntries: List<Entry>,
    private val entered: OnahSlot?,
) {
    /** Finds every pattern, then keeps those accepted or set by themselves and offers the rest. */
    fun find(): KavuaResult {
        if (record.sources.isEmpty() && record.findings.isEmpty()) return KavuaResult(emptyList(), emptyList())
        val kavuaSources = record.sources.filter { it.countsForKavua }
        // With sightings in the months after a birth, which set a vest kavua only lechumra by the setting.
        val withBirthMonths = record.sources.filter { it.countsForKavua || it.lechumraBy != null }
        val withinMonths =
            if (withBirthMonths.size == kavuaSources.size) {
                emptyList()
            } else {
                kavuaPatterns.find(withBirthMonths).filter { it.first.lechumraBy == RavQuestion.KAVUA_WITHIN_24_MONTHS }
            }
        val patterns =
            (
                kavuaPatterns.find(
                    kavuaSources,
                    notify = true,
                ) + withinMonths + kavuaPatterns.find(record.findings)
            ).sortedBy { it.second.slot }
        val decisions = decided.associateBy { it.key }
        val set = mutableListOf<SetKavua>()
        val suggestions = mutableListOf<KavuaPattern>()

        // A kavua kept lechumra only adds onahs, so it is kept without being accepted.
        fun kept(
            pattern: KavuaPattern,
            decision: KavuaDecision? = decisions[pattern.key],
        ): Boolean {
            val automatic = ves.kavuaActivation == KavuaActivation.AUTOMATIC_SIMPLE && pattern.kind.simple
            return pattern.lechumra || decision?.choice == KavuaChoice.ACCEPTED ||
                (automatic && decision?.choice != KavuaChoice.IGNORED)
        }
        for ((pattern, setSource) in patterns) {
            val decision = decisions[pattern.key]
            val accepted = decision?.choice == KavuaChoice.ACCEPTED
            val k =
                SetKavua(
                    pattern,
                    setSource.slot,
                    setSource.at,
                    automatic = !accepted,
                    // With a vest kavua, only it is kept (Code of Jewish Family Purity, p. 79), unless she and her rav
                    // say otherwise for this one.
                    cancelsOnahBeinonis = !pattern.lechumra && decision?.cancelsOnahBeinonis ?: true,
                    record.pauses,
                    flows,
                )
            // Once set aside, it cannot come back after another vest kavua was set (Code of Jewish Family Purity,
            // Appendix B, example 3).
            val replacedAt =
                patterns
                    .filter { (other, at) ->
                        at.slot > setSource.slot && !other.sameVesesAs(pattern) && kept(other) && !other.lechumra
                    }.map { it.second.slot }
            val over =
                when {
                    // Kept only lechumra, an interval from findings is followed by findings alone; in full, by periods too.
                    pattern.fromFindings && pattern.lechumra && pattern.kind.byInterval -> record.findings

                    pattern.fromFindings -> (record.findings + record.kavuaAfterFindings).sortedBy { it.slot }

                    k.withinBirthMonths -> withBirthMonths

                    else -> kavuaSources
                }
            follow(k, over, replacedAt)
            // A kavua set in the months after a birth holds only within them (DT p. 94).
            for (p in record.pauses) {
                val end = p.kavuaUntil ?: continue
                if (k.setSlot >= p.from && k.setSlot < end && k.inEffectAt(end)) k.setAside(end)
            }

            // The same vest kavua already in effect (a broken run that started again) is not set twice; one kept only
            // lechumra gives way to it once it is kavua in full.
            fun inEffect(matches: (KavuaPattern) -> Boolean) =
                set.filter { matches(it.pattern) && it.inEffectAt(setSource.slot) }
            val twins = inEffect { it.sameVesesAs(pattern) }
            when {
                twins.any { !it.pattern.lechumra || pattern.lechumra } -> {}

                kept(pattern, decision) -> {
                    // A weekday vest set by three is a fixed interval alone from its own fourth period (SSH 189:6:3).
                    val madeAnInterval =
                        if (ves.weekdayVest == WeekdayVest.THREE_PERIODS_IN_FULL && !pattern.lechumra) {
                            inEffect { pattern.keepsTheDaysOf(it) }.filter { setSource.slot in it.hits }
                        } else {
                            emptyList()
                        }
                    (twins + madeAnInterval).forEach { it.giveWay(setSource.slot) }
                    set += k
                    // A flow a finding began, or was in, is that finding's, not a period off the pattern.
                    flagOffPattern(
                        k,
                        if (pattern.fromFindings) record.kavuaAfterFindings else kavuaSources,
                    )
                    pattern.lechumraBy?.let { flags += Flag.ask(it, k.setAt) }
                    // Once changes ended it, no pass is left to ask of.
                    for (onah in k.unchecked.takeUnless { k.isGone }.orEmpty()) {
                        flags +=
                            Flag.ask(RavQuestion.UPROOTING_WITHOUT_BEDIKAH, windows.of(onah).end)
                    }
                }

                decision == null && !k.uprootedBy(record.known) -> {
                    suggestions += pattern
                }
            }
        }
        // A day-of-week pattern whose interval is already a fixed haflagah adds nothing to suggest.
        val shown =
            suggestions.filterNot { p ->
                p.kind == KavuaKind.DAY_OF_WEEK &&
                    set.any { !it.uprootedBy(record.known) && it.pattern.keepsTheDaysOf(p) }
            }
        return KavuaResult(set, shown)
    }

    /** A fixed haflagah of the same weeks, in the same onah, as the day-of-week pattern [weekday]. */
    private fun KavuaPattern.keepsTheDaysOf(weekday: KavuaPattern): Boolean =
        kind == KavuaKind.HAFLAGAH && weeksApart(value) == weekday.value && onah == weekday.onah

    private fun KavuaPattern.sameVesesAs(other: KavuaPattern): Boolean =
        kind == other.kind && value == other.value && step == other.step && onah == other.onah &&
            kind != KavuaKind.DILUG_HAFLAGAH && kind != KavuaKind.DILUG_YOM_HACHODESH

    /**
     * A miss counts once the kavua's onah passes with no period; a period on it restores a fixed interval or date
     * after one time (Code of Jewish Family Purity, pp. 74-75, 81) unless another kavua or, by the setting, changes came.
     */
    private fun follow(
        k: SetKavua,
        kavuaSources: List<Source>,
        replacedAt: List<OnahSlot>,
    ) {
        val p = k.pattern
        val start = kavuaSources.indexOfFirst { it.slot == k.setSlot }
        var misses = 0
        var changes = 0
        // The sources that began a period: one that bled again is one change at most.
        val periods = kavuaSources.filterIndexed { j, _ -> kavuaSources.beginsPeriodAt(j) }
        // Of a sirug, how many periods came between two of the dates that set it, and how many since the last one due.
        val between = if (p.kind == KavuaKind.SIRUG) p.periodsBetween(kavuaSources, periods) else 0
        var sinceDue = 0

        fun comesBack(at: OnahSlot): Boolean = p.kind.simple && replacedAt.none { it <= at }

        /**
         * Counts a miss of [onah]; with enough of them, sets the kavua aside after it and says so. By the setting, a pass
         * counts only with a bedikah during it, and one without is noted for her to say.
         */
        fun miss(onah: OnahSlot): Boolean {
            // A pass she may have seen on, unchecked, starts the count of passes again, the stricter side.
            if (!checked(onah)) {
                k.passedUnchecked(onah)
                misses = 0
                return false
            }
            val from = onah.plusOnahs(1)
            misses++
            if (misses < fixed.uprootingMisses) return false
            k.setAside(from)
            misses = 0
            return true
        }

        /**
         * Counts the period begun at [s] as one off it, unless only [between] two on it; whether, by the setting, enough
         * ended it. They need no bedikah, which is for a pass with no period (Am Mordechai 24, pp. 126 and 129).
         */
        fun change(s: Source): Boolean {
            if (ves.kavuaAfterChanges == KavuaAfterChanges.COMES_BACK || ++sinceDue <= between) return false
            sinceDue = 0
            if (++changes < fixed.uprootingMisses) return false
            k.endForGood(s.slot)
            return true
        }

        fun hit(s: Source) {
            k.hit(s.slot)
            misses = 0
            changes = 0
            sinceDue = 0
        }
        when {
            p.kind.byInterval -> {
                // The interval expected next: fixed, or growing by the step with each match.
                var expected = if (p.kind == KavuaKind.HAFLAGAH) p.value else p.value + p.step * fixed.kavuaTimes
                var last = kavuaSources[start]
                k.expect(k.setSlot, expected)
                for (j in start + 1 until kavuaSources.size) {
                    val s = kavuaSources[j]
                    if (k.waitsAt(s.slot)) continue
                    val previous = kavuaSources.previousOf(j)
                    val due = previous?.let { k.after(it, expected) }
                    val on = s.slot == due
                    // By its whole cycle, though the period before it bled again since. With none, as the first after
                    // a pause, it is neither on it nor off it.
                    val onset = kavuaSources.takeIf { it.cycleAt(j) != null }?.onsetBefore(j)
                    val onIt = onset?.let { s.slot == k.after(it, expected) }
                    if (onIt == true) changes = 0
                    when {
                        k.uprootedAt != null -> {
                            when {
                                on && comesBack(s.slot) -> hit(s)
                                onIt == false && change(s) -> return
                                else -> continue
                            }
                        }

                        due == null -> {}

                        on -> {
                            hit(s)
                            if (p.kind == KavuaKind.DILUG_HAFLAGAH) expected += p.step
                        }

                        // A period before the kavua's onah, even on its day, never reached it (p. 82).
                        s.slot < due -> {
                            if (onIt == false && change(s)) return
                        }

                        // Missed when its onah passed.
                        else -> {
                            val aside = miss(due)
                            if (onIt == false && change(s)) return
                            if (aside) continue
                        }
                    }
                    if (expected > 0) k.expect(s.slot, expected)
                    last = s
                }
                // Its next onah, passed with no period entered: with no bedikah in it, in doubt now; else,
                // with one miss to go, it sets it aside.
                val next = k.after(last, expected)
                if (next != null && k.uprootedAt == null && !k.pausedAt(next)) {
                    if (!checked(next)) {
                        k.passedUnchecked(next)
                    } else if (misses + 1 >= fixed.uprootingMisses) {
                        k.setAside(next.plusOnahs(1))
                    }
                }
            }

            else -> {
                var slot = k.setSlot
                // Far past the last period entered, or the months after a birth when a kavua of a date returns.
                val horizon = listOfNotNull(record.known, record.pauses.lastOrNull()?.datesFrom).max().dayDate
                repeat(MAX_REPEATS) {
                    val prev = slot
                    val nextDate = nextExpected(p, slot.dayDate) ?: return
                    slot = OnahSlot(nextDate, p.onah)
                    val on = kavuaSources.firstOrNull { it.slot == slot }
                    for (s in periods) if (s.slot > prev && s.slot < slot && !k.waitsAt(s.slot) && change(s)) return
                    when {
                        k.uprootedAt != null -> {
                            // Nothing after the last entry can bring it back.
                            if (slot > record.known) return
                            if (on != null && comesBack(slot)) hit(on) else return@repeat
                        }

                        // Nothing on it counts while it waits for the months after a birth to end (DT p. 94).
                        k.waitsAt(slot) -> {}

                        on != null -> {
                            hit(on)
                        }

                        // Not tested while vestos are stopped (SA 189:34), nor while she was still niddah from a
                        // period that came early, when such a date is carried (p. 91).
                        k.datesPausedAt(slot) -> {
                            sinceDue = 0
                        }

                        flows.duringLaterFlow(slot, after = k.setSlot) -> {}

                        // She keeps the onah of the miss that sets it aside: at once on its first date after the
                        // months after a birth (DT p. 94).
                        else -> {
                            if (k.waitsAt(prev)) misses = fixed.uprootingMisses - 1
                            miss(slot)
                        }
                    }
                    k.repeatOn(slot)
                    if (slot.dayDate > horizon.plusDays(REPEAT_AHEAD_DAYS)) return
                }
            }
        }
    }

    /** The most of [periods] that came between two of the ones of [sources] that set it. */
    private fun KavuaPattern.periodsBetween(
        sources: List<Source>,
        periods: List<Source>,
    ): Int =
        sources
            .filter { it.id in sightingIds }
            .zipWithNext { a, b -> periods.count { it.slot > a.slot && it.slot < b.slot } }
            .max()

    /**
     * Whether [onah] passing counts toward uprooting: by the setting, only with a bedikah in it; a later one is for the
     * rav (BB 11:9 n. יח, n. כ). One not over by the latest entry of any kind is taken as checked, as projected.
     */
    private fun checked(onah: OnahSlot): Boolean {
        if (ves.kavuaUprooting == KavuaUprooting.BY_ITSELF || onah >= checkNotNull(entered)) return true
        // Each bedikah in the onah as kept where it was recorded (ADR 0082).
        return bedikahEntries.any { b -> windows.of(onah, b.place).let { w -> b.at in w.start..<w.end } }
    }

    /** The next date a calendar pattern expects after [date], the last one it expected or the one that set it. */
    private fun nextExpected(
        p: KavuaPattern,
        date: LocalDate,
    ): LocalDate? =
        when (p.kind) {
            KavuaKind.YOM_HACHODESH -> {
                months.nextMonthDate(date)
            }

            KavuaKind.SIRUG -> {
                months.monthDates(date).elementAt(p.step)
            }

            KavuaKind.DAY_OF_WEEK -> {
                date.plus(p.value, DateTimeUnit.WEEK)
            }

            // A stepping date carries on past the end of the month into the next.
            KavuaKind.DILUG_YOM_HACHODESH -> {
                months.dilugMonthDate(date)?.plusDays(p.step)
            }

            KavuaKind.HAFLAGAH, KavuaKind.DILUG_HAFLAGAH -> {
                null
            }
        }

    /** A sighting that falls outside a kavua that cancels onah beinonis is flagged, so the user can review it. */
    private fun flagOffPattern(
        k: SetKavua,
        kavuaSources: List<Source>,
    ) {
        if (!k.cancelsOnahBeinonis) return
        val p = k.pattern
        for ((j, s) in kavuaSources.withIndex()) {
            if (!(s.slot > k.setSlot) || !k.inEffectAt(s.slot)) continue
            // The first period after a pause has no interval to be off by.
            val afterPause = p.kind.byInterval && kavuaSources.getOrNull(j - 1)?.segment != s.segment
            if (s.slot !in k.hits && !afterPause) flags += Flag(FlagKind.KAVUA_OFF_PATTERN, s.at, s.id)
        }
    }

    private companion object {
        /** The most dates a kavua of the calendar is followed for, a bound should [REPEAT_AHEAD_DAYS] not end it. */
        const val MAX_REPEATS = 400

        /** How far past the last period entered, or the months after a birth, a kavua of the calendar is followed. */
        const val REPEAT_AHEAD_DAYS = 800
    }
}

/** The patterns kept, and those offered to her. */
internal class KavuaResult(
    val set: List<SetKavua>,
    val suggestions: List<KavuaPattern>,
)
