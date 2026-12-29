package app.fortyseah.engine.calculator

import app.fortyseah.engine.rules.EqualOnahs
import app.fortyseah.engine.rules.FindingsSetAVest
import app.fortyseah.engine.rules.FixedRules
import app.fortyseah.engine.rules.KavuaKind
import app.fortyseah.engine.rules.KavuaPastShortMonth
import app.fortyseah.engine.rules.KavuaPattern
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.RoshChodeshVest
import app.fortyseah.engine.rules.StepPastTheMonth
import app.fortyseah.engine.rules.VestosRules
import app.fortyseah.zmanim.HalachicClock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate

/** Finds the patterns in a run of periods that are a vest kavua, in full or only lechumra. */
internal class KavuaPatterns(
    private val ves: VestosRules,
    private val fixed: FixedRules,
    private val clock: HalachicClock,
    private val flows: Flows,
    private val months: MonthDates,
) {
    /** Every pattern in [ks], each with the sources that set it, oldest first. */
    fun find(ks: List<Source>): List<Pair<KavuaPattern, List<Source>>> {
        val found = LinkedHashMap<KavuaPattern, List<Source>>()

        fun record(
            kind: KavuaKind,
            value: Int,
            step: Int,
            set: List<Source>,
            lechumraBy: RavQuestion? = null,
            fromDoubt: Boolean = false,
        ) {
            val onah = set.last().slot.onah
            val why = set.firstNotNullOfOrNull { it.lechumraBy } ?: lechumraBy ?: pastAShortMonth(kind, set)
            val ids = set.map { it.id }
            val fromFindings = set.any { it.fromFindings }
            val p =
                KavuaPattern(
                    kind,
                    onah,
                    value,
                    step,
                    ids,
                    flows.inOnahs && kind.byInterval,
                    why,
                    fromDoubt,
                    fromFindings,
                    bedikahAlone = fromFindings && ves.findingsSetAVest == FindingsSetAVest.BEDIKAH_THAT_DAY,
                )
            if (p !in found) found[p] = set
        }

        /**
         * Records [run], from its first [least] periods on: [inFull] at once, or only lechumra until one more. With one
         * more it is told too, as the first may be on a vest kavua she had, and no part of this one.
         */
        fun recordFrom(
            least: Int,
            run: List<Source>,
            kind: KavuaKind,
            value: Int,
            step: Int = 0,
            inFull: Boolean = false,
            lechumraBy: RavQuestion? = null,
        ) {
            if (run.size < least) return
            record(kind, value, step, run.take(least), lechumraBy.takeUnless { inFull }, fromDoubt = !inFull)
            if (run.size > least) record(kind, value, step, run.take(least + 1))
        }
        val m = fixed.kavuaTimes

        // Each period of a kavua in days, the first one too, in the same onah (Code of Jewish Family Purity, pp. 67, 80).
        fun linked(j: Int) = ks[j].slot.onah == ks[j - 1].slot.onah

        // Fixed interval, and one of days alone, for a whole number of weeks; dilug of the interval.
        val intervals = Run()
        val onahs = Run()
        val days = Run()
        var dilugStart = 0
        var dilugLength = 0
        var dilugFirst = 0
        var dilugStep = 0
        var lastInterval = 0
        for (j in 1 until ks.size) {
            val n = flows.intervalAt(ks, j)
            // Counted in onahs, their number alone has to be the same (SAH 189 s.k. 36; TK 24:47).
            intervals.add(j, n.takeIf { flows.inOnahs || linked(j) })
            if (intervals.length >= m) record(KavuaKind.HAFLAGAH, intervals.value, 0, intervals.first(m, ks))
            // Equal in onahs and not in days, by day and by night in turn (SSH 189:13 n. א, p. קיט).
            if (ves.equalOnahs == EqualOnahs.LECHUMRA) {
                onahs.add(
                    j,
                    ks
                        .previousOf(j)
                        ?.slot
                        ?.onahNumberOn(ks[j].slot)
                        .takeUnless { linked(j) },
                )
                if (onahs.length >= m) record(KavuaKind.EQUAL_ONAHS, onahs.value, 0, onahs.first(m, ks))
            }
            // A weekday vest: from four periods; by the setting from three, in full or lechumra until the fourth.
            days.add(j, ks.daysAt(j).takeIf { linked(j) })
            weeksApart(days.value)?.let { weeks ->
                recordFrom(
                    (ves.weekdayVest.intervals ?: m) + 1,
                    days.first(days.length, ks),
                    KavuaKind.DAY_OF_WEEK,
                    weeks,
                    inFull = ves.weekdayVest.inFull,
                    lechumraBy = RavQuestion.WEEKDAY_VEST,
                )
            }
            if (n == null) {
                dilugLength = 0
                continue
            }

            if (dilugLength >= 1 && linked(j)) {
                val diff = n - lastInterval
                when {
                    dilugLength >= TERMS_OF_A_STEP && diff == dilugStep -> {
                        dilugLength++
                    }

                    diff != 0 -> {
                        dilugLength = TERMS_OF_A_STEP
                        dilugStart = j - dilugLength
                        dilugFirst = lastInterval
                        dilugStep = diff
                    }

                    else -> {
                        dilugStart = j - 1
                        dilugFirst = n
                        dilugLength = 1
                    }
                }
            } else if (linked(j)) {
                dilugStart = j - 1
                dilugFirst = n
                dilugLength = 1
            } else {
                dilugLength = 0
            }
            lastInterval = n
            // Three intervals, the first of which steps from none, set it lechumra, and a fourth in full (SSH 189:5:1; BB
            // 29:1 n. ד; TK 24:86 to 87).
            if (dilugLength >= TERMS_OF_A_STEP) {
                recordFrom(m + 1, ks.subList(dilugStart, j + 1), KavuaKind.DILUG_HAFLAGAH, dilugFirst, dilugStep)
            }
        }

        val byDay = ks.groupBy { it.slot.dayDate }

        /** The period on [date], in the onah and segment of [like]. */
        fun periodOn(
            date: LocalDate,
            like: Source,
        ): Source? = byDay[date]?.firstOrNull { it.slot.onah == like.slot.onah && it.segment == like.segment }

        fun dayOfMonth(s: Source): Int = clock.hebrewDate(s.slot.dayDate).dayOfMonth

        /** Each chain of periods that [next] makes, from its first. */
        fun chains(next: (Source) -> Source?): List<Sequence<Source>> {
            val following = ks.associateWith(next)
            return (ks - following.values.toSet()).map { first -> generateSequence(first) { following[it] } }
        }

        /** The first [m] in a row of each chain that [fits]. */
        fun List<Sequence<Source>>.firstRuns(fits: (List<Source>) -> Boolean = { true }): List<List<Source>> =
            mapNotNull { it.windowed(m).firstOrNull(fits) }

        // Day of the month: a period on another day between changes nothing (Code of Jewish Family Purity, pp. 71 and 82).
        chains { s -> sameDate(s.slot.dayDate)?.let { periodOn(it, like = s) } }
            .firstRuns()
            .forEach { record(KavuaKind.YOM_HACHODESH, dayOfMonth(it.first()), 0, it) }
        // Rosh Chodesh, not one date: on the 30th in one month and on the 1st in another (SSH 189:6:4; DTH 7:39).
        if (ves.roshChodeshVest != RoshChodeshVest.NOT_KEPT) {
            fun fits(set: List<Source>): Boolean {
                val days = set.map(::dayOfMonth)
                return days.distinct().size > 1 &&
                    (ves.roshChodeshVest == RoshChodeshVest.EITHER_DAY || (days.first() == 1 && days.last() == 1))
            }
            chains { s -> months.nextRoshChodesh(s.slot.dayDate)?.firstNotNullOfOrNull { periodOn(it, like = s) } }
                .firstRuns(::fits)
                .forEach { record(KavuaKind.ROSH_CHODESH, 0, 0, it) }
        }
        // Sirug: the same day every few months, with no period on it in the months between; by the setting from three, in
        // full or lechumra until the fourth.
        chains { s ->
            val dates = generateSequence(s.slot.dayDate, ::sameDate).drop(1).take(fixed.sirugMonths).toList()
            dates
                .getOrNull(fixed.sirugMonths - 1)
                ?.let { periodOn(it, like = s) }
                ?.takeIf { dates.dropLast(1).none { it in byDay } }
        }.map { it.toList() }.forEach {
            recordFrom(
                m,
                it,
                KavuaKind.SIRUG,
                dayOfMonth(it.first()),
                fixed.sirugMonths,
                inFull = ves.sirugVest.inFull,
            )
        }

        // Day of the month that steps, in consecutive months: from where the run began, and from where it last went past the
        // end of a month.
        var stepStart = 0
        var sinceMonthsEnd = 0
        var step = 0
        for (j in 1 until ks.size) {
            val prev = ks[j - 1].slot.dayDate
            val here = ks[j].slot.dayDate
            val isLinked = linked(j) && ks[j - 1].segment == ks[j].segment
            val diff = if (isLinked) months.stepBetween(prev, here) else null
            val goesOn =
                isLinked && step != 0 && here == months.stepped(prev, step) &&
                    !(ves.stepPastTheMonth == StepPastTheMonth.ENDS && months.stepsToTheEnd(prev, step))
            when {
                goesOn -> {
                    if (diff == null) sinceMonthsEnd = j
                }

                diff != null && diff != 0 -> {
                    stepStart = j - 1
                    sinceMonthsEnd = j - 1
                    step = diff
                }

                else -> {
                    stepStart = j
                    sinceMonthsEnd = j
                    step = 0
                }
            }
            // Three set it lechumra, though the first steps from none, and a fourth in full (SA 189:7; Shach 18 to 19).
            val run = ks.subList(sinceMonthsEnd, j + 1)
            recordFrom(m, run, KavuaKind.DILUG_YOM_HACHODESH, dayOfMonth(run.first()), step)
            // Three that went past the end of a month between them set it no more than lechumra (BB 29 n. יג); with one
            // more it is told too, as in recordFrom.
            val whole = ks.subList(stepStart, j + 1)
            if (whole.size in m..m + 1 && run.size < m) {
                record(KavuaKind.DILUG_YOM_HACHODESH, dayOfMonth(whole.first()), step, whole, fromDoubt = true)
            }
        }
        return found.toList()
    }

    /** The same day in the next month that has it, or by the setting in the very next alone (ADR 0076). */
    private fun sameDate(date: LocalDate): LocalDate? =
        when (ves.kavuaPastShortMonth) {
            KavuaPastShortMonth.MONTHS_IN_A_ROW -> months.dateNextMonth(date)
            KavuaPastShortMonth.LECHUMRA, KavuaPastShortMonth.FULL -> months.nextMonthDate(date)
        }

    /** A vest of one date that [set] made past a month without that date is kept only lechumra, by the setting. */
    private fun pastAShortMonth(
        kind: KavuaKind,
        set: List<Source>,
    ): RavQuestion? =
        RavQuestion.THIRTIETH_PAST_A_SHORT_MONTH.takeIf {
            ves.kavuaPastShortMonth == KavuaPastShortMonth.LECHUMRA &&
                (kind == KavuaKind.YOM_HACHODESH || kind == KavuaKind.SIRUG) &&
                months
                    .sameDayInMonthsAfter(set.first().slot.dayDate)
                    .takeWhile { it != set.last().slot.dayDate }
                    .any { it == null }
        }

    /** A run of equal intervals between periods. */
    private class Run {
        var value = 0
            private set
        var length = 0
            private set
        private var start = 0

        /** Adds the interval before the [j]th period; null, one unknown or that cannot be in such a run, ends it. */
        fun add(
            j: Int,
            interval: Int?,
        ) {
            when {
                interval == null -> {
                    length = 0
                }

                length > 0 && interval == value -> {
                    length++
                }

                else -> {
                    start = j - 1
                    value = interval
                    length = 1
                }
            }
        }

        /** The periods of [ks] around its first [times] intervals. */
        fun first(
            times: Int,
            ks: List<Source>,
        ): List<Source> = ks.subList(start, start + times + 1)
    }

    private companion object {
        /** Two terms in a row, intervals or dates, show a step: the second less the first. */
        const val TERMS_OF_A_STEP = 2
    }
}

/** The whole weeks between two periods [interval] days apart, both days counted (p. 65); null when not whole. */
internal fun weeksApart(interval: Int): Int? =
    (interval - 1).takeIf { it > 0 && it % DateTimeUnit.WEEK.days == 0 }?.div(DateTimeUnit.WEEK.days)
