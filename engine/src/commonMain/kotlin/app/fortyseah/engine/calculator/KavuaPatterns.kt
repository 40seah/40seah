package app.fortyseah.engine.calculator

import app.fortyseah.engine.rules.FixedRules
import app.fortyseah.engine.rules.Flag
import app.fortyseah.engine.rules.FlagKind
import app.fortyseah.engine.rules.KavuaKind
import app.fortyseah.engine.rules.KavuaPastShortMonth
import app.fortyseah.engine.rules.KavuaPattern
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.VestosRules
import app.fortyseah.zmanim.HalachicClock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate

/** Finds the patterns in a run of periods that could be a vest kavua. */
internal class KavuaPatterns(
    private val ves: VestosRules,
    private val fixed: FixedRules,
    private val clock: HalachicClock,
    private val flags: MutableSet<Flag>,
    private val flows: Flows,
    private val months: MonthDates,
) {
    /**
     * Every pattern in [ks], each with the source that completed it; with [notify], the notices they raise too, which
     * only the periods' own may.
     */
    fun find(
        ks: List<Source>,
        notify: Boolean = false,
    ): List<Pair<KavuaPattern, Source>> {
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
            val p =
                KavuaPattern(
                    kind,
                    onah,
                    value,
                    step,
                    ids,
                    flows.inOnahs && kind.byInterval,
                    why,
                    set.any { it.fromFindings },
                )
            if (p.key !in found) found[p.key] = p to set.last()
        }
        val m = fixed.kavuaTimes

        // Each period of a kavua, the first one too, in the same onah (Code of Jewish Family Purity, pp. 67 and 80).
        fun linked(j: Int) = ks[j].slot.onah == ks[j - 1].slot.onah

        // Fixed interval, and a whole number of weeks; dilug of the interval.
        var runStart = 0
        var runLength = 0
        var runValue = 0
        var dilugStart = 0
        var dilugLength = 0
        var dilugFirst = 0
        var dilugStep = 0
        var lastInterval = 0
        // The same run with the onahs left out, to flag equal intervals in mixed onahs.
        var looseLength = 0
        for (j in 1 until ks.size) {
            val n = flows.intervalAt(ks, j)
            if (n == null) {
                runLength = 0
                dilugLength = 0
                looseLength = 0
                continue
            }
            looseLength = if (looseLength > 0 && n == lastInterval) looseLength + 1 else 1
            if (runLength > 0 && n == runValue && linked(j)) {
                runLength++
            } else if (linked(j)) {
                runStart = j - 1
                runValue = n
                runLength = 1
            } else {
                runLength = 0
            }
            if (runLength >= m) record(KavuaKind.HAFLAGAH, runValue, 0, ks.subList(runStart, runStart + m + 1))
            // A weekday vest: from four periods; by the setting from three, in full or lechumra until the fourth.
            val weekdays = ves.weekdayVest.intervals ?: m
            weeksApart(runValue)?.takeIf { !flows.inOnahs }?.let { weeks ->
                fun weekday(
                    intervals: Int,
                    lechumraBy: RavQuestion? = null,
                ) = record(KavuaKind.DAY_OF_WEEK, weeks, 0, ks.subList(runStart, runStart + intervals + 1), lechumraBy)
                if (runLength >= weekdays && weekdays < m) {
                    weekday(weekdays, RavQuestion.WEEKDAY_VEST.takeUnless { ves.weekdayVest.inFull })
                }
                if (runLength >= m) weekday(m)
            }
            // Equal intervals in mixed onahs set no kavua but carry some of its stringencies: ask a rav (Code of
            // Jewish Family Purity, pp. 67 to 68 and 80).
            if (notify && looseLength == m && runLength < m) {
                flags += Flag(FlagKind.KAVUA_MIXED_ONAHS, ks[j].at, ks[j].id)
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

        /** Records [kind] from each chain that [next] makes, [m] long, from its first period only; lechumra by the chain. */
        fun chains(
            kind: KavuaKind,
            step: Int,
            lechumraBy: (List<Source>) -> RavQuestion? = { null },
            next: (Source) -> Source?,
        ) {
            val following = ks.associateWith(next)
            val continued = following.values.toSet()
            for (a in ks) {
                if (a in continued) continue
                val chain = generateSequence(a) { following[it] }.take(m).toList()
                val day = clock.hebrewDate(a.slot.dayDate).dayOfMonth
                if (chain.size == m) record(kind, day, step, chain, lechumraBy(chain))
            }
        }

        // Past a month that has no such day, kept only lechumra by the setting.
        fun pastAShortMonth(chain: List<Source>) =
            RavQuestion.THIRTIETH_PAST_A_SHORT_MONTH.takeIf {
                ves.kavuaPastShortMonth == KavuaPastShortMonth.LECHUMRA &&
                    chain.dropLast(1).any { months.dateNextMonth(it.slot.dayDate) == null }
            }

        // Day of the month: the same day in each next month that has it; a period on another day between changes
        // nothing (Code of Jewish Family Purity, pp. 71 and 82; past a month without it, ADR 0076).
        chains(
            KavuaKind.YOM_HACHODESH,
            0,
            ::pastAShortMonth,
        ) { periodOn(months.nextMonthDate(it.slot.dayDate), like = it) }
        // Sirug: the same day every few months, with no period on it in the months between.
        chains(KavuaKind.SIRUG, fixed.sirugMonths) { s ->
            val dates =
                months
                    .monthDates(s.slot.dayDate)
                    .drop(1)
                    .take(fixed.sirugMonths)
                    .toList()
            periodOn(dates.last(), like = s)?.takeIf { dates.dropLast(1).none { it in byDay } }
        }

        // Day of the month that steps, in consecutive months.
        var stepRun = 0
        var stepStart = 0
        var step = 0
        for (j in ks.indices) {
            val day = clock.hebrewDate(ks[j].slot.dayDate).dayOfMonth
            val prev = ks.getOrNull(j - 1)?.takeIf { it.segment == ks[j].segment }
            val prevDay = prev?.let { clock.hebrewDate(it.slot.dayDate).dayOfMonth }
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
                record(KavuaKind.DILUG_YOM_HACHODESH, clock.hebrewDate(set.first().slot.dayDate).dayOfMonth, step, set)
            }
        }

        // Dates that step only because the interval is fixed are that haflagah, not a dilug of the date.
        val haflagahs = found.values.filter { it.first.kind == KavuaKind.HAFLAGAH }.map { it.first.sightingIds }
        return found.values.filterNot { (p, _) ->
            p.kind == KavuaKind.DILUG_YOM_HACHODESH && haflagahs.any { it.containsAll(p.sightingIds) }
        }
    }

    private companion object {
        /** Two terms in a row, intervals or dates, show a step: the second less the first. */
        const val TERMS_OF_A_STEP = 2
    }
}

/** The whole weeks between two periods [interval] days apart, both days counted (p. 65); null when not whole. */
internal fun weeksApart(interval: Int): Int? =
    (interval - 1).takeIf { it > 0 && it % DateTimeUnit.WEEK.days == 0 }?.div(DateTimeUnit.WEEK.days)
