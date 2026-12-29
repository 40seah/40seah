package app.fortyseah.engine.calculator

import app.fortyseah.engine.rules.EqualOnahs
import app.fortyseah.engine.rules.FindingsSetAVest
import app.fortyseah.engine.rules.FixedRules
import app.fortyseah.engine.rules.KavuaKind
import app.fortyseah.engine.rules.KavuaPastShortMonth
import app.fortyseah.engine.rules.KavuaPattern
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.RoshChodeshVest
import app.fortyseah.engine.rules.VestosRules
import app.fortyseah.zmanim.HalachicClock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate

/** Finds the patterns in a run of periods that could be a vest kavua. */
internal class KavuaPatterns(
    private val ves: VestosRules,
    private val fixed: FixedRules,
    private val clock: HalachicClock,
    private val flows: Flows,
    private val months: MonthDates,
) {
    /** Every pattern in [ks], each with the source that completed it. */
    fun find(ks: List<Source>): List<Pair<KavuaPattern, Source>> {
        val found = LinkedHashMap<String, Pair<KavuaPattern, Source>>()

        fun record(
            kind: KavuaKind,
            value: Int,
            step: Int,
            set: List<Source>,
            lechumraBy: RavQuestion? = null,
        ) {
            val onah = set.last().slot.onah
            val why = set.firstNotNullOfOrNull { it.lechumraBy } ?: lechumraBy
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
                    fromFindings,
                    bedikahAlone = fromFindings && ves.findingsSetAVest == FindingsSetAVest.BEDIKAH_THAT_DAY,
                )
            if (p.key !in found) found[p.key] = p to set.last()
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
            val weekdays = ves.weekdayVest.intervals ?: m
            days.add(j, ks.daysAt(j).takeIf { linked(j) })
            weeksApart(days.value)?.let { weeks ->
                fun weekday(
                    times: Int,
                    lechumraBy: RavQuestion? = null,
                ) = record(KavuaKind.DAY_OF_WEEK, weeks, 0, days.first(times, ks), lechumraBy)
                if (days.length >= weekdays && weekdays < m) {
                    weekday(weekdays, RavQuestion.WEEKDAY_VEST.takeUnless { ves.weekdayVest.inFull })
                }
                if (days.length >= m) weekday(m)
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
            if (dilugLength >= m && dilugStep != 0) {
                record(
                    KavuaKind.DILUG_HAFLAGAH,
                    dilugFirst,
                    dilugStep,
                    ks.subList(dilugStart, dilugStart + m + 1),
                )
            }
        }

        val byDay = ks.groupBy { it.slot.dayDate }

        /** The period on [date], in the onah and segment of [like]. */
        fun periodOn(
            date: LocalDate,
            like: Source,
        ): Source? = byDay[date]?.firstOrNull { it.slot.onah == like.slot.onah && it.segment == like.segment }

        fun dayOfMonth(s: Source): Int = clock.hebrewDate(s.slot.dayDate).dayOfMonth

        /** Of each chain of periods that [next] makes, the first [m] in a row that [fit]. */
        fun chains(
            fit: (List<Source>) -> Boolean = { true },
            next: (Source) -> Source?,
        ): List<List<Source>> {
            val following = ks.associateWith(next)
            return (ks - following.values.toSet()).mapNotNull { first ->
                generateSequence(first) { following[it] }.windowed(m).firstOrNull(fit)
            }
        }

        // Past a month that has no such day, kept only lechumra by the setting.
        fun pastAShortMonth(chain: List<Source>) =
            RavQuestion.THIRTIETH_PAST_A_SHORT_MONTH.takeIf {
                ves.kavuaPastShortMonth == KavuaPastShortMonth.LECHUMRA &&
                    chain.dropLast(1).any { months.dateNextMonth(it.slot.dayDate) == null }
            }

        // Day of the month: the same day in each next month that has it, or by the setting in the very next alone; a
        // period on another day between changes nothing (Code of Jewish Family Purity, pp. 71 and 82; ADR 0076).
        chains { s ->
            val next =
                when (ves.kavuaPastShortMonth) {
                    KavuaPastShortMonth.MONTHS_IN_A_ROW -> months.dateNextMonth(s.slot.dayDate)
                    KavuaPastShortMonth.LECHUMRA, KavuaPastShortMonth.FULL -> months.nextMonthDate(s.slot.dayDate)
                }
            next?.let { periodOn(it, like = s) }
        }.forEach { record(KavuaKind.YOM_HACHODESH, dayOfMonth(it.first()), 0, it, pastAShortMonth(it)) }
        // Rosh Chodesh, not one date: on the 30th in one month and on the 1st in another (SSH 189:6:4; DTH 7:39).
        if (ves.roshChodeshVest != RoshChodeshVest.NOT_KEPT) {
            fun fits(set: List<Source>): Boolean {
                val days = set.map(::dayOfMonth)
                return days.distinct().size > 1 &&
                    (ves.roshChodeshVest == RoshChodeshVest.EITHER_DAY || (days.first() == 1 && days.last() == 1))
            }
            chains(::fits) { s ->
                months.nextRoshChodesh(s.slot.dayDate)?.firstNotNullOfOrNull { periodOn(it, like = s) }
            }.forEach { record(KavuaKind.ROSH_CHODESH, 0, 0, it) }
        }
        // Sirug: the same day every few months, with no period on it in the months between.
        chains { s ->
            val dates =
                months
                    .monthDates(s.slot.dayDate)
                    .drop(1)
                    .take(fixed.sirugMonths)
                    .toList()
            periodOn(dates.last(), like = s)?.takeIf { dates.dropLast(1).none { it in byDay } }
        }.forEach { record(KavuaKind.SIRUG, dayOfMonth(it.first()), fixed.sirugMonths, it) }

        // Day of the month that steps, in consecutive months.
        var stepRun = 0
        var stepStart = 0
        var step = 0
        for (j in ks.indices) {
            val day = dayOfMonth(ks[j])
            val prev = ks.getOrNull(j - 1)?.takeIf { it.segment == ks[j].segment }
            val prevDay = prev?.let(::dayOfMonth)
            val sameDayNext = prev?.let { months.dilugMonthDate(it.slot.dayDate) }
            val nextMonth = sameDayNext?.let { clock.hebrewDate(it) }
            val here = clock.hebrewDate(ks[j].slot.dayDate)
            val inNextMonth = nextMonth != null && here.month == nextMonth.month && here.year == nextMonth.year
            val link = prev != null && linked(j)
            val diff = if (prevDay != null) day - prevDay else 0
            when {
                link && inNextMonth && diff != 0 && stepRun >= TERMS_OF_A_STEP && diff == step -> {
                    stepRun++
                }

                link && inNextMonth && diff != 0 -> {
                    stepStart = j - 1
                    step = diff
                    stepRun = TERMS_OF_A_STEP
                }

                else -> {
                    stepStart = j
                    stepRun = 1
                }
            }
            if (stepRun >= m) {
                val set = ks.subList(stepStart, stepStart + m)
                record(KavuaKind.DILUG_YOM_HACHODESH, dayOfMonth(set.first()), step, set)
            }
        }

        // Dates that step only because the interval is fixed are that haflagah, not a dilug of the date.
        val haflagahs = found.values.filter { it.first.kind == KavuaKind.HAFLAGAH }.map { it.first.sightingIds }
        return found.values.filterNot { (p, _) ->
            p.kind == KavuaKind.DILUG_YOM_HACHODESH && haflagahs.any { it.containsAll(p.sightingIds) }
        }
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
