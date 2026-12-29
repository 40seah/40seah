package app.fortyseah.engine.calculator

import app.fortyseah.engine.rules.BesideKavua
import app.fortyseah.engine.rules.Cycle
import app.fortyseah.engine.rules.FixedRules
import app.fortyseah.engine.rules.Flag
import app.fortyseah.engine.rules.HaflagahKept
import app.fortyseah.engine.rules.Kept
import app.fortyseah.engine.rules.LongCycles
import app.fortyseah.engine.rules.LongCyclesAfterAPause
import app.fortyseah.engine.rules.MissingMonthDay
import app.fortyseah.engine.rules.OnahSlot
import app.fortyseah.engine.rules.OrZaruaBeforeBeinonis
import app.fortyseah.engine.rules.OrZaruaFor
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.Reason
import app.fortyseah.engine.rules.VestSpan
import app.fortyseah.engine.rules.VestosRules
import app.fortyseah.engine.rules.YomHachodeshAfterNewFlow
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.dayNumbered
import app.fortyseah.zmanim.plusDays
import kotlinx.datetime.LocalDate

/** Onahs with their reasons, in the order the reasons were found. */
internal class Vestos(
    /** Those she keeps. */
    val onahs: Map<OnahSlot, List<Reason>>,
    /** Those that ask only for a bedikah, also where another vest is kept. */
    val checks: Map<OnahSlot, List<Reason>>,
)

/** Works out the onahs she keeps from her periods and vest kavuas, each with its reasons. */
internal class VestosProjection(
    private val ves: VestosRules,
    private val fixed: FixedRules,
    private val flags: MutableSet<Flag>,
    private val record: VestRecord,
    private val cycles: List<Cycle>,
    private val flows: Flows,
    private val months: MonthDates,
    private val beinonis: BeinonisCount,
) {
    fun project(
        from: LocalDate,
        to: LocalDate,
        kavuahs: KavuaResult,
    ): Vestos {
        val found = LinkedHashMap<OnahSlot, MutableList<Reason>>()
        val checks = LinkedHashMap<OnahSlot, MutableList<Reason>>()
        val last = OnahSlot(to.plusDays(PROJECTION_MARGIN_DAYS), Onah.DAY)
        // An onah since the last period that still awaits its required bedikah keeps her separated into the range.
        val held = cycles.lastOrNull()?.startSlot
        val first = listOfNotNull(OnahSlot(from.plusDays(-PROJECTION_MARGIN_DAYS), Onah.NIGHT), held).min()

        fun put(
            at: OnahSlot,
            why: Reason,
        ) {
            if (at !in first..last) return
            (if (why.asksOnlyForABedikah) checks else found).getOrPut(at) { mutableListOf() } += why
        }

        val leads = bedikahLeads()

        /**
         * Adds [reason] on [slot] and, unless vestos are [paused] there, the [lead] onahs before it that a bedikah
         * found blood in, and its Or Zarua onah [before], if it has one.
         */
        fun add(
            slot: OnahSlot,
            reason: Reason,
            paused: (OnahSlot) -> Boolean,
            lead: Int,
            carriedOver: Boolean = false,
            before: OnahSlot? = slot.plusOnahs(-1),
        ) {
            if (paused(slot)) return
            put(slot, reason)
            if (reason.asksOnlyForABedikah) return
            for (n in 1..lead) slot.plusOnahs(-n).takeUnless(paused)?.let { put(it, Reason.BedikahOnah(reason)) }
            if (before == null || paused(before) || !hasOrZarua(reason, carriedOver)) return
            put(before, Reason.OrZarua(reason))
        }

        // A period on a vest kavua in effect, or the one that set it, ends the yom hachodesh and haflagah still due
        // from earlier periods (Code of Jewish Family Purity, pp. 72, 74 and 81).
        val onKavua =
            kavuahs.set
                .filterNot { it.pattern.lechumra }
                .flatMap { it.hits.filter(it::inEffectAt) }
                .toSet()
        val intervals = HaflagahIntervals()
        val longCycles = LongCycleTracker()
        // The onahs before onah beinonis that `ONAH_BEFORE_BEINONIS` keeps, with the period that set each.
        val dayBeforeFor = LinkedHashMap<OnahSlot, Source>()
        for ((i, s) in record.sources.withIndex()) {
            // Vestos that belong to the latest period end when the next period begins; blood on a bedikah keeps its
            // own through the flow that follows it (THK 2:8).
            val until =
                record.sources
                    .subList(i + 1, record.sources.size)
                    .firstOrNull {
                        !s.keptOnce ||
                            it.flow != s.flow
                    }?.slot

            fun keep(slot: OnahSlot) = until == null || slot <= until

            // A sighting while vestos are stopped keeps its own vestos through the pause; no kavua applies to it.
            val paused: (OnahSlot) -> Boolean = if (s.whileStopped) ({ false }) else record::isPaused
            val lead = leads[i]
            val interval = flows.intervalAt(record.sources, i)
            if (!s.keptOnce && longCycles.add(i)) {
                flags += Flag.ask(RavQuestion.LONG_CYCLES_AFTER_A_PAUSE, s.at, s.id)
            }
            // While vestos are stopped, only a kavua set in the months after a birth. One from bedikahs kept lechumra
            // keeps its onahs from them alone, below; in full, it is like any other (TH 1, 8:37).
            val here = kavuahs.set.filter { it.inEffectAt(s.slot) && (!s.whileStopped || it.withinBirthMonths) }
            val inEffect = here.filterNot { it.pattern.fromFindings && it.pattern.lechumra }
            val cancelling = here.filter { it.cancelsOnahBeinonis }
            val hitKavuahs = inEffect.filter { !it.pattern.lechumra && s.slot in it.hits }

            /**
             * Whether its own yom hachodesh or haflagah is kept on [slot]: not while a kavua it came on lasts, nor,
             * by the setting, while one it came off lasts. Where they have ended, as onah beinonis.
             */
            fun ownVest(slot: OnahSlot) =
                if (hitKavuahs.isNotEmpty()) {
                    hitKavuahs.none { it.inEffectAt(slot) }
                } else {
                    ves.besideKavua != BesideKavua.KAVUA_ONLY || cancelling.none { it.cancelsAt(slot) }
                }
            // A pregnancy entered before the next period: onah beinonis on its later days too (DT p. 84).
            val pregnant = record.pregnancies.any { it > s.slot && keep(it) }
            val alsoDays = ves.beinonisInEarlyPregnancy.alsoDays.takeIf { pregnant } ?: IntArray(0)

            // By the setting, a kavua that passed, or that this flow came off, leaves onah beinonis kept as well.
            val day30 = s.slot.dayDate.dayNumbered(fixed.beinonisDay)
            val overBeinonis =
                cancelling.filterNot {
                    ves.besideKavua == BesideKavua.STRAY_AND_BEINONIS_KEPT && it.leavesBeinonisAfter(s, day30)
                }

            // Onah beinonis, except while a kavua that cancels it is in effect: from the day such a kavua is set
            // aside, it is kept for the current period too (Code of Jewish Family Purity, p. 74).
            fun keepBeinonis(slot: OnahSlot) = keep(slot) && overBeinonis.none { it.cancelsAt(slot) }
            if (!longCycles.exempt && (!s.keptOnce || ves.bedikahBlood.onceFlowFollows)) {
                for (o in s.origins) {
                    val early = alsoDays.map { Reason.OnahBeinonis(s.id, o, it, byDate = false) }
                    val days =
                        (beinonis.days(s.id, o) + early).map { reason ->
                            val date = o.dayDate.dayNumbered(reason.day)
                            val slots =
                                when (ves.onahBeinonisSpan) {
                                    VestSpan.NIGHT_AND_DAY -> Onah.entries.map { OnahSlot(date, it) }
                                    VestSpan.SIGHTING_ONAH -> listOf(OnahSlot(date, o.onah))
                                }
                            reason to slots
                        }
                    val kept = days.flatMap { it.second }.toSet()
                    val withOrZarua =
                        when (ves.orZaruaBeforeBeinonis) {
                            OrZaruaBeforeBeinonis.NEVER -> false
                            OrZaruaBeforeBeinonis.AFTER_NIGHT_ONSET -> o.onah == Onah.NIGHT
                            OrZaruaBeforeBeinonis.ALWAYS -> true
                        }
                    for ((reason, slots) in days) {
                        val before =
                            slots
                                .first()
                                .plusOnahs(
                                    -1,
                                ).takeIf { withOrZarua && it !in kept && keepBeinonis(it) }
                        // Kept after a night onset, the stricter side (Taharas Yisrael 189:6).
                        val dayBeforeKept = before != null && !paused(before)
                        if (dayBeforeKept && ves.orZaruaBeforeBeinonis == OrZaruaBeforeBeinonis.AFTER_NIGHT_ONSET) {
                            dayBeforeFor[before] = s
                        }
                        for (slot in slots.filter(::keepBeinonis)) {
                            add(slot, reason, paused, lead, before = before.takeIf { slot == slots.first() })
                        }
                    }
                }
            }

            // Haflagah: a longer interval stays as long as the setting keeps it (Code of Jewish Family Purity, pp. 71
            // and 82).
            val haflagahs =
                when {
                    s.keptOnce -> listOfNotNull(interval)
                    interval == null -> emptySet<Int>().also { intervals.clear() }
                    s.slot in onKavua -> setOf(interval).also { intervals.clear() }
                    else -> intervals.apply { add(interval) }.kept
                }

            /** Whether a kavua keeps the interval [n] on [slot] itself, so it is not kept twice. */
            fun keptByKavua(
                n: Int,
                slot: OnahSlot,
            ) = inEffect.any { k -> k.nextInterval[s.slot] == n && k.after(s, n) == slot && k.inEffectAt(slot) }
            for (n in haflagahs.sorted()) {
                for (o in if (flows.inOnahs) listOf(s.slot) else s.origins) {
                    val slot = flows.afterInterval(s, o, n) ?: continue
                    val reason = Reason.Haflagah(s.id, o, n, flows.inOnahs)
                    if (keep(slot) && ownVest(slot) && !keptByKavua(n, slot)) {
                        add(slot, reason, paused, lead, carriedOver = n != interval)
                    }
                }
            }
            for (k in inEffect) {
                val n = k.nextInterval[s.slot] ?: continue
                val slot = k.after(s, n) ?: continue
                if (keep(slot) && k.inEffectAt(slot)) add(slot, k.reason(n, s.slot), paused, lead)
            }

            // Yom hachodesh: kept whether or not another period comes first, by the setting, unless one comes on a
            // vest kavua; not while long cycles keep the haflagah alone (DT p. 76).
            fun keepHachodesh(slot: OnahSlot) =
                ownVest(slot) && onKavua.none { it > s.slot && it < slot } &&
                    (ves.outsideHerCycles == Kept.KEPT || !isOutsideHerCycles(slot)) &&
                    (ves.yomHachodeshAfterNewFlow == YomHachodeshAfterNewFlow.KEPT_ONCE || keep(slot))
            if (!longCycles.haflagahOnly) {
                for (o in s.origins) {
                    // The next 30th past more than one month without it.
                    if (ves.yomHachodeshMissingDay == MissingMonthDay.BOTH_AND_NEXT_30TH &&
                        months.sameDayInMonthsAfter(o.dayDate).takeWhile { it == null }.count() > 1
                    ) {
                        flags += Flag.ask(RavQuestion.NEXT_THIRTIETH, s.at, s.id)
                    }
                    for ((target, moved) in sameDateNextMonth(o.dayDate)) {
                        val slot = OnahSlot(target, o.onah)
                        if (keepHachodesh(slot)) add(slot, Reason.YomHachodesh(s.id, o, moved), paused, lead)
                        // A date she was already niddah on, from a later flow, was never tested: kept once more
                        // (Code of Jewish Family Purity, pp. 85 and 91).
                        if (ves.yomHachodeshDuringFlow == Kept.NOT_KEPT ||
                            !flows.duringLaterFlow(slot, after = s.slot)
                        ) {
                            continue
                        }
                        for ((again, movedAgain) in sameDateNextMonth(target)) {
                            val next = OnahSlot(again, o.onah)
                            val reason = Reason.YomHachodesh(s.id, o, movedAgain, carried = true)
                            if (keepHachodesh(next)) add(next, reason, paused, lead, carriedOver = true)
                        }
                    }
                }
            }
        }

        // A vest kavua set by blood found on bedikahs: each interval from a finding (BB 10:7), until the next one, or
        // in full the next period too.
        for (f in record.findings) {
            for (k in kavuahs.set.filter { it.pattern.fromFindings }) {
                val later = if (k.pattern.lechumra) record.findings else record.findings + record.afterFindings
                val until = later.filter { it.slot > f.slot }.minOfOrNull { it.slot }
                val n = k.nextInterval[f.slot] ?: continue
                val slot = k.after(f, n) ?: continue
                if ((until == null || slot <= until) &&
                    k.inEffectAt(slot)
                ) {
                    add(slot, k.reason(n, f.slot), record::isPaused, 0)
                }
            }
        }

        // Kavuahs that repeat on the calendar: every expected date from the one that set them until uprooted.
        for (k in kavuahs.set) {
            for (slot in k.repeats) {
                if (slot > last) break
                val lead = leads.getOrElse(record.sources.indexOfLast { it.slot < slot }) { 0 }
                // Not while it waits for the months after a birth to end, nor after them if set within them, nor in
                // them unless set there.
                val paused = { at: OnahSlot -> k.datesPausedAt(at) || !k.inEffectAt(at) }
                add(slot, k.reason(0, slot), paused, lead)
            }
        }
        // The question only where its answer changes something: no other vest keeps that onah.
        for ((slot, s) in dayBeforeFor) {
            if (found[slot]?.all { it is Reason.OrZarua && it.of is Reason.OnahBeinonis } == true) {
                flags += Flag.ask(RavQuestion.ONAH_BEFORE_BEINONIS, s.at, s.id)
            }
        }
        return Vestos(found, checks)
    }

    /**
     * Per source, the onahs kept before its vestos: after periods in a row with blood on a bedikah a few onahs before,
     * the most of those, until as many come without as uproot a vest kavua (THK 2:8; the end inferred, THK 16:8).
     */
    private fun bedikahLeads(): IntArray {
        val leads = IntArray(record.sources.size)
        val inARow = ves.bedikahBlood.leadPeriods ?: return leads
        val onahs = ves.bedikahBlood.leadOnahs ?: return leads
        val gaps = ArrayDeque<Int>()
        var without = 0
        var lead = 0
        for ((i, s) in record.sources.withIndex()) {
            if (s.keptOnce) continue
            val gap =
                record.bloodOnBedikah
                    .lastOrNull { (flow, found) -> flow == s.flow && found.slot < s.slot }
                    // How many onahs before the flow's own onah: 1 for the one just before it.
                    ?.let { (s.slot.index - it.second.slot.index).toInt() }
                    ?.takeIf { it <= onahs }
            if (gap == null) {
                gaps.clear()
                if (++without >= fixed.uprootingMisses) lead = 0
            } else {
                without = 0
                gaps.addLast(gap)
                if (gaps.size > inARow) gaps.removeFirst()
                if (gaps.size == inARow) lead = maxOf(lead, gaps.max())
            }
            leads[i] = lead
        }
        return leads
    }

    /**
     * Whether [slot] is sooner or later after her last period began than she has ever seen, once as many cycles as set
     * a vest kavua came with no pause between them (Am Mordechai 24, pp. 128-130).
     */
    private fun isOutsideHerCycles(slot: OnahSlot): Boolean {
        val seen = record.sources.filter { it.slot < slot }
        val last = seen.lastOrNull { !it.keptOnce } ?: return false
        val setting =
            seen.indices
                .filter { seen.cycleForKavuaAt(it) != null }
                .groupingBy { seen[it].segment }
                .eachCount()
        if (last.whileStopped || setting.values.none { it >= fixed.kavuaTimes }) return false
        val had = seen.indices.mapNotNull(seen::cycleAt)
        return seen.onsetOf(last).daysTo(slot) !in had.min()..had.max()
    }

    /** Whether [reason] has an Or Zarua onah, [carriedOver] for one carried on; onah beinonis's setting places its. */
    private fun hasOrZarua(
        reason: Reason,
        carriedOver: Boolean,
    ): Boolean {
        if (carriedOver && ves.orZaruaCarriedOver == Kept.NOT_KEPT) return false
        return reason is Reason.OnahBeinonis ||
            when (ves.orZaruaFor) {
                OrZaruaFor.EVERY_VEST -> true
                OrZaruaFor.KAVUA_ONLY -> reason is Reason.KavuaOnah
                OrZaruaFor.NONE -> false
            }
    }

    /** The earlier haflagah intervals still kept, by [VestosRules.haflagahKept], as each new one is added. */
    private inner class HaflagahIntervals {
        /** Each interval kept, with how many shorter ones came after it. */
        private val shorterSince = LinkedHashMap<Int, Int>()

        val kept: Set<Int> get() = shorterSince.keys

        fun clear() = shorterSince.clear()

        fun add(n: Int) {
            when (ves.haflagahKept) {
                HaflagahKept.UPROOTED -> {
                    shorterSince.clear()
                }

                HaflagahKept.UNTIL_PASSED, HaflagahKept.AT_MOST_THREE_SHORTER -> {
                    shorterSince.keys.removeAll { it <= n }
                }
            }
            ves.haflagahKept.shorter?.let { most ->
                shorterSince.entries.forEach { it.setValue(it.value + 1) }
                shorterSince.values.removeAll { it >= most }
            }
            shorterSince[n] = 0
        }
    }

    /** Whether onah beinonis is set aside for long or short cycles, from the intervals in days so far. */
    private inner class LongCycleTracker {
        private val recent = ArrayDeque<Int>()

        /** The sides of day 30, by the setting: enough in a row on one of them set onah beinonis aside. */
        private val sides: List<(Int) -> Boolean> =
            with(ves.onahBeinonisLongCycles) {
                val first = fixed.beinonisDay
                when (this) {
                    LongCycles.ALWAYS_KEPT -> {
                        emptyList()
                    }

                    LongCycles.AFTER_THREE_LONG -> {
                        listOf { it > fixed.beinonisSecondDay }
                    }

                    // YT 189:1, from day 31; when it ends is not stated, so as the option above (ADR 0044).
                    LongCycles.AFTER_THREE_PAST_30 -> {
                        listOf { it > first }
                    }

                    LongCycles.AFTER_THREE_PAST_30_OR_BY_29 -> {
                        listOf({ it > first }, { it < first })
                    }

                    LongCycles.TWO_DAYS_AWAY, LongCycles.THREE_AWAY_HAFLAGAH_ONLY -> {
                        val away = checkNotNull(daysAway)
                        listOf({ it <= first - away }, { it >= first + away })
                    }
                }
            }

        /** The side her periods are on, if one sets it aside, and how many in a row since came off it. */
        private var side: ((Int) -> Boolean)? = null
        private var off = 0

        /** Held as a vest kavua, it waits, as one does, while vestos are stopped. */
        private var waits = false

        /** Set before a pause, and not anew since: of onah beinonis alone (DTH 7:95, Q&A 34). */
        private var fromBeforeAPause = false

        /** The segment of the last source added. */
        private var segment = 0

        val exempt: Boolean get() = side != null && !waits

        /** Yom hachodesh is set aside with onah beinonis, leaving the haflagah alone. */
        val haflagahOnly: Boolean
            get() = exempt && !fromBeforeAPause && ves.onahBeinonisLongCycles == LongCycles.THREE_AWAY_HAFLAGAH_ONLY

        /**
         * Adds the [i]th source by its interval, or, held as a vest kavua, by its whole cycle; whether a pause before it
         * ended what was set aside.
         */
        fun add(i: Int): Boolean {
            val inARow = ves.onahBeinonisLongCycles.cycles ?: return false
            val asAVestKavua = ves.onahBeinonisLongCycles.asAVestKavua
            val s = record.sources[i]
            waits = asAVestKavua && s.whileStopped
            if (s.segment != segment) {
                // After a pause her cycles start again, and by the setting what they set aside.
                segment = s.segment
                recent.clear()
                fromBeforeAPause = true
                if (side != null && ves.longCyclesAfterAPause == LongCyclesAfterAPause.KEPT_AGAIN) {
                    side = null
                    return true
                }
            }
            val days =
                (if (asAVestKavua) record.sources.cycleForKavuaAt(i) else record.sources.daysAt(i)) ?: return false
            recent.addLast(days)
            if (recent.size > inARow) recent.removeFirst()
            off =
                when {
                    side?.invoke(days) == true -> 0

                    // Bleeding again in a pregnancy is no cycle that ends what was set before it (inferred).
                    s.whileStopped && fromBeforeAPause -> off

                    else -> off + 1
                }
            // Set aside until as many come off that side; where days from day 30 decide, until one does.
            val until = if (ves.onahBeinonisLongCycles.daysAway == null) inARow else 1
            val set = sides.firstOrNull { recent.size == inARow && recent.all(it) }
            if (set != null) {
                off = 0
                fromBeforeAPause = false
            }
            side = set ?: side?.takeIf { off < until }
            return false
        }
    }

    /**
     * The same Hebrew date one month after [date], each with whether it was moved from a missing 30th. Usually one
     * date; when the month lacks it, none to three per [VestosRules.yomHachodeshMissingDay].
     */
    private fun sameDateNextMonth(date: LocalDate): List<Pair<LocalDate, Boolean>> {
        months.dateNextMonth(date)?.let { return listOf(it to false) }
        val (the29th, the1st) = months.aroundMissingDate(date).map { it to true }
        return when (ves.yomHachodeshMissingDay) {
            MissingMonthDay.BOTH_AND_NEXT_30TH -> {
                listOf(the29th, the1st, months.nextMonthDate(date) to false)
            }

            MissingMonthDay.BOTH -> {
                listOf(the29th, the1st)
            }

            MissingMonthDay.FIRST_OF_FOLLOWING_MONTH -> {
                listOf(the1st)
            }

            MissingMonthDay.LAST_OF_MONTH -> {
                listOf(the29th)
            }

            MissingMonthDay.SKIP -> {
                emptyList()
            }
        }
    }

    private companion object {
        /** Days past each end of the range that vestos are projected for, so no onah reaching into it is missed. */
        const val PROJECTION_MARGIN_DAYS = 2
    }
}
