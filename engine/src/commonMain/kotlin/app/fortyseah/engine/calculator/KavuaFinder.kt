package app.fortyseah.engine.calculator

import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.FixedRules
import app.fortyseah.engine.rules.Flag
import app.fortyseah.engine.rules.KavuaAfterChanges
import app.fortyseah.engine.rules.KavuaKind
import app.fortyseah.engine.rules.KavuaPattern
import app.fortyseah.engine.rules.KavuaUprooting
import app.fortyseah.engine.rules.KavuaWithNoPeriod
import app.fortyseah.engine.rules.OnahSlot
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.StepPastTheMonth
import app.fortyseah.engine.rules.VestKavua
import app.fortyseah.engine.rules.VestosRules
import app.fortyseah.zmanim.plusDays
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** Finds the vest kavuas, in full and only lechumra, and how each is followed, set aside and brought back. */
internal class KavuaFinder(
    private val ves: VestosRules,
    private val fixed: FixedRules,
    private val flags: MutableSet<Flag>,
    private val record: VestRecord,
    private val flows: Flows,
    private val months: MonthDates,
    private val windows: OnahWindows,
    private val kavuaPatterns: KavuaPatterns,
    private val bedikahEntries: List<Entry>,
    private val entered: OnahSlot?,
) {
    /** Every vest kavua that was set, oldest first: each pattern found, by itself. */
    fun find(): List<SetKavua> {
        if (ves.vestKavua == VestKavua.KAVUA_NOT_KEPT) return emptyList()
        if (record.sources.isEmpty() && record.findings.isEmpty()) return emptyList()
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
                kavuaPatterns.find(kavuaSources) + withinMonths + kavuaPatterns.find(record.findings)
            ).sortedBy { (_, sources) -> sources.last().slot }
        val set = mutableListOf<SetKavua>()
        for ((pattern, sources) in patterns) {
            if (!areItsOwn(sources, pattern, set)) continue
            val k =
                SetKavua(
                    pattern,
                    sources,
                    record.pauses,
                    flows,
                    intervalsKept(pattern),
                    ves.kavuaUprooting.leavesDoubt,
                )
            val over =
                when {
                    // Kept only lechumra, an interval from findings is followed by findings alone; in full, by periods too.
                    pattern.fromFindings && pattern.lechumra && pattern.kind.byInterval -> record.findings

                    pattern.fromFindings -> (record.findings + record.kavuaAfterFindings).sortedBy { it.slot }

                    k.withinBirthMonths -> withBirthMonths

                    else -> kavuaSources
                }
            follow(k, over, earlier = set, later = patterns.filter { (_, theirs) -> theirs.last().slot > k.setSlot })
            // A kavua set in the months after a birth holds only within them (DT p. 94).
            for (p in record.pauses) {
                val end = p.kavuaUntil ?: continue
                if (k.setSlot >= p.from && k.setSlot < end && k.inEffectAt(end)) k.setAside(end)
            }
            // The same vest kavua already in effect (a broken run that started again) is not set twice; one kept only
            // lechumra gives way to it once it is kavua in full.
            val inEffect = set.filter { it.inEffectAt(k.setSlot) }
            val twins =
                inEffect.filter {
                    it.pattern.hasTheRuleOf(pattern) &&
                        (pattern.kind.simple || it.nextAfter(sources.last()) == k.nextAfter(sources.last()))
                }
            if (twins.any { pattern.lechumra || it.inFullAt(k.setSlot) }) continue
            twins.forEach { it.giveWay(k.setSlot) }
            inEffect.filter { k.takesIn(it) }.forEach { it.giveWay(k.setSlot, by = k) }
            set += k
            pattern.lechumraBy?.let { flags += Flag.ask(it, k.setAt) }
            // Once it is over for good, no pass is left to ask of.
            if (!k.isGone) {
                for (onah in k.unchecked) {
                    flags += Flag.ask(RavQuestion.UPROOTING_WITHOUT_BEDIKAH, windows.of(onah).end)
                }
            }
        }
        return set
    }

    /** How many onahs in a row of the interval [pattern] she keeps while no period comes: one, or by the setting three. */
    private fun intervalsKept(pattern: KavuaPattern): Int =
        if (ves.kavuaWithNoPeriod == KavuaWithNoPeriod.THREE_KEPT_THEN_UPROOTED && !pattern.kind.steps) {
            fixed.uprootingMisses
        } else {
            1
        }

    /**
     * Whether [sources] are enough for [pattern], less the first if it came on one of [earlier] in full (Shach 189:18,
     * 24; TK 24:89), and not if all after it came by one fixed interval (TK 24:78, 24:94). A simple kind always is.
     */
    private fun areItsOwn(
        sources: List<Source>,
        pattern: KavuaPattern,
        earlier: List<SetKavua>,
    ): Boolean {
        if (pattern.kind.simple) return true
        val afterTheFirst = sources.drop(1)
        val fixedIntervals = earlier.filter { it.pattern.kind == KavuaKind.HAFLAGAH && !it.pattern.lechumra }
        if (fixedIntervals.any { k -> afterTheFirst.all { it in k } }) return false
        val terms = if (pattern.kind.byInterval) afterTheFirst else sources
        val onAVest = earlier.any { it.cameInFullOn(terms.first().slot) }
        return terms.drop(if (onAVest) 1 else 0).size >= fixed.kavuaTimes
    }

    /**
     * Whether [other] gives way to this one, set in full, as its periods came by this: to an interval (BB 30:2; SSH
     * 189:6:3; TK 24:78), or a date of every second month to the same date in every month (TK 24:80).
     */
    private fun SetKavua.takesIn(other: SetKavua): Boolean {
        val its = other.pattern
        if (pattern.lechumra || pattern.onah != its.onah) return false
        val fromItsPeriods = pattern.sightingIds.containsAll(its.sightingIds)
        return when (pattern.kind) {
            KavuaKind.HAFLAGAH -> {
                when (its.kind) {
                    KavuaKind.DAY_OF_WEEK -> {
                        setSlot in other.hits &&
                            if (pattern.inOnahs) fromItsPeriods else weeksApart(pattern.value) == its.value
                    }

                    KavuaKind.SIRUG -> {
                        setSlot in other.hits && fromItsPeriods && its.lechumra
                    }

                    KavuaKind.DILUG_YOM_HACHODESH -> {
                        fromItsPeriods
                    }

                    else -> {
                        false
                    }
                }
            }

            KavuaKind.YOM_HACHODESH -> {
                its.kind == KavuaKind.SIRUG && pattern.value == its.value
            }

            else -> {
                false
            }
        }
    }

    /** Whether both go by one rule, a step from wherever it began; but for a fixed interval or date, not yet on one day. */
    private fun KavuaPattern.hasTheRuleOf(other: KavuaPattern): Boolean =
        kind == other.kind && step == other.step && (kind.steps || value == other.value) &&
            (onah == other.onah || kind == KavuaKind.EQUAL_ONAHS)

    /**
     * Its onahs that pass set it aside. One period on it brings a simple one back (Code of Jewish Family Purity, p. 81),
     * unless one of [later], a vest of its own beside [earlier], was set in full since (its Appendix B, example 3).
     */
    private fun follow(
        k: SetKavua,
        kavuaSources: List<Source>,
        earlier: List<SetKavua>,
        later: List<Pair<KavuaPattern, List<Source>>>,
    ) {
        val p = k.pattern
        val start = kavuaSources.indexOfFirst { it.slot == k.setSlot }
        var misses = 0
        var changes = 0
        // The sources that began a period: one that bled again is one change at most.
        val periods = kavuaSources.distinctBy { it.flow.period }
        // Of a sirug, how many periods came between two of the dates that set it, and how many since the last one due.
        val between = if (p.kind == KavuaKind.SIRUG) p.periodsBetween(kavuaSources, periods) else 0
        var sinceDue = 0

        fun comesBack(at: OnahSlot): Boolean =
            p.kind.simple &&
                later.none { (other, theirs) ->
                    theirs.last().slot <= at && !other.lechumra && !other.hasTheRuleOf(p) &&
                        areItsOwn(theirs, other, earlier + k)
                }

        /**
         * Counts one miss of its onah, or of both [onahs] of one Rosh Chodesh, and with enough sets it aside after them.
         * By the settings, a pass in a pregnancy does not count, nor one with no bedikah in it, noted for her to say.
         */
        fun miss(onahs: List<OnahSlot>) {
            // A pass she may have seen on, unchecked, starts the count of passes again, the stricter side.
            val unchecked = onahs.filterNot(::checked)
            if (unchecked.isNotEmpty()) {
                unchecked.forEach(k::passedUnchecked)
                misses = 0
                return
            }
            if (!onahs.all(record::missCountsOn) || ++misses < fixed.uprootingMisses) return
            k.setAside(onahs.last().plusOnahs(1))
        }

        /**
         * Counts the period begun at [slot] as one off it, unless only [between] two on it; whether, by the setting, enough
         * ended it. They need no bedikah, which is for a pass with no period (Am Mordechai 24, pp. 126 and 129).
         */
        fun change(slot: OnahSlot): Boolean {
            if (ves.kavuaAfterChanges == KavuaAfterChanges.COMES_BACK || ++sinceDue <= between) return false
            sinceDue = 0
            if (++changes < fixed.uprootingMisses) return false
            k.endForGood(slot)
            return true
        }

        /**
         * Sets a fixed interval aside once enough of them passed from [s], the first on [due], with nothing seen (SA
         * 189:15). By that setting only the first onah is kept, so only it needs a bedikah (Peiros HaIlan 189:15).
         */
        fun passWithNoPeriod(
            s: Source,
            due: OnahSlot,
        ) {
            if (ves.kavuaWithNoPeriod != KavuaWithNoPeriod.UPROOTED_AFTER_THREE_INTERVALS || p.kind.steps) return
            if (k.uprootedAt != null || !checked(due)) return
            val end = k.endOf(due, times = fixed.uprootingMisses)
            if (record.nothingSeenAfter(s, through = end)) k.setAside(end.plusOnahs(1))
        }

        /** Each of its onahs [due] after [s] passed with no period on it. */
        fun pass(
            s: Source,
            due: List<OnahSlot>,
        ) {
            due.forEach { if (k.uprootedAt == null) miss(listOf(it)) }
            due.firstOrNull()?.let { passWithNoPeriod(s, it) }
        }

        fun hit(slot: OnahSlot) {
            k.hit(slot)
            misses = 0
            changes = 0
            sinceDue = 0
        }
        when {
            p.kind.byInterval -> {
                // The interval expected next: fixed, or stepping each time its onah came, also with no period on it; one
                // sooner leaves it (TK 24:92 to 93).
                var expected = p.value + p.step * (p.sightingIds.size - 1)
                var last = kavuaSources[start]

                /**
                 * Expects it after the period on [slot]; whether a step down left any interval, or it is over. In days, 1
                 * is the day of the period itself; in onahs, the first after its hefsek.
                 */
                fun goesOnAfter(slot: OnahSlot): Boolean {
                    val isLeft = expected > if (flows.inOnahs) 0 else 1
                    if (isLeft) k.expect(slot, expected) else k.endForGood(slot.plusOnahs(1))
                    return isLeft
                }

                /** Its onahs due after [s]: the next, and those counted on from it until she sees again. */
                fun dueAfter(s: Source): List<OnahSlot> {
                    val end = record.kavuaEnd(p, s)
                    return k.onahsAfter(s, expected).filterIndexed { i, due -> i == 0 || end == null || due <= end }
                }
                if (!goesOnAfter(k.setSlot)) return
                for (j in start + 1 until kavuaSources.size) {
                    val s = kavuaSources[j]
                    if (k.waitsAt(s.slot)) continue
                    val previous = kavuaSources.previousOf(j)
                    val due = previous?.let(::dueAfter).orEmpty()
                    // A period before its onah, even on its day, never reached it (p. 82), and from one that came while
                    // it waited none passes, though one that comes on it is on it (DT p. 81).
                    val passed = due.filter { it < s.slot && previous != null && !k.waitsAt(previous.slot) }
                    previous?.let { pass(it, passed) }
                    // After the months after a birth, one miss from the first period after them ends it (DT p. 94).
                    if (k.waitedBetween(last.slot, s.slot)) misses = fixed.uprootingMisses - 1
                    // One set aside comes back only from a period, not from a day counted on with none.
                    val keeps = s.slot in due && (k.uprootedAt == null || (s.slot == due.first() && comesBack(s.slot)))
                    // By its whole cycle, though the period before it bled again since. Where that is not known, as for
                    // the first after a pause or a wait, it is not off it.
                    val onIt =
                        kavuaSources
                            .onsetBefore(j)
                            ?.takeUnless { k.waitsAt(it.slot) }
                            ?.let { k.after(it, expected) }
                            ?.let { s.slot == it }
                    when {
                        keeps -> {
                            hit(s.slot)
                        }

                        // On it, it ends the count of changes, though not from the last bleeding, as a miss goes.
                        onIt == true -> {
                            changes = 0
                        }

                        onIt == false && change(s.slot) -> {
                            return
                        }
                    }
                    if (k.uprootedAt != null) continue
                    if (passed.isNotEmpty() || s.slot in due) expected += p.step
                    if (!goesOnAfter(s.slot)) return
                    last = s
                }
                // Its next onahs, passed with no period entered: with no bedikah in one, by the setting in doubt now;
                // else, once it is the last miss to go, it sets it aside.
                pass(last, dueAfter(last).takeWhile { !k.pausedAt(it) })
            }

            else -> {
                var slot = k.setSlot
                // Far past the last period entered, or the end of the months after a birth ([Pause.datesFrom]).
                val horizon = listOfNotNull(record.known, record.pauses.lastOrNull()?.datesFrom).max().dayDate
                repeat(MAX_REPEATS) {
                    val prev = slot
                    if (p.kind == KavuaKind.DILUG_YOM_HACHODESH) {
                        when (ves.stepPastTheMonth) {
                            StepPastTheMonth.ENDS -> {
                                if (months.stepsToTheEnd(prev.dayDate, p.step)) return k.endForGood(prev.plusOnahs(1))
                            }

                            StepPastTheMonth.LECHUMRA -> {
                                if (months.stepsOutOfTheMonth(prev.dayDate, p.step)) k.keepLechumra(prev.plusOnahs(1))
                            }
                        }
                    }
                    val due = nextExpected(p, slot.dayDate)?.map { OnahSlot(it, p.onah) } ?: return
                    slot = due.last()
                    val on = due.firstOrNull { d -> kavuaSources.any { it.slot == d } }
                    for (s in periods) {
                        if (s.slot > prev && s.slot < slot && s.slot !in due && !k.waitsAt(s.slot) &&
                            change(s.slot)
                        ) {
                            return
                        }
                    }
                    when {
                        k.uprootedAt != null -> {
                            // Nothing after the last entry can bring it back.
                            if (due.first() > record.known) return
                            if (on != null && comesBack(on)) hit(on) else return@repeat
                        }

                        // Nothing on it counts while it waits for the months after a birth to end (DT p. 94).
                        k.waitsAt(slot) -> {
                            sinceDue = 0
                        }

                        on != null -> {
                            hit(on)
                        }

                        // Not tested while vestos are stopped (SA 189:34), nor while she was still niddah from a
                        // period that came early, when such a date is carried (p. 91).
                        due.any(k::datesPausedAt) -> {
                            sinceDue = 0
                        }

                        due.any { flows.duringLaterFlow(it, after = k.setSlot) } -> {}

                        // She keeps the onah of the miss that sets it aside: at once on its first date after the
                        // months after a birth (DT p. 94).
                        else -> {
                            if (k.waitsAt(prev)) misses = fixed.uprootingMisses - 1
                            miss(due)
                        }
                    }
                    // Seen on the first of the two days of Rosh Chodesh, she has no other that month.
                    due.filter { on == null || it <= on }.forEach(k::repeatOn)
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
        // Each bedikah in the onah as kept where it was recorded.
        return bedikahEntries.any { b -> windows.of(onah, b.place).let { w -> b.at in w.start..<w.end } }
    }

    /**
     * The next date a calendar pattern expects after [date], the last one it expected or the one that set it; of Rosh
     * Chodesh, both its days where it has two.
     */
    private fun nextExpected(
        p: KavuaPattern,
        date: LocalDate,
    ): List<LocalDate>? =
        when (p.kind) {
            KavuaKind.YOM_HACHODESH -> {
                listOf(months.nextMonthDate(date))
            }

            KavuaKind.ROSH_CHODESH -> {
                months.nextRoshChodesh(date)
            }

            KavuaKind.SIRUG -> {
                listOf(months.monthDates(date).elementAt(p.step))
            }

            KavuaKind.DAY_OF_WEEK -> {
                listOf(date.plus(p.value, DateTimeUnit.WEEK))
            }

            KavuaKind.DILUG_YOM_HACHODESH -> {
                listOf(months.stepped(date, p.step))
            }

            KavuaKind.HAFLAGAH, KavuaKind.EQUAL_ONAHS, KavuaKind.DILUG_HAFLAGAH -> {
                null
            }
        }

    private companion object {
        /** The most dates a kavua of the calendar is followed for, a bound should [REPEAT_AHEAD_DAYS] not end it. */
        const val MAX_REPEATS = 400

        /** How far past the last period entered, or the months after a birth, a kavua of the calendar is followed. */
        const val REPEAT_AHEAD_DAYS = 800
    }
}
