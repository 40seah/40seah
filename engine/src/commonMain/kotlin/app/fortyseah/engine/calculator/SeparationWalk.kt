package app.fortyseah.engine.calculator

import app.fortyseah.engine.rules.BeinHashmashosSighting
import app.fortyseah.engine.rules.Cycle
import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.EntryDay
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.FailedTry
import app.fortyseah.engine.rules.FixedRules
import app.fortyseah.engine.rules.Flag
import app.fortyseah.engine.rules.FlagKind
import app.fortyseah.engine.rules.LeftToRav
import app.fortyseah.engine.rules.MikvahNightAfterRestDay
import app.fortyseah.engine.rules.MikvahPreparation
import app.fortyseah.engine.rules.MovedOntoYomTov
import app.fortyseah.engine.rules.OnahSlot
import app.fortyseah.engine.rules.Period
import app.fortyseah.engine.rules.PeriodKind
import app.fortyseah.engine.rules.RavLine
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.Reason
import app.fortyseah.engine.rules.SeparationRules
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.engine.rules.SightingAfterSunset
import app.fortyseah.engine.rules.VestOnahOnMikvahNight
import app.fortyseah.engine.rules.VestosRules
import app.fortyseah.engine.rules.WithoutBedikah
import app.fortyseah.engine.rules.YomTovForAVisitor
import app.fortyseah.engine.rules.dayInDoubt
import app.fortyseah.engine.rules.dayInProgress
import app.fortyseah.engine.rules.dayOf
import app.fortyseah.engine.rules.enteredAhead
import app.fortyseah.engine.rules.fastsOn
import app.fortyseah.engine.rules.hefsekDate
import app.fortyseah.engine.rules.hefsekDeadline
import app.fortyseah.engine.rules.meantDate
import app.fortyseah.engine.rules.slot
import app.fortyseah.engine.rules.tishaBavStays
import app.fortyseah.engine.rules.withoutBedikahOn
import app.fortyseah.places.Place
import app.fortyseah.zmanim.DayBoundaries
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.HalachicMoment
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.dayNumbered
import app.fortyseah.zmanim.plusDays
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlin.time.Instant

/** An entry, with the halachic moment it was made at. */
internal class EntryMoment(
    val entry: Entry,
    val moment: HalachicMoment,
) {
    val slot = moment.slot

    /** The day and onah it is on: until sunrise the day that ended. */
    val day get() = EntryDay(slot.startDate, slot.onah)
}

/**
 * Walks the entries in time order and works out when she is niddah, in her seven days, before the mikvah and
 * permitted, with each period's cycle; what of them sets vestos it hands to [record].
 */
internal class SeparationWalk(
    private val sep: SeparationRules,
    private val ves: VestosRules,
    private val fixed: FixedRules,
    private val clock: HalachicClock,
    private val place: Place,
    // What a first pass found, as the calculator that starts over is handed it.
    private val openFrom: Instant?,
    private val mikvahPlaces: Map<String, Place>?,
    private val blockedNights: Map<OnahSlot, List<Reason>>?,
    private val openForRav: Set<LeftToRav>,
    private val flags: MutableSet<Flag>,
    private val record: VestRecord,
    private val onMikvahNight: MikvahNightOnahs,
    private val bedikos: SevenDayBedikos,
    /** Every bedikah that was not clean, by its entry. */
    private val notClean: Map<String, FailedTry>,
) {
    val periods: List<Period>
        field = mutableListOf(Period(PeriodKind.PERMITTED, Instant.DISTANT_PAST, null, Reason.NoEntries))
    private val cycles = mutableListOf<Cycle>()
    val pendingShailahs: List<Entry>
        field = mutableListOf()

    /** See [app.fortyseah.engine.rules.Timeline.entryDays]. */
    val entryDays: Map<String, EntryDay?>
        field = mutableMapOf()

    private var state = PeriodKind.PERMITTED

    /** The cycle still open. */
    var cycle: Cycle? = null
        private set

    /** The start of the wait for a hefsek: that of [cycle], or a hefsek a bedikah cancelled, then the blood after it. */
    private var waitFrom: OnahSlot? = null

    /**
     * Where the period in progress began: blood before its seven clean days are over is of the same period (ADR 0145),
     * and after them of a new one, though mikvah night was put off or no mikvah is entered.
     */
    private var periodFrom: OnahSlot? = null
    private var pendingBeforeMikvah: Instant? = null
    private var lastMikvahDate: LocalDate? = null

    /**
     * The mikvah of her last period since a birth or a miscarriage, not of a stain alone or in a pregnancy (TK 24:101);
     * null where it was not entered.
     */
    private var periodsMikvahDate: LocalDate? = null
    private var isPregnant = false

    /** Each hefsek's place of the mikvah that counted for it, as [mikvah] finds it. */
    val mikvahsAt: Map<String, Place>
        field = mutableMapOf()

    /** Takes the next entry, in time order. */
    fun process(item: EntryMoment) {
        val e = item.entry
        pendingBeforeMikvah?.let { if (e.at >= it) beginBeforeMikvah(it) }
        when (e.type) {
            EntryType.SIGHTING -> {
                sighting(item, setsVestos = true)
            }

            EntryType.BIRTH, EntryType.MISCARRIAGE -> {
                flags += Flag(FlagKind.LIFE_EVENT, e.at, e.id)
                sighting(item, setsVestos = false)
                record.birth(item, periodsMikvahDate)
                periodsMikvahDate = null
                isPregnant = false
            }

            EntryType.PREGNANCY -> {
                record.pregnancy(item, lastMikvahDate)
                // Bleeding shortly before it was already in the pregnancy.
                if (periodFrom?.let { isWeeksAfter(it, item) } == true) endPeriodWithNoMikvah()
                isPregnant = true
            }

            EntryType.STOPPED_NURSING -> {
                record.stoppedNursing(item)
            }

            EntryType.SHAILAH -> {
                shailah(item)
            }

            EntryType.HEFSEK -> {
                entryDays[e.id] = null
                hefsek(item)
            }

            EntryType.MIKVAH -> {
                entryDays[e.id] = null
                mikvah(item)
            }

            EntryType.BEDIKAH, EntryType.MISSED_BEDIKAH -> {}
        }
    }

    /** Ends the walk: the time before the mikvah follows the seven days. Hands back every cycle, the open one last. */
    fun close(): List<Cycle> {
        pendingBeforeMikvah?.let { beginBeforeMikvah(it) }
        cycle?.let { cycles += it }
        return cycles
    }

    private fun shailah(item: EntryMoment) {
        val e = item.entry
        if (state == PeriodKind.NIDDAH) {
            // While she waits for a hefsek a spot asks nothing, and an answer of niddah begins no period, however late:
            // she is niddah already. Blood on a bedikah may still be the first of the flow, by the setting (ADR 0129).
            if (e.outcome == ShailahOutcome.PENDING && e.aboutSpotting) return
            if (e.outcome == ShailahOutcome.NIDDAH) {
                entryDays[e.id] = item.day
                bleeding(item, setsVestos = e.aboutBedikah && ves.bedikahBlood.setsVestos)
                if (e.aboutBedikah) record.bedikahFoundBlood(item)
                // No hefsek of that day any more: the next is the day after (Engine.status).
                notClean[e.id]?.let { failed -> cycle = cycle!!.let { it.copy(failedTries = it.failedTries + failed) } }
                return
            }
        }
        when (e.outcome) {
            ShailahOutcome.PENDING -> {
                flags += Flag(FlagKind.SHAILAH_PENDING, e.at, e.id)
                pendingShailahs += e
                cycle?.let {
                    if (state !=
                        PeriodKind.PERMITTED
                    ) {
                        cycle = it.copy(pendingShailahIds = it.pendingShailahIds + e.id)
                    }
                }
            }

            ShailahOutcome.CONTINUE -> {}

            ShailahOutcome.NIDDAH -> {
                // Niddah, but no vest: a shailah is a stain, not the start of a flow (Bneh Beisecha, p. 91, par. 7).
                // Blood on a bedikah may be the onset, or keep its onah, by the setting (SA 190:54; THK 2:8).
                sighting(item, setsVestos = e.aboutBedikah && ves.bedikahBlood.setsVestos)
                if (e.aboutBedikah) record.bedikahFoundBlood(item)
            }
        }
    }

    private fun sighting(
        item: EntryMoment,
        setsVestos: Boolean,
    ) {
        val e = item.entry
        entryDays[e.id] = item.day
        val inDoubt = e.type == EntryType.SIGHTING && sep.dayInDoubt(item.moment)
        if (inDoubt) {
            // In Rabbeinu Tam's bein hashmashos a rav is asked (BB 14:3 n. ז), as where the day itself is open.
            val asks =
                sep.sightingAfterSunset == SightingAfterSunset.EARLIER_DAY ||
                    RavQuestion.SIGHTING_AFTER_SUNSET in openForRav
            val kind =
                when {
                    asks -> FlagKind.BEIN_HASHMASHOS_SIGHTING_ASK_RAV
                    ves.beinHashmashosSighting == BeinHashmashosSighting.NIGHT_ONLY -> FlagKind.BEIN_HASHMASHOS_SIGHTING
                    else -> null
                }
            kind?.let { flags += Flag(it, e.at, e.id) }
        }
        // Only where the options part: a first sighting before Rabbeinu Tam's bein hashmashos (BB 14:3 to 4).
        val parts = state == PeriodKind.PERMITTED && !item.moment.isRabbeinuTamBeinHashmashos
        if (inDoubt && parts && sep.sightingAfterSunset == SightingAfterSunset.LATER_DAY) {
            flags += Flag.ask(RavQuestion.SIGHTING_AFTER_SUNSET, e.at, e.id)
        }
        when (state) {
            PeriodKind.PERMITTED -> {
                startCycle(item, isRestart = false)
            }

            PeriodKind.NIDDAH -> {
                if (isWeeksAfter(waitFrom!!, item)) {
                    flags += Flag(FlagKind.MISSING_ENTRIES, e.at, e.id)
                    startCycle(item, isRestart = false)
                }
            }

            PeriodKind.SEVEN_DAYS, PeriodKind.BEFORE_MIKVAH -> {
                val current = cycle!!
                pendingBeforeMikvah = null
                if (state == PeriodKind.BEFORE_MIKVAH &&
                    // Days after the last clean day, that day not counted.
                    current.sevenDays.last().daysUntil(item.slot.dayDate) >= fixed.missingEntriesDays
                ) {
                    // Weeks after mikvah night, most likely a mikvah not entered: a period of its own, with its days.
                    flags += Flag(FlagKind.MISSING_ENTRIES, e.at, e.id)
                    startCycle(item, isRestart = false)
                } else {
                    cycle = current.copy(endedBySighting = true)
                    dropMikvahNightQuestions(current)
                    startCycle(item, isRestart = true)
                }
            }
        }
        bleeding(item, setsVestos)
    }

    /**
     * Blood of the flow in progress, or of another: after a hefsek, also one that did not count after all, or weeks
     * after it began. A flow sets one vest, the day its bleeding begins, also when it began with a stain (CJFP p. 66).
     */
    private fun bleeding(
        item: EntryMoment,
        setsVestos: Boolean,
    ) {
        val flow = record.flows.lastOrNull()
        val stopped = flow?.hefsek != null
        if (flow == null || stopped || isWeeksAfter(flow.start, item)) {
            if (stopped) waitFrom = item.slot
            val current = cycle!!
            val beganPeriod = current.takeIf { it.startEntryId == item.entry.id }
            record.beginFlow(
                item,
                checkNotNull(periodFrom),
                beganPeriod?.earliestHefsekDate ?: earliestHefsek(firstDayOf(item, stopped), stopped),
            )
        } else if (flow.ofBirth || record.sources.any { it.slot >= flow.start && !it.keptOnce }) {
            return
        }
        record.addSource(item, setsVestos)
    }

    /** Whether [item] is so long after [from], that day not counted, that entries between them seem to be missing. */
    private fun isWeeksAfter(
        from: OnahSlot,
        item: EntryMoment,
    ): Boolean = from.dayDate.daysUntil(item.slot.dayDate) >= fixed.missingEntriesDays

    /**
     * The hefsek on its earliest day by the setting, after a stain too; after a sighting in the seven days or before
     * the mikvah, the same day (Code of Jewish Family Purity, pp. 25 and 33 to 34).
     */
    private fun earliestHefsek(
        firstDay: LocalDate,
        isRestart: Boolean,
    ): LocalDate = if (isRestart) firstDay else firstDay.dayNumbered(sep.hefsekEarliestDay.day)

    private fun firstDayOf(
        item: EntryMoment,
        isRestart: Boolean,
    ): LocalDate = sep.dayOf(item.moment, item.entry.type, isRestart)

    /** The period still open, if there is one, is over: no mikvah of it was entered. */
    private fun endPeriodWithNoMikvah() {
        if (cycle != null && !isPregnant && record.isMoreThanAStain(checkNotNull(periodFrom))) periodsMikvahDate = null
    }

    private fun startCycle(
        item: EntryMoment,
        isRestart: Boolean,
    ) {
        val e = item.entry
        if (!isRestart || e.at >= checkNotNull(cycle?.sevenDaysEnd)) {
            endPeriodWithNoMikvah()
            periodFrom = item.slot
        }
        cycle?.let { cycles += it }
        val firstDay = firstDayOf(item, isRestart)
        val earliest = earliestHefsek(firstDay, isRestart)
        cycle =
            Cycle(
                startEntryId = e.id,
                startType = e.type,
                start = e.at,
                startDate = clock.dayInProgress(e.at, e.place),
                startSlot = item.slot,
                isRestart = isRestart,
                firstDay = firstDay,
                earliestHefsekDate = earliest,
                earliestHefsekDeadline = earliestDeadline(earliest, e.at, timesPlace(e.at, e.place)),
            )
        state = PeriodKind.NIDDAH
        waitFrom = item.slot
        begin(PeriodKind.NIDDAH, e.at, Reason.FromEntry(e.id, e.type))
    }

    private fun hefsek(item: EntryMoment) {
        val e = item.entry
        val current = cycle
        if (state == PeriodKind.PERMITTED || current == null) {
            flags += Flag(FlagKind.HEFSEK_NOT_EXPECTED, e.at, e.id)
            return
        }
        val day = clock.hefsekDate(item.moment, sep) { current.earliestHefsekDate }
        val tooEarly = day < current.earliestHefsekDate
        record.flows.last().hefsekMade(day, counts = !tooEarly)
        // A bedikah that day was not clean, and not before it: it was no hefsek, and she waits for another (ADR 0129).
        // The bleeding had stopped by then all the same, so the wait is counted from here.
        val meant = item.moment.meantDate(EntryType.HEFSEK)
        if (!tooEarly && notClean.values.any { it.day == meant && it.at >= e.at }) {
            waitFrom = item.slot
            flags += Flag(FlagKind.HEFSEK_NOT_CLEAN, e.at, e.id)
            return
        }
        if (tooEarly) {
            flags += Flag(FlagKind.HEFSEK_TOO_EARLY, e.at, e.id)
            return
        }
        if (day != meant) {
            // After the night began, at sunset, and not counted for the day that ended.
            val asks = RavLine.HEFSEK_AFTER_SUNSET in openForRav
            flags += Flag(if (asks) FlagKind.HEFSEK_AFTER_SUNSET_ASK_RAV else FlagKind.HEFSEK_AFTER_SUNSET, e.at, e.id)
        }
        entryDays[e.id] = EntryDay(day)
        // Another hefsek after the first: she counts anew from it (Code of Jewish Family Purity, p. 33).
        if (state != PeriodKind.NIDDAH) flags += Flag(FlagKind.HEFSEK_AGAIN, e.at, e.id)
        // A missed day 1 starts the count a day later; a missed last day adds one, or starts the seven days again.
        var first = day.plusDays(1)
        var last: LocalDate
        // Day 1 or the last that counted as missed for bedikos not in their time, by the number it had then.
        val countedAsMissed = mutableMapOf<LocalDate, Int>()

        fun skip(
            date: LocalDate,
            number: Int,
        ) {
            if (date in bedikos.overUncounted) countedAsMissed[date] = number
        }
        while (true) {
            while (first in bedikos.missedDays) {
                skip(first, 1)
                first = first.plusDays(1)
            }
            last = first.plusDays(fixed.cleanDays - 1)
            val missed = sep.withoutBedikahOn(last, first, bedikos.dates.values)
            if (missed == WithoutBedikah.ADDS_A_DAY) {
                while (last in bedikos.missedDays) {
                    skip(last, fixed.cleanDays)
                    last = last.plusDays(1)
                }
            }
            if (missed == WithoutBedikah.NIGHT_STAYS || last !in bedikos.missedDays) break
            skip(last, fixed.cleanDays)
            first = last.plusDays(1)
        }
        // A missed last day, made up for by the day added after it, is not one of the seven; one before it still is.
        val due = first.plusDays(fixed.cleanDays - 1)
        val sevenDays = (first..last).filterNot { it >= due && it < last }
        val timesAt = mikvahPlaces?.get(e.id) ?: timesPlace(current.start, e.place)
        // Each move is checked again on the night it reaches, with one note for each reason it moved, on the first.
        var evening = sevenDays.last()
        val moves = mutableListOf<Flag>()
        while (evening < sevenDays.last().plusDays(MikvahNightOnahs.MAX_MOVE_DAYS)) {
            val (kind, questions) = mikvahNightMove(evening, timesAt, inItsTime = evening == sevenDays.last()) ?: break
            val stays = staysForOneNight(kind, evening, timesAt)
            if (stays != null) {
                moves += stays.map { Flag.ask(it, e.at, e.id) }
                break
            }
            val at = clock.boundaries(evening, timesAt).nightfall
            moves += Flag(kind, at, e.id)
            // A question is raised from the hefsek, so it can be asked before mikvah night.
            moves += questions.map { Flag.ask(it, e.at, e.id) }
            evening = evening.plusDays(1)
        }
        flags += moves.distinctBy { it.kind to it.question }
        val night = clock.boundaries(evening, timesAt)
        val mikvahNight = night.nightfall
        val nightDay = clock.calendarDayOfNightAfter(evening, timesAt)
        if (sep.tishaBavStays(nightDay)) {
            flags += Flag(FlagKind.TISHA_BAV_ON_MIKVAH_NIGHT, mikvahNight, e.id)
        }
        if (night.isApproximate) flags += Flag(FlagKind.APPROXIMATE_TIME, mikvahNight, e.id)
        // A visitor, her hefsek in Israel and mikvah night abroad or the other way, near Yom Tov that is kept on one
        // side only. The rule for the second night at home is for the first of them.
        val visitor = e.place.inIsrael != timesAt.inIsrael
        val secondNightAtHome =
            visitor && e.place.inIsrael && sep.yomTovForAVisitor == YomTovForAVisitor.SECOND_NIGHT_AT_HOME
        if (visitor && !secondNightAtHome &&
            listOf(nightDay.date, nightDay.date.plusDays(-1)).any(clock::yomTovOnOneSideOnly)
        ) {
            flags += Flag.ask(RavQuestion.YOM_TOV_FOR_A_VISITOR, e.at, e.id)
        }
        val dayEnd = daySeven(sevenDays, timesAt)
        val sevenDaysEnd = dayEnd.nightfall
        dropMikvahNightQuestions(current)
        // Nightfall ending day 7 sooner here, in another time zone, than at the hefsek's place.
        if (RavLine.SEVEN_DAYS_END_SOONER in openForRav) {
            val atHefsek = daySeven(sevenDays, e.place)
            val approximate = dayEnd.isApproximate || atHefsek.isApproximate
            if (soonerOnAnotherClock(timesAt, sevenDaysEnd, e.place, atHefsek.nightfall, approximate)) {
                flags += Flag(FlagKind.SEVEN_DAYS_END_SOONER_HERE, sevenDaysEnd, e.id)
            }
        }
        // The wait for a first hefsek ended where it was made; one made again changes nothing of it.
        val waitedAt = e.place.takeIf { state == PeriodKind.NIDDAH }
        cycle =
            current.copy(
                earliestHefsekDeadline =
                    waitedAt?.let { earliestDeadline(current.earliestHefsekDate, current.start, it) }
                        ?: current.earliestHefsekDeadline,
                hefsekId = e.id,
                hefsekAt = e.at,
                hefsekDate = day,
                sevenDays = sevenDays,
                countedAsMissed = countedAsMissed,
                sevenDaysEnd = sevenDaysEnd,
                mikvahNight = mikvahNight,
                mikvahNightDate = evening,
                // Until the dawn after it, as its reminder runs (ADR 0067).
                mikvahNightEnd = clock.boundaries(nightDay.date, timesAt).dawn,
                preparation = preparation(night.date, timesAt, secondNightAtHome),
            )
        state = PeriodKind.SEVEN_DAYS
        begin(PeriodKind.SEVEN_DAYS, e.at, Reason.FromEntry(e.id, e.type))
        pendingBeforeMikvah = mikvahNight
    }

    /**
     * Why mikvah night cannot be the night after [evening], and the questions whose stricter side moved it: a fast
     * (CJFP p. 49); after a rest day (p. 42); Yom Tov night not [inItsTime] (BB 18 n. יב); a vest's own onah (18:5).
     */
    private fun mikvahNightMove(
        evening: LocalDate,
        place: Place,
        inItsTime: Boolean,
    ): Pair<FlagKind, List<RavQuestion>>? {
        val night = clock.calendarDayOfNightAfter(evening, place)
        val next = clock.calendarDayOfNightAfter(night.date, place)
        val afterRestDay =
            sep.mikvahNightAfterRestDay == MikvahNightAfterRestDay.NEXT_NIGHT &&
                clock.restDayEndingOn(evening, place) != null && !next.isRestDay && !next.isTishaBav
        val ontoYomTov = !inItsTime && night.isYomTov && sep.movedOntoYomTov == MovedOntoYomTov.MOVES
        val blocking = blockedNights?.get(OnahSlot.nightAfter(evening))
        val fast = sep.fastsOn(night)
        return when {
            fast && night.isTishaBavPutOff -> {
                FlagKind.MIKVAH_NIGHT_MOVED to listOf(RavQuestion.TISHA_BAV_PUT_OFF)
            }

            fast || afterRestDay -> {
                FlagKind.MIKVAH_NIGHT_MOVED to emptyList()
            }

            // A Yom Tov night a vest's onah keeps her from anyway asks no question of its own.
            blocking != null -> {
                onMikvahNight.moveNote(blocking) to onMikvahNight.blockingQuestions(blocking)
            }

            ontoYomTov -> {
                FlagKind.MIKVAH_NIGHT_MOVED to listOf(RavQuestion.MOVED_ONTO_YOM_TOV)
            }

            else -> {
                null
            }
        }
    }

    /**
     * Where mikvah night moves for a vest's onah, as [kind] says, but one night only (TK 24:109): the questions whose
     * stricter side has it stay on [evening], none when it stays by its own rules, or null when it moves.
     */
    private fun staysForOneNight(
        kind: FlagKind,
        evening: LocalDate,
        place: Place,
    ): List<RavQuestion>? {
        val forOnah = kind != FlagKind.MIKVAH_NIGHT_MOVED
        if (!forOnah || sep.vestOnahOnMikvahNight != VestOnahOnMikvahNight.MOVES_ONE_NIGHT) return null
        val next = evening.plusDays(1)
        val fridayNight = clock.calendarDayOfNightAfter(next, place).isShabbos
        return if (fridayNight) emptyList() else mikvahNightMove(next, place, inItsTime = false)?.second
    }

    /** The notes and questions about a mikvah night [cycle]'s hefsek set, which a later hefsek or a sighting cancelled. */
    private fun dropMikvahNightQuestions(cycle: Cycle) {
        // Each note about the night is at or after the end of the seven days, the first evening it could have been.
        val from = cycle.sevenDaysEnd ?: return
        flags.removeAll { it.entryId == cycle.hefsekId && (it.question != null || it.at >= from) }
    }

    /**
     * Tevilah on Shabbos or Yom Tov night stays in its time (YD 197:2); before the night after one she prepares in
     * daylight (Code of Jewish Family Purity, p. 41). Both on the last weekday before; Yom Kippur nights move.
     */
    private fun preparation(
        evening: LocalDate,
        place: Place,
        secondNightAtHome: Boolean,
    ): MikvahPreparation? {
        val night = clock.calendarDayOfNightAfter(evening, place)
        val holy = if (night.isRestDay) night.takeUnless { it.isYomKippur } else clock.restDayEndingOn(evening, place)
        val after = !night.isRestDay
        // After Shabbos or Yom Tov she may prepare that night, by the setting (SA 199:4).
        if (holy == null || (after && sep.mikvahNightAfterRestDay == MikvahNightAfterRestDay.PREPARE_THAT_NIGHT)) {
            return null
        }
        return MikvahPreparation(
            clock.weekdayBy(evening, place),
            yomTov = holy.isYomTov,
            after = after,
            thatNight = secondNightAtHome && !after && !night.isShabbos && clock.yomTovOnOneSideOnly(night.date),
        )
    }

    /** The deadline of [earliest] at [at], or of the day after when the sighting at [start] came later than it. */
    private fun earliestDeadline(
        earliest: LocalDate,
        start: Instant,
        at: Place,
    ): Instant =
        clock.hefsekDeadline(earliest, at).takeIf { it > start } ?: clock.hefsekDeadline(earliest.plusDays(1), at)

    /** The times of day 7 of [sevenDays] at [at], whose nightfall ends them. */
    private fun daySeven(
        sevenDays: List<LocalDate>,
        at: Place,
    ): DayBoundaries = clock.boundaries(sevenDays.last(), at)

    /** Where the times of a cycle begun at [start] go: where this phone is for the open one, else [recorded]. */
    private fun timesPlace(
        start: Instant,
        recorded: Place,
    ): Place = if (openFrom != null && start >= openFrom) place else recorded

    private fun mikvah(item: EntryMoment) {
        val e = item.entry
        val current = cycle
        if (state == PeriodKind.PERMITTED || current == null) {
            flags += Flag(FlagKind.MIKVAH_NOT_EXPECTED, e.at, e.id)
            return
        }
        val ahead = clock.enteredAhead(e, fixed)
        // Entered ahead and then no longer due, after a sighting or a shailah answered niddah, even if a hefsek followed
        // it that day: nothing to ask about.
        if (ahead && current.sevenDays.none { it < item.slot.dayDate }) return
        // Before mikvah night it is asked about; before nightfall after day 7 where she immersed, or with no hefsek,
        // it is no tevilah and changes nothing (Code of Jewish Family Purity, pp. 36 and 50; ADR 0082).
        val counts =
            current.sevenDays.isNotEmpty() && fixed.reaches(daySeven(current.sevenDays, e.place).nightfall, e.at)
        if (!counts || current.mikvahNight.let { it == null || !fixed.reaches(it, e.at) }) {
            flags += Flag(FlagKind.MIKVAH_EARLY, e.at, e.id)
        }
        if (!counts) return
        entryDays[e.id] = EntryDay(item.moment.meantDate(EntryType.MIKVAH), Onah.NIGHT)
        current.hefsekId?.let { mikvahsAt[it] = e.place }
        if (current.pendingShailahIds.isNotEmpty()) flags += Flag(FlagKind.MIKVAH_WITH_SHAILAH_PENDING, e.at, e.id)
        pendingBeforeMikvah = null
        lastMikvahDate = item.slot.dayDate
        if (!isPregnant && record.isMoreThanAStain(checkNotNull(periodFrom))) periodsMikvahDate = lastMikvahDate
        cycles +=
            current.copy(
                mikvahId = e.id,
                mikvahAt = e.at,
                mikvahDay = item.slot.dayDate,
            )
        cycle = null
        state = PeriodKind.PERMITTED
        begin(PeriodKind.PERMITTED, e.at, Reason.FromEntry(e.id, e.type))
    }

    private fun beginBeforeMikvah(at: Instant) {
        pendingBeforeMikvah = null
        state = PeriodKind.BEFORE_MIKVAH
        begin(PeriodKind.BEFORE_MIKVAH, at, Reason.SevenDaysEnded(cycle!!.hefsekId!!))
    }

    private fun begin(
        kind: PeriodKind,
        at: Instant,
        reason: Reason,
    ) {
        val last = periods.last()
        if (last.kind == kind && kind != PeriodKind.NIDDAH) return
        periods[periods.lastIndex] = last.copy(end = at)
        periods += Period(kind, at, null, reason)
    }
}
