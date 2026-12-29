package app.fortyseah.engine.calculator

import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.FixedRules
import app.fortyseah.engine.rules.Flag
import app.fortyseah.engine.rules.KavuaAfterChanges
import app.fortyseah.engine.rules.KavuaKind
import app.fortyseah.engine.rules.KavuaPattern
import app.fortyseah.engine.rules.KavuaUprooting
import app.fortyseah.engine.rules.OnahSlot
import app.fortyseah.engine.rules.RavQuestion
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
    /** Every vest kavua that was set, oldest first: each pattern found, by itself (ADR 0152). */
    fun find(): List<SetKavua> {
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
            val k = SetKavua(pattern, sources, record.pauses, flows)
            val over =
                when {
                    // Kept only lechumra, an interval from findings is followed by findings alone; in full, by periods too.
                    pattern.fromFindings && pattern.lechumra && pattern.kind.byInterval -> record.findings

                    pattern.fromFindings -> (record.findings + record.kavuaAfterFindings).sortedBy { it.slot }

                    k.withinBirthMonths -> withBirthMonths

                    else -> kavuaSources
                }
            follow(k, over, later = patterns.filter { (_, theirs) -> theirs.last().slot > k.setSlot })
            // A kavua set in the months after a birth holds only within them (DT p. 94).
            for (p in record.pauses) {
                val end = p.kavuaUntil ?: continue
                if (k.setSlot >= p.from && k.setSlot < end && k.inEffectAt(end)) k.setAside(end)
            }
            // The same vest kavua already in effect (a broken run that started again) is not set twice; one kept only
            // lechumra gives way to it once it is kavua in full.
            val inEffect = set.filter { it.inEffectAt(k.setSlot) }
            val twins = inEffect.filter { it.pattern.sameVesesAs(pattern) }
            if (twins.any { !it.pattern.lechumra || pattern.lechumra }) continue
            twins.forEach { it.giveWay(k.setSlot) }
            inEffect.filter { k.takesIn(it) }.forEach { it.giveWay(k.setSlot, by = k) }
            set += k
            pattern.lechumraBy?.let { flags += Flag.ask(it, k.setAt) }
            // Once changes ended it, no pass is left to ask of.
            if (!k.isGone) {
                for (onah in k.unchecked) {
                    flags += Flag.ask(RavQuestion.UPROOTING_WITHOUT_BEDIKAH, windows.of(onah).end)
                }
            }
        }
        return set
    }

    /**
     * Whether [sources] are enough for [pattern] without those of a vest kavua in full among [earlier]: one on such a day
     * is no first of them (Shach 189:18, 24, 26; TK 24:77, 24:81, 24:89), and on an interval none of them (TK 24:78).
     */
    private fun areItsOwn(
        sources: List<Source>,
        pattern: KavuaPattern,
        earlier: List<SetKavua>,
    ): Boolean =
        pattern.kind.simple ||
            sources.withIndex().count { (i, source) ->
                earlier.none { k ->
                    !k.pattern.lechumra && (i == 0 || k.pattern.kind == KavuaKind.HAFLAGAH) && source in k
                }
            } >= fixed.kavuaTimes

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

    private fun KavuaPattern.sameVesesAs(other: KavuaPattern): Boolean =
        kind == other.kind && value == other.value && step == other.step &&
            (onah == other.onah || kind == KavuaKind.EQUAL_ONAHS) &&
            // Steps go on from their first period, so those from another one fall on other days.
            (!kind.steps || sightingIds.first() == other.sightingIds.first())

    /**
     * Its onahs that pass set it aside, and one period on it brings a fixed interval or date back (Code of Jewish Family
     * Purity, pp. 74-75, 81), unless another, of the patterns set [later], was set since (its Appendix B, example 3).
     */
    private fun follow(
        k: SetKavua,
        kavuaSources: List<Source>,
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
                    theirs.last().slot <= at && !other.lechumra && !other.sameVesesAs(p) &&
                        areItsOwn(theirs, other, listOf(k))
                }

        /**
         * Counts one miss of its onah, or of both [onahs] of one Rosh Chodesh, and with enough sets it aside after them.
         * By the setting, a pass with no bedikah during it does not count, and is noted for her to say.
         */
        fun miss(onahs: List<OnahSlot>) {
            // A pass she may have seen on, unchecked, starts the count of passes again, the stricter side.
            val unchecked = onahs.filterNot(::checked)
            if (unchecked.isNotEmpty()) {
                unchecked.forEach(k::passedUnchecked)
                misses = 0
                return
            }
            if (++misses < fixed.uprootingMisses) return
            k.setAside(onahs.last().plusOnahs(1))
            misses = 0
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

        fun hit(slot: OnahSlot) {
            k.hit(slot)
            misses = 0
            changes = 0
            sinceDue = 0
        }
        when {
            p.kind.byInterval -> {
                // The interval expected next: fixed, or growing by the step with each match.
                var expected = p.value + p.step * (p.sightingIds.size - 1)
                var last = kavuaSources[start]
                k.expect(k.setSlot, expected)
                for (j in start + 1 until kavuaSources.size) {
                    val s = kavuaSources[j]
                    if (k.waitsAt(s.slot)) continue
                    val previous = kavuaSources.previousOf(j)
                    val due = previous?.let { k.after(it, expected) }
                    val keeps = s.slot == due && (k.uprootedAt == null || comesBack(s.slot))
                    // By its whole cycle, though the period before it bled again since. Where that is not known, as for
                    // the first after a pause, it is neither on it nor off it.
                    val onIt = kavuaSources.onsetBefore(j)?.let { k.after(it, expected) }?.let { s.slot == it }
                    // Missed when its onah passed. A period before that, even on its day, never reached it (p. 82).
                    if (k.uprootedAt == null && due != null && s.slot > due) miss(listOf(due))
                    when {
                        keeps -> {
                            hit(s.slot)
                            if (p.kind == KavuaKind.DILUG_HAFLAGAH) expected += p.step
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
                // Far past the last period entered, or the end of the months after a birth ([Pause.datesFrom]).
                val horizon = listOfNotNull(record.known, record.pauses.lastOrNull()?.datesFrom).max().dayDate
                repeat(MAX_REPEATS) {
                    val prev = slot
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
        // Each bedikah in the onah as kept where it was recorded (ADR 0082).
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

            // A stepping date carries on past the end of the month into the next.
            KavuaKind.DILUG_YOM_HACHODESH -> {
                months.dilugMonthDate(date)?.let { listOf(it.plusDays(p.step)) }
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
