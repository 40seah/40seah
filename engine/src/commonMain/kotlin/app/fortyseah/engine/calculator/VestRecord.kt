package app.fortyseah.engine.calculator

import app.fortyseah.engine.rules.AfterBirth
import app.fortyseah.engine.rules.BedikahBlood
import app.fortyseah.engine.rules.BeinHashmashosSighting
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.FindingsSetAVest
import app.fortyseah.engine.rules.Flag
import app.fortyseah.engine.rules.FlagKind
import app.fortyseah.engine.rules.KavuaMissedInPregnancy
import app.fortyseah.engine.rules.KavuaPattern
import app.fortyseah.engine.rules.KavuaWithin24Months
import app.fortyseah.engine.rules.MonthsAfterBirth
import app.fortyseah.engine.rules.OnahSlot
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.VestosPause
import app.fortyseah.engine.rules.VestosRules
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.dayNumberOn
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlin.time.Instant

/** A flow, which the vestos go by. A period can have more than one ([SeparationWalk.bleeding]). */
internal class Flow(
    val start: OnahSlot,
    /** Where the period it is in began: bleeding again before its seven clean days are over is still of it. */
    val period: OnahSlot,
    /** The first day a hefsek could end it. */
    private val earliestHefsek: LocalDate,
) {
    /** Of a birth or a miscarriage, which began it or came in it. */
    var ofBirth: Boolean = false

    /** The day of the hefsek that ended it, also one that did not count for the period. */
    var hefsek: LocalDate? = null
        private set

    /** From its first onah through the day of its hefsek, or of the earliest one there could be. */
    val onahs: ClosedRange<OnahSlot> get() = start..OnahSlot(hefsek ?: earliestHefsek, Onah.DAY)

    /** A hefsek on [day] ends it: one that [counts] for the period, or not too early for this flow. */
    fun hefsekMade(
        day: LocalDate,
        counts: Boolean,
    ) {
        if (counts || day >= earliestHefsek) hefsek = day
    }
}

/** A period start that sets vestos. */
internal class Source(
    val id: String,
    val at: Instant,
    val slot: OnahSlot,
    val origins: List<OnahSlot>,
    /** Sources in one segment are counted together for haflagah; a pause starts a new segment. */
    val segment: Int,
    /** Looked at when finding a vest kavua. */
    val countsForKavua: Boolean,
    /** Seen while vestos are stopped: it counts only as an irregular period, whose own vestos are kept. */
    val whileStopped: Boolean,
    /** Which of [VestRecord.flows] it began. */
    val flow: Flow,
    /** Its own vestos are kept once, outside every pattern: blood on a bedikah, by [BedikahBlood]. */
    val keptOnce: Boolean,
    /** It sets a vest kavua only lechumra, by the setting for this question. */
    val lechumraBy: RavQuestion? = null,
    /** Blood found on a bedikah, not a sighting. */
    val fromFindings: Boolean = false,
)

/**
 * Onah slots from [from] until [until], or on while [until] is null. Not Kotlin's `OpenEndRange`, which is
 * fixed when made: a stretch is opened when it begins and closed later, when what ends it is entered.
 */
internal open class Stretch(
    val from: OnahSlot,
) {
    var until: OnahSlot? = null

    val isOpen: Boolean get() = until == null

    fun endsAfter(slot: OnahSlot): Boolean = until.let { it == null || slot < it }

    operator fun contains(slot: OnahSlot): Boolean = slot >= from && endsAfter(slot)
}

/** A stretch in which vestos are stopped, for a pregnancy, a birth or a miscarriage. */
internal class Pause(
    from: OnahSlot,
) : Stretch(from) {
    /**
     * After a birth, the end of its months: vestos stay stopped until the first period after it, but a vest kavua
     * of a date or a weekday is expected again from it (Code of Jewish Family Purity, p. 75).
     */
    var exemptUntil: OnahSlot? = null

    /**
     * After a birth, with [AfterBirth.KAVUA_WITHIN_24_MONTHS], the end of its months: a vest kavua set after the
     * birth holds until then, and one set before the pregnancy waits until then.
     */
    var kavuaUntil: OnahSlot? = null

    /** From when a vest kavua of a date or a weekday is expected again, if not from the first period after it. */
    val datesFrom: OnahSlot? get() = exemptUntil ?: kavuaUntil

    /** Where one of a date or a weekday is kept all the same: from a miscarriage, until another pregnancy stops it. */
    private val datesKept = mutableListOf<Stretch>()

    fun keepDates(from: OnahSlot) {
        datesKept += Stretch(from)
    }

    /** From [from], or sooner where a pregnancy was to stop them sooner. */
    fun stopDates(from: OnahSlot) {
        datesKept.lastOrNull()?.run { until = until?.coerceAtMost(from) ?: from }
    }

    /** Whether a vest kavua of a date or a weekday is stopped on [slot]. */
    fun stopsDatesOn(slot: OnahSlot): Boolean =
        slot in this && datesFrom.let { it == null || slot < it } && datesKept.none { slot in it }
}

/** The flow before the [j]th source, unless a pause comes between; blood on a bedikah is counted from none. */
internal fun List<Source>.previousOf(j: Int): Source? =
    subList(0, j).lastOrNull { !it.keptOnce }?.takeIf { it.segment == this[j].segment }

/** The days from this source to [slot], both counted (p. 65). */
internal fun Source.daysTo(slot: OnahSlot): Int = this.slot.dayDate.dayNumberOn(slot.dayDate)

/** The interval in days from the source before the [j]th; null across a pause. */
internal fun List<Source>.daysAt(j: Int): Int? = previousOf(j)?.daysTo(this[j].slot)

/** The source that began the period [s] is in, which may have bled again since, or its first after a pause within it. */
internal fun List<Source>.onsetOf(s: Source): Source =
    first { !it.keptOnce && it.flow.period == s.flow.period && it.segment == s.segment }

/** The [onsetOf] the period before the [j]th source's; null across a pause, and for bleeding again in the same period. */
internal fun List<Source>.onsetBefore(j: Int): Source? =
    previousOf(j)?.let(::onsetOf)?.takeIf { it.flow.period != this[j].flow.period }

/** The days from [onsetBefore] to the [j]th source. */
internal fun List<Source>.cycleAt(j: Int): Int? = onsetBefore(j)?.daysTo(this[j].slot)

/** The [cycleAt] the [j]th source, where both its periods may set a vest kavua. */
internal fun List<Source>.cycleForKavuaAt(j: Int): Int? =
    onsetBefore(j)?.takeIf { it.countsForKavua && this[j].countsForKavua }?.daysTo(this[j].slot)

/**
 * What the entries give the vestos: the periods and findings that set them, and where a pregnancy or a birth stops
 * them. The walk over the entries writes it, and what works out the vestos reads it.
 */
internal class VestRecord(
    private val ves: VestosRules,
    private val clock: HalachicClock,
    private val windows: OnahWindows,
    private val flags: MutableSet<Flag>,
) {
    /** From the latest birth to the end of its months or "stopped nursing", by [AfterBirth.WHILE_NURSING]. */
    var nursing: OpenEndRange<OnahSlot>? = null
        private set

    /** Every flow so far, the one in progress last. */
    val flows: List<Flow>
        field = mutableListOf()
    val sources: List<Source>
        field = mutableListOf()
    val pauses: List<Pause>
        field = mutableListOf()
    private var segment = 0

    var paused: VestosPause? = null
        private set
    private var awaitingResume = false
    val pregnancies: List<OnahSlot>
        field = mutableListOf()

    /** Each pregnancy from its beginning, also before vestos stop in it, or never entered but for how it ended. */
    private val withChild = mutableListOf<Stretch>()

    /** Whether she is in a pregnancy she entered, while the entries are walked. */
    val isWithChild: Boolean get() = withChild.lastOrNull()?.isOpen == true

    /** Each time a bedikah found blood, with the flow it was in. */
    val bloodOnBedikah: List<Pair<Flow, EntryMoment>>
        field = mutableListOf()

    /** Blood found on a bedikah, for the vest kavua it sets by the setting (BB 10:7; TH 1, 8:37). */
    val findings: List<Source>
        field = mutableListOf()

    /** The onah of the last period or finding entered: what comes after is known only if nothing more is entered. */
    val known: OnahSlot get() = listOfNotNull(sources.lastOrNull(), findings.lastOrNull()).maxOf { it.slot }

    /** The flows a vest kavua from [findings] meets: one that a finding began, or was in, is that finding's. */
    val afterFindings: List<Source> get() = sources.filter { s -> findings.none { it.flow == s.flow } }

    val kavuaAfterFindings: List<Source> get() = afterFindings.filter { it.countsForKavua }

    /** The pause vestos are in now, while the entries are walked. */
    private val openPause: Pause? get() = pauses.lastOrNull()?.takeIf { it.isOpen }

    fun isPaused(slot: OnahSlot): Boolean = pauses.any { slot in it }

    /**
     * Where the vestos of [s] end: vestos that belong to the latest period end when the next period begins; blood on a
     * bedikah keeps its own through the flow that follows it (THK 2:8).
     */
    fun vestosEnd(s: Source): OnahSlot? =
        sources
            .dropWhile { it != s }
            .drop(1)
            .firstOrNull { !s.keptOnce || it.flow != s.flow }
            ?.slot

    /**
     * Where the onahs of a vest kavua of [pattern] after [s] end: with its vestos, or for one from [findings] (BB 10:7)
     * with the next finding or, kept in full, the next period too, also one with a finding in it.
     */
    fun kavuaEnd(
        pattern: KavuaPattern,
        s: Source,
    ): OnahSlot? {
        if (!pattern.fromFindings) return vestosEnd(s)
        val next = if (pattern.lechumra) findings else findings + sources.filter { it.flow != s.flow }
        return next.map { it.slot }.filter { it > s.slot }.minOrNull()
    }

    /** Whether an onah of a vest kavua that passes on [slot] counts toward uprooting it. */
    fun missCountsOn(slot: OnahSlot): Boolean =
        ves.kavuaMissedInPregnancy == KavuaMissedInPregnancy.COUNTS || withChild.none { slot in it || slot == it.until }

    /**
     * Whether nothing was seen after the period of [s], [through] that onah. Not so if she was with child, or gave birth
     * or miscarried, before what she saw next: a pregnancy uproots no interval (BB 22:8 n. יח).
     */
    fun nothingSeenAfter(
        s: Source,
        through: OnahSlot,
    ): Boolean {
        val later = (sources + findings).filter { it.slot > s.slot && it.flow.period != s.flow.period }
        val next = later.minByOrNull { it.slot }
        val pregnant = withChild.any { (next == null || it.from < next.flow.period) && it.endsAfter(s.slot) }
        return (next == null || next.slot > through) && !pregnant
    }

    /**
     * A birth or a miscarriage, in the flow in progress: vestos stop, and its months go by the setting; a miscarriage by
     * its day from [mikvahDay], that of her last period, if known. A pregnancy not entered went from [began].
     */
    fun birth(
        item: EntryMoment,
        mikvahDay: LocalDate?,
        began: OnahSlot,
    ) {
        val e = item.entry
        flows.last().ofBirth = true
        // A pregnancy that has not stopped them yet never will.
        openPause?.takeIf { it.from > item.slot }?.let(pauses::remove)
        withChildFrom(began).until = item.slot
        // No interval counts across it, even from a sighting in a pregnancy whose pause goes on.
        if (openPause == null) {
            pause(item, item.slot)
        } else {
            segment++
            paused = paused?.copy(by = e.type)
        }
        awaitingResume = true
        val pause = pauses.last()
        pause.stopDates(item.slot)
        if (e.type == EntryType.BIRTH || ves.afterMiscarriage.isLikeABirth(mikvahDay?.dayNumberOn(item.slot.dayDate))) {
            if (ves.afterBirth.hasMonths) nursingMonths(item)
        } else if (pause.datesFrom == null) {
            // Within the months after a birth, they go on (NG Niddah 112:6).
            pause.keepDates(item.slot)
        }
    }

    /** The months after the birth [item] is: exempt, or a vest kavua set in them ends with them. */
    private fun nursingMonths(item: EntryMoment) {
        // Its question is only of a leap month, with which the two ways end them in different months.
        val ends = MonthsAfterBirth.entries.map { clock.hebrewDate(it.end(item.slot.dayDate)).month }
        if (ends.distinct().size > 1) flags += Flag.ask(RavQuestion.MONTHS_AFTER_A_BIRTH, item.entry.at, item.entry.id)
        val end = OnahSlot(ves.monthsAfterBirth.end(item.slot.dayDate), item.slot.onah)
        if (ves.afterBirth.exempt) pauses.last().exemptUntil = end
        nursing = (item.slot..<end).takeIf { ves.afterBirth == AfterBirth.WHILE_NURSING }
        if (ves.afterBirth == AfterBirth.KAVUA_WITHIN_24_MONTHS) pauses.last().kavuaUntil = end
    }

    /**
     * A pregnancy that went from [began]: vestos stop from its entry, or by the setting from some time after
     * [lastMikvahDate].
     */
    fun pregnancy(
        item: EntryMoment,
        lastMikvahDate: LocalDate?,
        began: OnahSlot,
    ) {
        // By the setting, from some months or days after the last mikvah, or from the entry if later.
        val from = ves.pregnancyStops.from?.let { from -> lastMikvahDate?.let { OnahSlot(from(it), Onah.NIGHT) } }
        val stopsFrom = maxOf(item.slot, from ?: item.slot)
        withChildFrom(began)
        openPause?.stopDates(stopsFrom)
        pause(item, stopsFrom)
        pregnancies += item.slot
    }

    /** The pregnancy she is in, or a new one from [began]. */
    private fun withChildFrom(began: OnahSlot): Stretch =
        withChild.lastOrNull()?.takeIf { it.isOpen } ?: Stretch(began).also { withChild += it }

    /** Ordinary vestos from here, within the months after a birth, by [AfterBirth.WHILE_NURSING] (TH 1, 2:8). */
    fun stoppedNursing(item: EntryMoment) {
        if (ves.afterBirth != AfterBirth.WHILE_NURSING) return
        val pause = pauses.lastOrNull() ?: return
        pause.exemptUntil?.let { if (item.slot >= pause.from && item.slot < it) pause.exemptUntil = item.slot }
        nursing?.let { if (item.slot in it) nursing = it.start..<item.slot }
    }

    /** Pauses vestos from [from]: the entry's own onah, or later for a pregnancy counted in months or days. */
    private fun pause(
        item: EntryMoment,
        from: OnahSlot,
    ) {
        if (openPause == null) {
            paused =
                VestosPause(if (from == item.slot) item.entry.at else windows.of(from).start, item.entry.type)
            pauses += Pause(from)
            segment++
            flags += Flag(FlagKind.PREDICTIONS_PAUSED, item.entry.at, item.entry.id)
        }
    }

    /** Whether the period begun at [period] was one: a birth, a miscarriage or a flow that set vestos, not a stain alone. */
    fun isMoreThanAStain(period: OnahSlot): Boolean =
        flows.any { it.ofBirth && it.period == period } || sources.any { !it.keptOnce && it.flow.period == period }

    /** [onset] begins another flow, in the period begun at [period], which a hefsek could end from [earliestHefsek]. */
    fun beginFlow(
        onset: EntryMoment,
        period: OnahSlot,
        earliestHefsek: LocalDate,
    ) {
        flows += Flow(onset.slot, period, earliestHefsek)
    }

    /** Sets vestos from [onset], the start of the bleeding of the flow in progress, unless it sets none. */
    fun addSource(
        onset: EntryMoment,
        setsVestos: Boolean,
    ) {
        val e = onset.entry
        if (!setsVestos || !e.countsForVestos) return
        // By the setting, blood that bedikos found before the flow, in it.
        val found =
            bloodOnBedikah
                .filter { (flow, item) ->
                    ves.bedikahBlood.onceFlowFollows && flow == flows.last() && item.entry.countsForVestos
                }.map { it.second }
        val blood = found + onset
        // With no clean day between, blood goes on from the blood before it, whose day alone is kept.
        val onsets =
            listOf(blood.first()) +
                blood.zipWithNext().filter { (a, b) -> a.slot.dayDate.daysUntil(b.slot.dayDate) > 1 }.map { it.second }
        onsets.dropLast(1).forEach { putSource(it, keptOnce = true) }
        // Blood on a bedikah is kept once, outside every pattern.
        putSource(
            onsets.last(),
            keptOnce = e.type == EntryType.SHAILAH && ves.bedikahBlood == BedikahBlood.KEEP_THAT_ONAH,
        )
    }

    /** Adds the source [onset] is, [keptOnce] outside every pattern or not. */
    private fun putSource(
        onset: EntryMoment,
        keptOnce: Boolean,
    ) {
        val e = onset.entry
        val pause = openPause?.takeIf { onset.slot in it }
        val stopped = pause != null && (!awaitingResume || pause.exemptUntil.let { it != null && onset.slot < it })
        if (stopped) {
            // Its vestos are kept, so they are not shown as paused.
            paused = null
        } else if (pause != null) {
            // The first period after a birth or miscarriage resumes vestos; its interval from a sighting while
            // they were stopped counts, as that one was an irregular period (Code of Jewish Family Purity, p. 75).
            pause.until = onset.slot
            paused = null
            awaitingResume = false
        }
        val origins = mutableListOf(onset.slot)
        // Bein hashmashos is night for vestos (Bneh Beisecha 9:2), unless the setting keeps both onahs.
        if (onset.moment.isBeinHashmashos && ves.beinHashmashosSighting == BeinHashmashosSighting.BOTH_ONAHS) {
            origins += if (onset.slot.onah == Onah.NIGHT) onset.slot.plusOnahs(-1) else onset.slot.plusOnahs(1)
        }
        // A sighting while vestos are stopped counts only as an irregular period (Code of Jewish Family Purity, p. 75).
        val forKavua = !stopped && !keptOnce && e.countsForKavua
        // In the months after a birth, by the setting, it may still set a vest kavua lechumra (BB 22 s.k. יב).
        val lechumraAfterBirth =
            RavQuestion.KAVUA_WITHIN_24_MONTHS.takeIf {
                stopped && awaitingResume && !keptOnce && e.countsForKavua &&
                    ves.kavuaWithin24Months == KavuaWithin24Months.LECHUMRA
            }
        sources +=
            Source(
                e.id,
                e.at,
                onset.slot,
                origins,
                segment,
                forKavua,
                stopped,
                flows.last(),
                keptOnce,
                lechumraAfterBirth,
            )
    }

    /** Blood on a bedikah in the flow in progress: what its onah leads, and by the setting a finding. */
    fun bedikahFoundBlood(item: EntryMoment) {
        val e = item.entry
        bloodOnBedikah += flows.last() to item
        if (ves.bedikahBlood != BedikahBlood.AS_A_SIGHTING && ves.findingsSetAVest != FindingsSetAVest.NO_VEST) {
            findings +=
                Source(
                    e.id,
                    e.at,
                    item.slot,
                    listOf(item.slot),
                    segment,
                    countsForKavua = false,
                    whileStopped = false,
                    flow = flows.last(),
                    keptOnce = false,
                    lechumraBy =
                        RavQuestion.FINDINGS_SET_A_VEST.takeIf { ves.findingsSetAVest != FindingsSetAVest.FULL },
                    fromFindings = true,
                )
        }
    }
}
