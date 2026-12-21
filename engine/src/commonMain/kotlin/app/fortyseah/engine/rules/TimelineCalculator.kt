package app.fortyseah.engine.rules

import app.fortyseah.engine.place.Place
import app.fortyseah.engine.time.CalendarDay
import app.fortyseah.engine.time.DayBoundaries
import app.fortyseah.engine.time.HalachicClock
import app.fortyseah.engine.time.HalachicMoment
import app.fortyseah.engine.time.Onah
import app.fortyseah.engine.time.OnahWindow
import app.fortyseah.engine.time.civilDays
import app.fortyseah.engine.time.dayNumberOn
import app.fortyseah.engine.time.dayNumbered
import app.fortyseah.engine.time.hebrewMonthDays
import app.fortyseah.engine.time.monthLength
import app.fortyseah.engine.time.plusDays
import app.fortyseah.engine.time.plusHebrewMonths
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewMonth
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.offsetAt
import kotlinx.datetime.plus
import kotlin.time.Instant

/**
 * One per calculation (caches zmanim, not thread-safe). Walks the whole history, since vestos depend on earlier
 * periods; onahs and the open cycle take [place]'s times, and entries and closed cycles where she was (ADR 0082).
 */
internal class TimelineCalculator(
    private val settings: HalachicSettings,
    private val place: Place,
    private val clock: HalachicClock = HalachicClock(settings.time),
    /** Nights a vest's own onah keeps her from immersing, with the reasons, found by a first pass; else null. */
    private val blockedNights: Map<OnahSlot, List<Reason>>? = null,
    /** The start of the cycle still open, whose times are [place]'s, where she is now (ADR 0082); null at first. */
    private val openFrom: Instant? = null,
    /** Each hefsek's place of the mikvah that counted for it, found by the first pass (ADR 0082); null until then. */
    private val mikvahPlaces: Map<String, Place>? = null,
) {
    private val sep = settings.separation
    private val ves = settings.vestos
    private val times = settings.onahTimes
    private val fixed = settings.fixed

    private class Item(
        val entry: Entry,
        val moment: HalachicMoment,
    ) {
        val slot = moment.slot
    }

    /** The onah of the last period or finding entered: what comes after is known only if nothing more is entered. */
    private val known: OnahSlot get() = listOfNotNull(sources.lastOrNull(), findings.lastOrNull()).maxOf { it.slot }

    /** A period start that sets vestos. */
    private class Source(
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
        /** The cycle it began in, counted from 0. */
        val cycle: Int,
        /** Kept once for its date and haflagah, outside every pattern: blood on a bedikah, by [BedikahBlood.KEEP_THAT_ONAH]. */
        val keptOnce: Boolean,
        val place: Place,
        /** It sets a vest kavua only lechumra, by the setting for this question. */
        val lechumraBy: RavQuestion? = null,
        /** Blood found on a bedikah, not a sighting. */
        val fromFindings: Boolean = false,
    )

    /**
     * Onah slots from [from] until [until], or on while [until] is null. Not Kotlin's `OpenEndRange`, which is
     * fixed when made: a stretch is opened when it begins and closed later, when what ends it is entered.
     */
    private open class Stretch(
        val from: OnahSlot,
    ) {
        var until: OnahSlot? = null

        val isOpen: Boolean get() = until == null

        operator fun contains(slot: OnahSlot): Boolean = slot >= from && until.let { it == null || slot < it }
    }

    /** A stretch in which vestos are stopped, for a pregnancy, a birth or a miscarriage. */
    private class Pause(
        from: OnahSlot,
    ) : Stretch(from) {
        /**
         * After a birth, the end of its months: vestos stay stopped until the first period after it, but a vest kavua
         * of a date is expected again from it (Code of Jewish Family Purity, p. 75).
         */
        var exemptUntil: OnahSlot? = null

        /**
         * After a birth, with [AfterBirth.KAVUA_WITHIN_24_MONTHS], the end of its months: a vest kavua set after the
         * birth holds until then, and one set before the pregnancy waits until then.
         */
        var kavuaUntil: OnahSlot? = null

        /** From when a vest kavua of a date is expected again, if not from the first period after it. */
        val datesFrom: OnahSlot? get() = exemptUntil ?: kavuaUntil
    }

    /** From the latest birth to the end of its months or "stopped nursing", by [AfterBirth.WHILE_NURSING]. */
    private var nursing: OpenEndRange<OnahSlot>? = null
    private val periods = mutableListOf<Period>()
    private val cycles = mutableListOf<Cycle>()

    /** In the order raised; the same flag raised twice is kept once. */
    private val flags = LinkedHashSet<Flag>()
    private val sources = mutableListOf<Source>()
    private val pendingShailahs = mutableListOf<Entry>()

    private val pauses = mutableListOf<Pause>()

    private var state = PeriodKind.PERMITTED
    private var cycle: Cycle? = null
    private var pendingBeforeMikvah: Instant? = null
    private var segment = 0
    private var pausedFromInstant: Instant? = null
    private var awaitingResume = false
    private var lastMikvahDate: LocalDate? = null

    /** The bedikah entries in time order, with where each was recorded. */
    private val bedikahEntries = mutableListOf<Entry>()

    /**
     * The onah of the latest entry she made, estimates for the days ahead left out: a kavua's onah after it is
     * projected, not yet passed, and a day of the seven before its day is over.
     */
    private var entered: OnahSlot? = null

    /** Days of the seven days she said she did not check on, when [MissedBedikahDay.asksHer]. */
    private val missedDays = mutableSetOf<LocalDate>()

    /** Days already over whose recorded bedikos all count for no day, by [SeparationRules.bedikahFrom]. */
    private val overUncounted = mutableSetOf<LocalDate>()

    /** Each bedikah entry's day, by [SeparationRules.bedikahFrom]. */
    private var bedikahDates: Map<String, BedikahDate> = emptyMap()
    private val pregnancies = mutableListOf<OnahSlot>()

    /** Each hefsek's place of the mikvah that counted for it, as [mikvah] finds it. */
    private val mikvahsAt = mutableMapOf<String, Place>()

    /** Each time a bedikah found blood, with the cycle it was in, counted from 0. */
    private val bloodOnBedikah = mutableListOf<Pair<Int, OnahSlot>>()

    /** Blood found on a bedikah, for the vest kavua it sets by the setting (BB 10:7; TH 1, 8:37). */
    private val findings = mutableListOf<Source>()

    /** The periods a vest kavua from [findings] meets: a flow in the period a finding began is that finding's. */
    private val afterFindings: List<Source> get() = sources.filter { s -> findings.none { it.cycle == s.cycle } }

    private val kavuaAfterFindings: List<Source> get() = afterFindings.filter { it.countsForKavua }

    fun compute(
        entries: List<Entry>,
        from: LocalDate,
        to: LocalDate,
    ): Timeline {
        require(from <= to) { "from must not be after to" }
        bedikahEntries += entries.filter { it.isBedikah }.sortedBy { it.at }
        entered = entries.filter { !it.deleted && !it.estimated }.maxOfOrNull { clock.classify(it.at, it.place).slot }
        bedikahDates = clock.bedikahDates(entries, sep.bedikahFrom)
        if (sep.missedBedikahDay.asksHer) {
            missedDays += clock.missedBedikahDates(entries)
            // A day whose bedikos all count for no day, too early or late, is missed too, once it is over (an entry made on
            // a later Hebrew day): the stricter side of rav questions 15 and 16 together. Only day 1 and the last move it.
            val over = entered?.dayDate
            overUncounted += bedikahDates.values.uncountedDays.filter { over != null && it < over }
            missedDays += overUncounted
        }
        val items =
            entries
                .asSequence()
                .filter { !it.deleted && it.type != EntryType.BEDIKAH && it.type != EntryType.MISSED_BEDIKAH }
                .sortedWith(compareBy<Entry>({ it.at }, { it.id }))
                .map { Item(it, clock.classify(it.at, it.place)) }
                .toList()

        periods += Period(PeriodKind.PERMITTED, Instant.DISTANT_PAST, null, Reason.NoEntries)
        for (item in items) process(item)
        val open = cycle
        val openElsewhere = open != null && items.any { it.entry.at >= open.start && !it.entry.place.sameSpot(place) }
        val closedElsewhere = items.any { item -> mikvahsAt[item.entry.id]?.sameSpot(item.entry.place) == false }
        if (mikvahPlaces == null && (openElsewhere || closedElsewhere)) {
            val openStart = open?.start ?: Instant.DISTANT_FUTURE
            return TimelineCalculator(
                settings,
                place,
                clock,
                blockedNights,
                openStart,
                mikvahsAt,
            ).compute(entries, from, to)
        }
        pendingBeforeMikvah?.let { beginBeforeMikvah(it) }
        cycle?.let { cycles += it }

        val (rangeStart, rangeEnd) = from.civilDays(place.timeZone, to)
        val kavuahs = findKavuahs()
        val vestos = projectVestos(from, to, kavuahs)
        if (blockedNights == null && sep.vestOnahOnMikvahNight == VestOnahOnMikvahNight.MOVES) {
            val blocked = blockedNights(kavuahs)
            if (cycles.lastOrNull()?.mikvahNightSlot in blocked) {
                return TimelineCalculator(
                    settings,
                    place,
                    clock,
                    blocked,
                    openFrom,
                    mikvahPlaces,
                ).compute(entries, from, to)
            }
        }
        flagOnahsOnMikvahNight(vestos)
        flagBedikosBeforeSunrise(entries)
        val onahs = buildOnahs(vestos, rangeStart, rangeEnd)

        // A question is raised only where her preset leaves it to the rav, and until he answers (ADRs 0086, 0087).
        val answered = settled(settings.ravAnswers)

        fun raised(question: RavQuestion?) =
            question == null || (question !in answered && settings.leavesToRav(question))
        return Timeline(
            periods = periods.filter { it.start < rangeEnd && (it.end == null || it.end > rangeStart) },
            onahs = onahs,
            cycles = cycles.filterIndexed { i, c -> c.start < rangeEnd && cycleEnd(i) > rangeStart },
            flags =
                flags
                    .filter { it.at >= rangeStart && it.at < rangeEnd && raised(it.question) }
                    .sortedBy { it.at },
            vestosPausedFrom = pausedFromInstant,
            nursing = nursing?.run { start.window().start..<endExclusive.window().start },
            pendingShailahs =
                pendingShailahs.map {
                    PendingShailah(it.id, it.at, pendingUntil(it))
                },
            kavuaSuggestions = kavuahs.suggestions,
            kavuahs = kavuahs.set.map { it.toKavua() },
            vestStarts =
                sources.indices
                    .filterNot { sources[it].keptOnce }
                    .map { VestStart(sources[it].slot, sources.daysAt(it)) },
            bedikahDates = bedikahDates,
        )
    }

    /** Mikvah night of the cycle the shailah was asked in, if it was asked during that cycle's seven days. */
    private fun pendingUntil(shailah: Entry): Instant? =
        cycles.lastOrNull { shailah.id in it.pendingShailahIds }?.mikvahNight?.takeIf { it > shailah.at }

    private fun cycleEnd(index: Int): Instant =
        cycles[index].mikvahAt ?: cycles.getOrNull(index + 1)?.start ?: Instant.DISTANT_FUTURE

    // ---- Status walk -------------------------------------------------------------------------------------

    private fun process(item: Item) {
        val e = item.entry
        pendingBeforeMikvah?.let { if (e.at >= it) beginBeforeMikvah(it) }
        when (e.type) {
            EntryType.SIGHTING -> {
                sighting(item, setsVestos = true)
            }

            EntryType.BIRTH, EntryType.MISCARRIAGE -> {
                flags += Flag(FlagKind.LIFE_EVENT, e.at, e.id)
                // No interval counts across it, even from a sighting in a pregnancy whose pause goes on.
                if (openPause == null) pause(item, item.slot) else segment++
                awaitingResume = true
                // The months after a birth: exempt, or a vest kavua set in them ends with them.
                val months = ves.afterBirth.months
                if (e.type == EntryType.BIRTH && months != null) {
                    // Only where they reach a leap year's Adar does the leap month matter. Adar I is just before
                    // Adar II, so an Adar II up to a month past them stands for either; one in the birth's month not.
                    val leap =
                        (1..months + 1).any {
                            clock.hebrewDate(item.slot.dayDate.plusHebrewMonths(it)).month == HebrewMonth.ADAR_II
                        }
                    if (leap) flags += Flag.ask(RavQuestion.MONTHS_AFTER_A_BIRTH, e.at, e.id)
                    val end = OnahSlot(item.slot.dayDate.plusHebrewMonths(months), item.slot.onah)
                    if (ves.afterBirth.exempt) pauses.last().exemptUntil = end
                    nursing = (item.slot..<end).takeIf { ves.afterBirth == AfterBirth.WHILE_NURSING }
                    if (ves.afterBirth == AfterBirth.KAVUA_WITHIN_24_MONTHS) pauses.last().kavuaUntil = end
                }
                sighting(item, setsVestos = false)
            }

            EntryType.PREGNANCY -> {
                // By the setting, from some Hebrew months after the last mikvah, or from the entry if later.
                val fromMonths =
                    ves.pregnancyStops.months?.let { months ->
                        lastMikvahDate?.let { OnahSlot(it.plusHebrewMonths(months), Onah.NIGHT) }
                    }
                pause(item, maxOf(item.slot, fromMonths ?: item.slot))
                pregnancies += item.slot
            }

            EntryType.STOPPED_NURSING -> {
                stoppedNursing(item)
            }

            EntryType.SHAILAH -> {
                shailah(item)
            }

            EntryType.HEFSEK -> {
                hefsek(item)
            }

            EntryType.MIKVAH -> {
                mikvah(item)
            }

            EntryType.BEDIKAH, EntryType.MISSED_BEDIKAH -> {}
        }
    }

    private fun shailah(item: Item) {
        val e = item.entry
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
                if (e.aboutBedikah) bloodOnBedikah += cycles.size to item.slot
                if (e.aboutBedikah && ves.bedikahBlood != BedikahBlood.AS_A_SIGHTING &&
                    ves.findingsSetAVest != FindingsSetAVest.NO_VEST
                ) {
                    findings +=
                        Source(
                            e.id,
                            e.at,
                            item.slot,
                            listOf(item.slot),
                            segment,
                            countsForKavua = false,
                            whileStopped = false,
                            cycle = cycles.size,
                            keptOnce = false,
                            place = e.place,
                            lechumraBy =
                                RavQuestion.FINDINGS_SET_A_VEST.takeIf {
                                    ves.findingsSetAVest == FindingsSetAVest.LECHUMRA
                                },
                            fromFindings = true,
                        )
                }
            }
        }
    }

    /** Ordinary vestos from here, within the months after a birth, by [AfterBirth.WHILE_NURSING] (TH 1, 2:8). */
    private fun stoppedNursing(item: Item) {
        if (ves.afterBirth != AfterBirth.WHILE_NURSING) return
        val pause = pauses.lastOrNull() ?: return
        pause.exemptUntil?.let { if (item.slot >= pause.from && item.slot < it) pause.exemptUntil = item.slot }
        nursing?.let { if (item.slot in it) nursing = it.start..<item.slot }
    }

    /** Pauses vestos from [from]: the entry's own onah, or later for a pregnancy counted in months. */
    private fun pause(
        item: Item,
        from: OnahSlot,
    ) {
        if (openPause == null) {
            pausedFromInstant =
                if (from == item.slot) item.entry.at else from.window().start
            pauses += Pause(from)
            segment++
            flags += Flag(FlagKind.PREDICTIONS_PAUSED, item.entry.at, item.entry.id)
        }
    }

    /** The times of an onah [at] a place, by default where the user is now, widened by [OnahTimes]. */
    private fun OnahSlot.window(at: Place = place): OnahWindow {
        var window = clock.onahWindow(dayDate, onah, at)
        val edges = times.edges
        if (onah == Onah.DAY && (edges.dayFromDawn || edges.dayToNightfall)) {
            val day = clock.boundaries(dayDate, at)
            window =
                OnahWindow(
                    if (edges.dayFromDawn) day.dawn else window.start,
                    if (edges.dayToNightfall) day.nightfall else window.end,
                    window.isApproximate || (edges.dayFromDawn && day.dawnIsApproximate),
                )
        }
        val short = OnahTimes.TWELVE_HOURS - (window.end - window.start)
        if (times.twelveHours == Kept.NOT_KEPT || !short.isPositive()) return window
        val start = window.start - short / ONAH_ENDS
        return window.copy(start = start, end = start + OnahTimes.TWELVE_HOURS)
    }

    /** The pause vestos are in now, while the entries are walked. */
    private val openPause: Pause? get() = pauses.lastOrNull()?.takeIf { it.isOpen }

    private fun sighting(
        item: Item,
        setsVestos: Boolean,
    ) {
        val e = item.entry
        val inDoubt = e.type == EntryType.SIGHTING && sep.dayInDoubt(item.moment)
        if (inDoubt) flags += Flag(FlagKind.BEIN_HASHMASHOS_SIGHTING, e.at, e.id)
        // Only where the options part: a first sighting before Rabbeinu Tam's bein hashmashos (BB 14:3 to 4).
        val parts = state == PeriodKind.PERMITTED && !item.moment.isRabbeinuTamBeinHashmashos
        if (inDoubt && parts && sep.sightingAfterSunset == SightingAfterSunset.LATER_DAY) {
            flags += Flag.ask(RavQuestion.SIGHTING_AFTER_SUNSET, e.at, e.id)
        }
        when (state) {
            PeriodKind.PERMITTED -> {
                startCycle(item, isRestart = false, setsVestos = setsVestos)
            }

            PeriodKind.NIDDAH -> {
                val current = cycle!!
                // Days after the period began, that day not counted.
                val days = current.startSlot.dayDate.daysUntil(item.slot.dayDate)
                when {
                    days >= fixed.missingEntriesDays -> {
                        flags += Flag(FlagKind.MISSING_ENTRIES, e.at, e.id)
                        startCycle(item, isRestart = false, setsVestos = setsVestos)
                    }

                    // A flow after a stain, or after a sighting that sets no vest, sets its own: the day the bleeding
                    // begins counts (Code of Jewish Family Purity, p. 66). After a birth it is the birth's flow.
                    current.startType != EntryType.BIRTH && current.startType != EntryType.MISCARRIAGE &&
                        sources.none { it.slot >= current.startSlot && !it.keptOnce } -> {
                        addSource(item, setsVestos)
                    }
                }
                // Otherwise it is part of the same flow and changes nothing.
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
                    startCycle(item, isRestart = false, setsVestos = setsVestos)
                } else {
                    cycle = current.copy(endedBySighting = true)
                    dropMikvahNightQuestions(current)
                    // The day the bleeding begins always counts for vestos (Code of Jewish Family Purity, p. 66).
                    startCycle(item, isRestart = true, setsVestos = setsVestos)
                }
            }
        }
    }

    private fun startCycle(
        item: Item,
        isRestart: Boolean,
        setsVestos: Boolean,
    ) {
        val e = item.entry
        cycle?.let { cycles += it }
        val firstDay = sep.dayOf(item.moment, e.type, isRestart)
        // The hefsek on its earliest day by the setting, after a stain too; after a sighting in the seven days or
        // before the mikvah, the same day (Code of Jewish Family Purity, pp. 25 and 33 to 34).
        val earliest = if (isRestart) firstDay else firstDay.dayNumbered(sep.hefsekEarliestDay.day)
        cycle =
            Cycle(
                startEntryId = e.id,
                startType = e.type,
                start = e.at,
                startDate = e.place.dateOf(e.at),
                startSlot = item.slot,
                isRestart = isRestart,
                firstDay = firstDay,
                earliestHefsekDate = earliest,
                earliestHefsekDeadline = clock.hefsekDeadline(earliest, timesPlace(e.at, e.place)),
            )
        state = PeriodKind.NIDDAH
        begin(PeriodKind.NIDDAH, e.at, Reason.FromEntry(e.id, e.type))
        addSource(item, setsVestos)
    }

    /** Sets vestos from [onset], the start of a flow, unless it sets none. */
    private fun addSource(
        onset: Item,
        setsVestos: Boolean,
    ) {
        val e = onset.entry
        if (!setsVestos || !e.countsForVestos) return
        val pause = openPause?.takeIf { onset.slot in it }
        val stopped = pause != null && (!awaitingResume || pause.exemptUntil.let { it != null && onset.slot < it })
        if (stopped) {
            // Its vestos are kept, so they are not shown as paused.
            pausedFromInstant = null
        } else if (pause != null) {
            // The first period after a birth or miscarriage resumes vestos; its interval from a sighting while
            // they were stopped counts, as that one was an irregular period (Code of Jewish Family Purity, p. 75).
            pause.until = onset.slot
            pausedFromInstant = null
            awaitingResume = false
        }
        val origins = mutableListOf(onset.slot)
        // Bein hashmashos is night for vestos (Bneh Beisecha 9:2), unless the setting keeps both onahs.
        if (onset.moment.isBeinHashmashos && ves.beinHashmashosSighting == BeinHashmashosSighting.BOTH_ONAHS) {
            origins += if (onset.slot.onah == Onah.NIGHT) onset.slot.plusOnahs(-1) else onset.slot.plusOnahs(1)
        }
        // A sighting while vestos are stopped counts only as an irregular period (Code of Jewish Family Purity,
        // p. 75); blood on a bedikah is kept once, outside every pattern.
        val keptOnce = e.type == EntryType.SHAILAH && ves.bedikahBlood == BedikahBlood.KEEP_THAT_ONAH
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
                cycles.size,
                keptOnce,
                e.place,
                lechumraAfterBirth,
            )
    }

    private fun hefsek(item: Item) {
        val e = item.entry
        val current = cycle
        if (state == PeriodKind.PERMITTED || current == null) {
            flags += Flag(FlagKind.HEFSEK_NOT_EXPECTED, e.at, e.id)
            return
        }
        val day = item.moment.entryDate(EntryType.HEFSEK)
        if (item.moment.onah == Onah.NIGHT) {
            // After the night began: it is already the next Hebrew day, and after that day's deadline.
            flags += Flag(FlagKind.HEFSEK_AFTER_DEADLINE, e.at, e.id)
        } else if (e.at > clock.hefsekDeadline(day, e.place)) {
            // The day onah ends at sunset, so this is between candle lighting and sunset.
            flags += Flag(FlagKind.HEFSEK_AFTER_CANDLE_LIGHTING, e.at, e.id)
        }
        if (day < current.earliestHefsekDate) {
            flags += Flag(FlagKind.HEFSEK_TOO_EARLY, e.at, e.id)
            return
        }
        // Another hefsek after the first: she counts anew from it (Code of Jewish Family Purity, p. 33).
        if (state != PeriodKind.NIDDAH) flags += Flag(FlagKind.HEFSEK_AGAIN, e.at, e.id)
        // A missed day 1 starts the count a day later; a missed last day adds one (BB 16:1 to 2; rav question 16), or
        // by the setting starts the seven days again (TH 2, 13:5).
        var first = day.plusDays(1)
        var last: LocalDate
        // Day 1 or the last that counted as missed for bedikos not in their time, by the number it had then.
        val countedAsMissed = mutableMapOf<LocalDate, Int>()

        fun skip(
            date: LocalDate,
            number: Int,
        ) {
            if (date in overUncounted) countedAsMissed[date] = number
        }
        while (true) {
            while (first in missedDays) {
                skip(first, 1)
                first = first.plusDays(1)
            }
            last = first.plusDays(fixed.cleanDays - 1)
            if (sep.missedBedikahDay == MissedBedikahDay.ADD_A_DAY) {
                while (last in missedDays) {
                    skip(last, fixed.cleanDays)
                    last = last.plusDays(1)
                }
            }
            if (last !in missedDays) break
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
        while (evening < sevenDays.last().plusDays(MAX_MOVE_DAYS)) {
            val (kind, questions) = mikvahNightMove(evening, timesAt, inItsTime = evening == sevenDays.last()) ?: break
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
        if (tishaBavStays(nightDay)) {
            flags += Flag(FlagKind.TISHA_BAV_ON_MIKVAH_NIGHT, mikvahNight, e.id)
        }
        if (night.isApproximate) flags += Flag(FlagKind.APPROXIMATE_TIME, mikvahNight, e.id)
        // A visitor, her hefsek in Israel and mikvah night abroad or the other way, near Yom Tov that is kept on one
        // side only (rav question 29).
        val visitor = clock.inIsrael(e.place) != clock.inIsrael(timesAt)
        if (visitor && listOf(nightDay.date, nightDay.date.plusDays(-1)).any(clock::yomTovOnOneSideOnly)) {
            flags += Flag.ask(RavQuestion.YOM_TOV_FOR_A_VISITOR, e.at, e.id)
        }
        val dayEnd = daySeven(sevenDays, timesAt)
        val sevenDaysEnd = dayEnd.nightfall
        dropMikvahNightQuestions(current)
        // Nightfall ending day 7 sooner here, in another time zone, than at the hefsek's place: ask a rav (BB 18:10).
        val atHefsek = daySeven(sevenDays, e.place)
        val approximate = dayEnd.isApproximate || atHefsek.isApproximate
        if (soonerOnAnotherClock(timesAt, sevenDaysEnd, e.place, atHefsek.nightfall, approximate)) {
            flags += Flag(FlagKind.SEVEN_DAYS_END_SOONER_HERE, sevenDaysEnd, e.id)
        }
        cycle =
            current.copy(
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
                preparation = preparation(night.date, timesAt),
            )
        state = PeriodKind.SEVEN_DAYS
        begin(PeriodKind.SEVEN_DAYS, e.at, Reason.FromEntry(e.id, e.type))
        pendingBeforeMikvah = mikvahNight
    }

    /**
     * Why mikvah night cannot be the night after [evening], and the open questions whose stricter side moved it: a fast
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
        val ontoYomTov = !inItsTime && night.yomTov != null && sep.movedOntoYomTov == MovedOntoYomTov.MOVES
        val blocking = blockedNights?.get(OnahSlot.nightAfter(evening))
        return when {
            night.isTishaBav && night.isTishaBavPutOff && !tishaBavStays(night) -> {
                FlagKind.MIKVAH_NIGHT_MOVED to listOf(RavQuestion.TISHA_BAV_PUT_OFF)
            }

            night.isYomKippur || (night.isTishaBav && !tishaBavStays(night)) || afterRestDay -> {
                FlagKind.MIKVAH_NIGHT_MOVED to emptyList()
            }

            // A Yom Tov night a vest's onah keeps her from anyway asks no question 17.
            blocking != null -> {
                FlagKind.MIKVAH_NIGHT_MOVED_FOR_ONAH to blockingQuestions(blocking)
            }

            ontoYomTov -> {
                FlagKind.MIKVAH_NIGHT_MOVED to listOf(RavQuestion.MOVED_ONTO_YOM_TOV)
            }

            else -> {
                null
            }
        }
    }

    /** The notes and questions about a mikvah night [cycle]'s hefsek set, which a later hefsek or a sighting cancelled. */
    private fun dropMikvahNightQuestions(cycle: Cycle) {
        // Each note about the night is at or after the end of the seven days, the first evening it could have been.
        val from = cycle.sevenDaysEnd ?: return
        flags.removeAll { it.entryId == cycle.hefsekId && (it.question != null || it.at >= from) }
    }

    /** A Tisha B'Av put off from Shabbos keeps mikvah night, with a note, by the setting (DT p. קעא). */
    private fun tishaBavStays(night: CalendarDay): Boolean =
        night.isTishaBavPutOff && sep.tishaBavPutOff == TishaBavPutOff.ASK_RAV

    /**
     * Tevilah on Shabbos or Yom Tov night stays in its time (YD 197:2); before the night after one she prepares in
     * daylight (Code of Jewish Family Purity, p. 41). Both on the last weekday before; Yom Kippur nights move.
     */
    private fun preparation(
        evening: LocalDate,
        place: Place,
    ): MikvahPreparation? {
        val night = clock.calendarDayOfNightAfter(evening, place)
        val holy = if (night.isRestDay) night.takeUnless { it.isYomKippur } else clock.restDayEndingOn(evening, place)
        val after = !night.isRestDay
        // After Shabbos or Yom Tov she may prepare that night, by the setting (SA 199:4).
        if (holy == null || (after && sep.mikvahNightAfterRestDay == MikvahNightAfterRestDay.PREPARE_THAT_NIGHT)) {
            return null
        }
        var eve = evening
        while (clock.calendarDay(eve, place).isRestDay) eve = eve.plusDays(-1)
        return MikvahPreparation(eve, yomTov = holy.yomTov != null, after = after)
    }

    /** The times of day 7 of [sevenDays] at [at], whose nightfall ends them. */
    private fun daySeven(
        sevenDays: List<LocalDate>,
        at: Place,
    ): DayBoundaries = clock.boundaries(sevenDays.last(), at)

    /**
     * Whether [here] at [hereAt] comes before [there] at [thereAt] on another clock, neither a fallback: the case to ask
     * a rav (ADRs 0082, 0084). Clocks compare by UTC offset: two zones on one clock are one.
     */
    private fun soonerOnAnotherClock(
        hereAt: Place,
        here: Instant,
        thereAt: Place,
        there: Instant,
        approximate: Boolean,
    ): Boolean = !approximate && here < there && hereAt.timeZone.offsetAt(here) != thereAt.timeZone.offsetAt(here)

    /** The same spot for the times: a label is display only. */
    private fun Place.sameSpot(other: Place): Boolean = copy(label = null) == other.copy(label = null)

    /** Where the times of a cycle begun at [start] go: where this phone is for the open one, else [recorded]. */
    private fun timesPlace(
        start: Instant,
        recorded: Place,
    ): Place = if (openFrom != null && start >= openFrom) place else recorded

    private fun mikvah(item: Item) {
        val e = item.entry
        val current = cycle
        if (state == PeriodKind.PERMITTED || current == null) {
            flags += Flag(FlagKind.MIKVAH_NOT_EXPECTED, e.at, e.id)
            return
        }
        // Before mikvah night it is asked about; before nightfall after day 7 where she immersed, or with no hefsek,
        // it is no tevilah and changes nothing (Code of Jewish Family Purity, pp. 36 and 50; ADR 0082).
        val counts = current.sevenDays.isNotEmpty() && e.at >= daySeven(current.sevenDays, e.place).nightfall
        if (!counts || current.mikvahNight.let { it == null || e.at < it }) {
            flags += Flag(FlagKind.MIKVAH_EARLY, e.at, e.id)
        }
        if (!counts) return
        current.hefsekId?.let { mikvahsAt[it] = e.place }
        if (current.mikvahNightHeld) flags += Flag(FlagKind.MIKVAH_WITH_SHAILAH_PENDING, e.at, e.id)
        pendingBeforeMikvah = null
        lastMikvahDate = item.slot.dayDate
        cycles += current.copy(mikvahId = e.id, mikvahAt = e.at, mikvahDay = item.slot.dayDate)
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

    // ---- Vestos ------------------------------------------------------------------------------------------

    /** Each period's flow, from its first onah through the day of its hefsek (or the earliest hefsek day). */
    private val flows: List<ClosedRange<OnahSlot>> by lazy {
        cycles.map { c ->
            val lastDay = c.hefsekDate ?: c.earliestHefsekDate
            c.startSlot..OnahSlot(lastDay, Onah.DAY)
        }
    }

    /** Whether [slot] falls in the flow of a period that began after [after] and before it, so was never tested. */
    private fun duringLaterFlow(
        slot: OnahSlot,
        after: OnahSlot,
    ): Boolean = flows.any { slot > it.start && slot <= it.endInclusive && it.start > after }

    /** The flow before the [j]th source, unless a pause comes between; blood on a bedikah is counted from none. */
    private fun List<Source>.previousOf(j: Int): Source? =
        subList(0, j).lastOrNull { !it.keptOnce }?.takeIf { it.segment == this[j].segment }

    /** The interval in days from the source before the [j]th, both counted (p. 65); null across a pause. */
    private fun List<Source>.daysAt(j: Int): Int? = previousOf(j)?.slot?.dayDate?.dayNumberOn(this[j].slot.dayDate)

    /** The haflagah interval before the [j]th source, in days or in onahs by [VestosRules.haflagahCount]. */
    private fun List<Source>.intervalAt(j: Int): Int? {
        val previous = previousOf(j) ?: return null
        if (!inOnahs) return daysAt(j)
        return countStart(previous)?.onahNumberOn(this[j].slot)?.takeIf { it > 0 }
    }

    private val inOnahs get() = ves.haflagahCount == HaflagahCount.ONAHS_FROM_END_OF_FLOW

    /** The first night after the hefsek of [s]'s period, from which onahs are counted; null before its hefsek. */
    private fun countStart(s: Source): OnahSlot? =
        (cycles + listOfNotNull(cycle))
            .lastOrNull { it.startSlot <= s.slot }
            ?.hefsekDate
            ?.let { OnahSlot(it.plusDays(1), Onah.NIGHT) }

    /** The onah numbered [interval] in a count from [s]: in days from [origin], or in onahs from its hefsek. */
    private fun afterInterval(
        s: Source,
        origin: OnahSlot,
        interval: Int,
    ): OnahSlot? {
        if (!inOnahs) return OnahSlot(origin.dayDate.dayNumbered(interval), origin.onah)
        return countStart(s)?.onahNumbered(interval)
    }

    /** Onah slots with their reasons, in the order the reasons were found. */
    private fun projectVestos(
        from: LocalDate,
        to: LocalDate,
        kavuahs: KavuaResult,
    ): Map<OnahSlot, MutableList<Reason>> {
        val found = LinkedHashMap<OnahSlot, MutableList<Reason>>()
        val last = OnahSlot(to.plusDays(PROJECTION_MARGIN_DAYS), Onah.DAY)
        // An onah since the last period that still awaits its required bedikah keeps her separated into the range.
        val held = cycles.lastOrNull()?.startSlot
        val first = listOfNotNull(OnahSlot(from.plusDays(-PROJECTION_MARGIN_DAYS), Onah.NIGHT), held).min()

        fun put(
            at: OnahSlot,
            why: Reason,
        ) {
            if (at in first..last) found.getOrPut(at) { mutableListOf() } += why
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
        // The onahs before onah beinonis that rav question 11 keeps, with the period that set each.
        val dayBeforeFor = LinkedHashMap<OnahSlot, Source>()
        for ((i, s) in sources.withIndex()) {
            // Vestos that belong to the latest period end when the next period begins; blood on a bedikah keeps its
            // own through the flow that follows it (THK 2:8).
            val until = sources.subList(i + 1, sources.size).firstOrNull { !s.keptOnce || it.cycle != s.cycle }?.slot

            fun keep(slot: OnahSlot) = until == null || slot <= until

            // A sighting while vestos are stopped keeps its own vestos through the pause; no kavua applies to it.
            val paused: (OnahSlot) -> Boolean = if (s.whileStopped) ({ false }) else ::isPaused
            val lead = leads[i]
            val interval = sources.intervalAt(i)
            if (!s.keptOnce) {
                val wasExempt = longCycles.exempt
                longCycles.add(sources.daysAt(i))
                // A pause ends the exemption, the stricter side (rav question 25).
                if (wasExempt && sources.daysAt(i) == null) {
                    flags += Flag.ask(RavQuestion.LONG_CYCLES_AFTER_A_PAUSE, s.at, s.id)
                }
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
                    ves.besideKavua == BesideKavua.STRAY_KEPT || cancelling.none { it.cancelsAt(slot) }
                }
            // A pregnancy entered before the next period: onah beinonis on its later days too (DT p. 84).
            val pregnant = pregnancies.any { it > s.slot && keep(it) }
            val alsoDays = ves.beinonisInEarlyPregnancy.alsoDays.takeIf { pregnant } ?: IntArray(0)

            // Onah beinonis, except while a kavua that cancels it is in effect: from the day such a kavua is set
            // aside, it is kept for the current period too (Code of Jewish Family Purity, p. 74).
            fun keepBeinonis(slot: OnahSlot) = keep(slot) && cancelling.none { it.cancelsAt(slot) }
            if (!longCycles.exempt && !s.keptOnce) {
                for (o in s.origins) {
                    val early = alsoDays.map { Reason.OnahBeinonis(s.id, o, it, byDate = false) }
                    val days =
                        (beinonisDays(s.id, o) + early).map { reason ->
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
                        // Kept after a night onset, the stricter side (Taharas Yisrael 189:6; rav question 11).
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
                for (o in if (inOnahs) listOf(s.slot) else s.origins) {
                    val slot = afterInterval(s, o, n) ?: continue
                    val reason = Reason.Haflagah(s.id, o, n, inOnahs)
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
                    (ves.yomHachodeshAfterNewFlow == YomHachodeshAfterNewFlow.KEPT_ONCE || keep(slot))
            if (!longCycles.haflagahOnly) {
                for (o in s.origins) {
                    // The next 30th past more than one month without it (rav question 12).
                    if (ves.yomHachodeshMissingDay == MissingMonthDay.BOTH_AND_NEXT_30TH &&
                        sameDayInMonthsAfter(o.dayDate).takeWhile { it == null }.count() > 1
                    ) {
                        flags += Flag.ask(RavQuestion.NEXT_THIRTIETH, s.at, s.id)
                    }
                    for ((target, moved) in sameDateNextMonth(o.dayDate)) {
                        val slot = OnahSlot(target, o.onah)
                        if (keepHachodesh(slot)) add(slot, Reason.YomHachodesh(s.id, o, moved), paused, lead)
                        // A date she was already niddah on, from a later flow, was never tested: kept once more
                        // (Code of Jewish Family Purity, pp. 85 and 91).
                        if (ves.yomHachodeshDuringFlow == Kept.NOT_KEPT ||
                            !duringLaterFlow(slot, after = s.slot)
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
        for (f in findings) {
            for (k in kavuahs.set.filter { it.pattern.fromFindings }) {
                val later = if (k.pattern.lechumra) findings else findings + afterFindings
                val until = later.filter { it.slot > f.slot }.minOfOrNull { it.slot }
                val n = k.nextInterval[f.slot] ?: continue
                val slot = k.after(f, n) ?: continue
                if ((until == null || slot <= until) &&
                    k.inEffectAt(slot)
                ) {
                    add(slot, k.reason(n, f.slot), ::isPaused, 0)
                }
            }
        }

        // Kavuahs that repeat on the calendar: every expected date from the one that set them until uprooted.
        for (k in kavuahs.set) {
            for (slot in k.repeats) {
                if (slot > last) break
                val lead = leads.getOrElse(sources.indexOfLast { it.slot < slot }) { 0 }
                // Not while it waits for the months after a birth to end, nor after them if set within them, nor in
                // them unless set there.
                val paused = { at: OnahSlot -> datesPaused(at, k) || !k.inEffectAt(at) }
                add(slot, k.reason(0, slot), paused, lead)
            }
        }
        // The question only where its answer changes something: no other vest keeps that onah.
        for ((slot, s) in dayBeforeFor) {
            if (found[slot]?.all { it is Reason.OrZarua && it.of is Reason.OnahBeinonis } == true) {
                flags += Flag.ask(RavQuestion.ONAH_BEFORE_BEINONIS, s.at, s.id)
            }
        }
        return found
    }

    /**
     * Per source, the onahs kept before its vestos: after periods in a row with blood on a bedikah a few onahs before,
     * the most of those, until as many come without as uproot a vest kavua (THK 2:8; the end inferred, THK 16:8).
     */
    private fun bedikahLeads(): IntArray {
        val leads = IntArray(sources.size)
        val inARow = ves.bedikahBlood.leadPeriods ?: return leads
        val onahs = ves.bedikahBlood.leadOnahs ?: return leads
        val gaps = ArrayDeque<Int>()
        var without = 0
        var lead = 0
        for ((i, s) in sources.withIndex()) {
            if (s.keptOnce) continue
            val gap =
                bloodOnBedikah
                    .lastOrNull { (cycle, slot) -> cycle == s.cycle && slot < s.slot }
                    // How many onahs before the flow's own onah: 1 for the one just before it.
                    ?.let { (s.slot.index - it.second.index).toInt() }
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

    /** Whether [reason] has an Or Zarua onah, [carriedOver] for one carried on; onah beinonis's setting places its. */
    private fun hasOrZarua(
        reason: Reason,
        carriedOver: Boolean = false,
    ): Boolean {
        if (carriedOver && ves.orZaruaCarriedOver == Kept.NOT_KEPT) return false
        return reason is Reason.OnahBeinonis ||
            when (ves.orZaruaFor) {
                OrZaruaFor.EVERY_VEST -> true
                OrZaruaFor.KAVUA_ONLY -> reason is Reason.KavuaOnah
                OrZaruaFor.NONE -> false
            }
    }

    /** The days of onah beinonis after sighting [sightingId] in [o], each counted from it, day 1 included. */
    private fun beinonisDays(
        sightingId: String,
        o: OnahSlot,
    ): List<Reason.OnahBeinonis> {
        fun day(n: Int) = Reason.OnahBeinonis(sightingId, o, n, byDate = false)
        // A month that lacks the date keeps both days around it (yom hachodesh's missing-day setting is its own).
        val date =
            (dateNextMonth(o.dayDate)?.let(::listOf) ?: aroundMissingDate(o.dayDate))
                .map { Reason.OnahBeinonis(sightingId, o, o.dayDate.dayNumberOn(it), byDate = true) }
        val first = day(fixed.beinonisDay)
        val second = day(fixed.beinonisSecondDay)
        return when (ves.onahBeinonisDays) {
            BeinonisDays.DAYS_30_AND_31 -> {
                listOf(first, second)
            }

            BeinonisDays.DAY_30 -> {
                listOf(first)
            }

            BeinonisDays.DAY_31 -> {
                listOf(second)
            }

            BeinonisDays.DAY_31_AND_30_AFTER_SHORT_MONTH -> {
                listOfNotNull(first.takeIf { clock.hebrewDate(o.dayDate).monthLength == SHORT_MONTH }, second)
            }

            BeinonisDays.DATE_ONLY -> {
                date
            }

            BeinonisDays.DAY_30_AND_DATE -> {
                listOf(first) + date.filter { it.day != first.day }
            }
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

    /** Whether onah beinonis is set aside for long cycles, from the intervals in days so far. */
    private inner class LongCycleTracker {
        private val recent = ArrayDeque<Int>()
        var exempt = false
            private set

        /** Yom hachodesh is set aside with onah beinonis, leaving the haflagah alone. */
        val haflagahOnly: Boolean get() = exempt && ves.onahBeinonisLongCycles == LongCycles.THREE_AWAY_HAFLAGAH_ONLY

        fun add(days: Int?) {
            val inARow = ves.onahBeinonisLongCycles.cycles
            if (days == null) recent.clear() else recent.addLast(days)
            if (inARow != null && recent.size > inARow) recent.removeFirst()
            val full = recent.size == inARow
            val first = fixed.beinonisDay

            // Exempt after enough in a row past [day], until as many come back by it.
            fun afterRunPast(day: Int) = full && if (exempt) recent.any { it > day } else recent.all { it > day }
            exempt =
                when (ves.onahBeinonisLongCycles) {
                    LongCycles.ALWAYS_KEPT -> {
                        false
                    }

                    LongCycles.AFTER_THREE_LONG -> {
                        afterRunPast(fixed.beinonisSecondDay)
                    }

                    // YT 189:1, from day 31; when it ends is not stated, so as the option above (ADR 0044).
                    LongCycles.AFTER_THREE_PAST_30 -> {
                        afterRunPast(first)
                    }

                    // Far enough from day 30, all on one side.
                    LongCycles.TWO_DAYS_AWAY, LongCycles.THREE_AWAY_HAFLAGAH_ONLY -> {
                        val away = ves.onahBeinonisLongCycles.daysAway
                        full && away != null && (recent.all { it <= first - away } || recent.all { it >= first + away })
                    }
                }
        }
    }

    // ---- Vest kavua -------------------------------------------------------------------------------------

    /** A pattern the engine keeps: accepted by the user, or set by itself. */
    private inner class SetKavua(
        val pattern: KavuaPattern,
        val setSlot: OnahSlot,
        val setAt: Instant,
        val automatic: Boolean,
        val cancelsOnahBeinonis: Boolean,
    ) {
        /** For intervals: the interval expected after each source while in effect. */
        val nextInterval = LinkedHashMap<OnahSlot, Int>()

        /** For calendar patterns: every expected onah, from the one after the setting sighting, until uprooted. */
        val repeats = mutableListOf<OnahSlot>()

        /** The periods on it: the one that set it, and each that came on it while it was in effect. */
        val hits = mutableSetOf(setSlot)

        /** Where its misses set it aside, each until a period on it brought it back, if one did. */
        val aside = mutableListOf<Stretch>()

        /** Set by sightings in the months after a birth (rav question 19): kept in them too. */
        val withinBirthMonths get() = pattern.lechumraBy == RavQuestion.KAVUA_WITHIN_24_MONTHS

        /** Set within the months after the birth [pause] stops vestos for, and so kept in them. */
        fun setWithin(pause: Stretch): Boolean = withinBirthMonths && setSlot in pause

        /** Its onahs that passed with no period and no bedikah, which did not count toward uprooting it. */
        val unchecked = mutableListOf<OnahSlot>()

        /**
         * Whether it keeps onah beinonis off on [slot]: not after a pass with no bedikah and no period on it since,
         * when whether it still stands is in doubt, so both are kept (rav question 8).
         */
        fun cancelsAt(slot: OnahSlot): Boolean = cancelsOnahBeinonis && inEffectAt(slot) && !inDoubtAt(slot)

        /** Whether a pass with no bedikah, and no period on it since, leaves it in doubt on [slot] (question 8). */
        fun inDoubtAt(slot: OnahSlot): Boolean =
            unchecked.any { pass -> pass < slot && hits.none { it > pass && it <= slot } }

        /** From the pregnancy to the end of the months after a birth, a kavua set before waits (DT p. 94). */
        val waits: List<Stretch> =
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
         * For intervals: the onah numbered [interval] from [s], in the kavua's own onah, where every period on it
         * must fall (Code of Jewish Family Purity, p. 80).
         */
        fun after(
            s: Source,
            interval: Int,
        ): OnahSlot? = afterInterval(s, OnahSlot(s.slot.dayDate, pattern.onah), interval)

        fun setAside(from: OnahSlot) {
            aside += Stretch(from)
        }

        /** Kept only lechumra, it gives way from [from] to the same vest kavua in full. */
        var gaveWay = false

        fun giveWay(from: OnahSlot) {
            setAside(from)
            gaveWay = true
        }

        fun bringBack(at: OnahSlot) {
            aside.last().until = at
        }

        fun toKavua() =
            Kavua(
                pattern,
                automatic,
                cancelsOnahBeinonis,
                setAt,
                uprootedAt?.window()?.start,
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
    }

    private class KavuaResult(
        val set: List<SetKavua>,
        val suggestions: List<KavuaPattern>,
    )

    /** Finds every pattern, then keeps those accepted or set by themselves and offers the rest. */
    private fun findKavuahs(): KavuaResult {
        if (sources.isEmpty() && findings.isEmpty()) return KavuaResult(emptyList(), emptyList())
        val kavuaSources = sources.filter { it.countsForKavua }
        // With sightings in the months after a birth, which set a vest kavua only lechumra by the setting.
        val withBirthMonths = sources.filter { it.countsForKavua || it.lechumraBy != null }
        val withinMonths =
            if (withBirthMonths.size == kavuaSources.size) {
                emptyList()
            } else {
                findPatterns(withBirthMonths).filter { it.first.lechumraBy == RavQuestion.KAVUA_WITHIN_24_MONTHS }
            }
        val patterns =
            (
                findPatterns(
                    kavuaSources,
                    notify = true,
                ) + withinMonths + findPatterns(findings)
            ).sortedBy { it.second.slot }
        val decisions = settings.kavuaDecisions.associateBy { it.key }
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
                    pattern.fromFindings && pattern.lechumra && pattern.kind.byInterval -> findings

                    pattern.fromFindings -> (findings + kavuaAfterFindings).sortedBy { it.slot }

                    k.withinBirthMonths -> withBirthMonths

                    else -> kavuaSources
                }
            follow(k, over, replacedAt)
            // A kavua set in the months after a birth holds only within them (DT p. 94).
            for (p in pauses) {
                val end = p.kavuaUntil ?: continue
                if (k.setSlot >= p.from && k.setSlot < end && k.inEffectAt(end)) k.setAside(end)
            }
            // The same vest kavua already in effect (a broken run that started again) is not set twice; one kept only
            // lechumra gives way to it once it is kavua in full.
            val twins = set.filter { it.pattern.sameVesesAs(pattern) && it.inEffectAt(setSource.slot) }
            when {
                twins.any { !it.pattern.lechumra || pattern.lechumra } -> {}

                kept(pattern, decision) -> {
                    twins.forEach { it.giveWay(setSource.slot) }
                    set += k
                    // A flow in the period a finding began is that finding's, not a period off the pattern.
                    flagOffPattern(
                        k,
                        if (pattern.fromFindings) kavuaAfterFindings else kavuaSources,
                    )
                    pattern.lechumraBy?.let { flags += Flag.ask(it, k.setAt) }
                    // Each pass with no bedikah raises rav question 8.
                    for (onah in k.unchecked) {
                        flags +=
                            Flag.ask(RavQuestion.UPROOTING_WITHOUT_BEDIKAH, onah.window().end)
                    }
                }

                decision == null && !k.uprootedBy(known) -> {
                    suggestions += pattern
                }
            }
        }
        // A day-of-week pattern whose interval is already a fixed haflagah adds nothing to suggest.
        val shown =
            suggestions.filterNot { p ->
                p.kind == KavuaKind.DAY_OF_WEEK && set.any { !it.uprootedBy(known) && it.pattern.keepsTheDaysOf(p) }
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
     * after one time unless another kavua came between (Code of Jewish Family Purity, pp. 74-75, 81).
     */
    private fun follow(
        k: SetKavua,
        kavuaSources: List<Source>,
        replacedAt: List<OnahSlot>,
    ) {
        val p = k.pattern
        val start = kavuaSources.indexOfFirst { it.slot == k.setSlot }
        var misses = 0

        fun comesBack(at: OnahSlot): Boolean = p.kind.simple && replacedAt.none { it <= at }

        /**
         * Counts a miss of [onah]; with enough of them, sets the kavua aside after it and says so. By the setting, a pass
         * counts only with a bedikah during it (rav question 8), and one without is noted for her to say.
         */
        fun miss(onah: OnahSlot): Boolean {
            // A pass she may have seen on, unchecked, starts the count of misses again, the stricter side.
            if (!checked(onah)) {
                k.unchecked += onah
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

        fun hit(at: OnahSlot) {
            if (k.uprootedAt != null) k.bringBack(at)
            k.hits += at
            misses = 0
        }
        when {
            p.kind.byInterval -> {
                // The interval expected next: fixed, or growing by the step with each match.
                var expected = if (p.kind == KavuaKind.HAFLAGAH) p.value else p.value + p.step * fixed.kavuaTimes
                var last = kavuaSources[start]
                k.nextInterval[k.setSlot] = expected
                for (j in start + 1 until kavuaSources.size) {
                    val s = kavuaSources[j]
                    if (k.waitsAt(s.slot)) continue
                    val due = kavuaSources.previousOf(j)?.let { k.after(it, expected) }
                    val on = s.slot == due
                    when {
                        k.uprootedAt != null -> {
                            if (on && comesBack(s.slot)) hit(s.slot) else continue
                        }

                        due == null -> {}

                        on -> {
                            hit(s.slot)
                            if (p.kind == KavuaKind.DILUG_HAFLAGAH) expected += p.step
                        }

                        // A period before the kavua's onah, even on its day, never reached it (p. 82).
                        s.slot < due -> {}

                        // Missed when its onah passed.
                        else -> {
                            if (miss(due)) continue
                        }
                    }
                    if (expected > 0) k.nextInterval[s.slot] = expected
                    last = s
                }
                // Its next onah, passed with no period entered: with no bedikah in it, in doubt now (question 8); else,
                // with one miss to go, it sets it aside.
                val next = k.after(last, expected)
                if (next != null && k.uprootedAt == null && !isPaused(next, k)) {
                    if (!checked(next)) {
                        k.unchecked += next
                    } else if (misses + 1 >= fixed.uprootingMisses) {
                        k.setAside(next.plusOnahs(1))
                    }
                }
            }

            else -> {
                var slot = k.setSlot
                // Far past the last period entered, or the months after a birth when a kavua of a date returns.
                val horizon = listOfNotNull(known, pauses.lastOrNull()?.datesFrom).max().dayDate
                repeat(MAX_REPEATS) {
                    val prev = slot
                    val nextDate = nextExpected(p, slot.dayDate) ?: return
                    slot = OnahSlot(nextDate, p.onah)
                    val on = kavuaSources.any { it.slot == slot }
                    when {
                        k.uprootedAt != null -> {
                            // Nothing after the last entry can bring it back.
                            if (slot > known) return
                            if (on && comesBack(slot)) hit(slot) else return@repeat
                        }

                        // Nothing on it counts while it waits for the months after a birth to end (DT p. 94).
                        k.waitsAt(slot) -> {}

                        on -> {
                            hit(slot)
                        }

                        // Not tested while vestos are stopped (SA 189:34), nor while she was still niddah from a
                        // period that came early, when such a date is carried (p. 91).
                        datesPaused(slot, k) -> {}

                        duringLaterFlow(slot, after = k.setSlot) -> {}

                        // She keeps the onah of the miss that sets it aside: at once on its first date after the
                        // months after a birth (DT p. 94).
                        else -> {
                            if (k.waitsAt(prev)) misses = fixed.uprootingMisses - 1
                            miss(slot)
                        }
                    }
                    k.repeats += slot
                    if (slot.dayDate > horizon.plusDays(REPEAT_AHEAD_DAYS)) return
                }
            }
        }
    }

    /**
     * Whether [onah] passing counts toward uprooting: by the setting, only with a bedikah in it; a later one is for the
     * rav (BB 11:9 n. יח, n. כ). One not over by the latest entry of any kind is taken as checked, as projected.
     */
    private fun checked(onah: OnahSlot): Boolean {
        if (ves.kavuaUprooting == KavuaUprooting.BY_ITSELF || onah >= checkNotNull(entered)) return true
        // Each bedikah in the onah as kept where it was recorded (ADR 0082).
        return bedikahEntries.any { b -> onah.window(b.place).let { w -> b.at in w.start..<w.end } }
    }

    /** The next date a calendar pattern expects after [date], the last one it expected or the one that set it. */
    private fun nextExpected(
        p: KavuaPattern,
        date: LocalDate,
    ): LocalDate? =
        when (p.kind) {
            KavuaKind.YOM_HACHODESH -> {
                nextMonthDate(date)
            }

            KavuaKind.SIRUG -> {
                monthDates(date).elementAt(p.step)
            }

            KavuaKind.DAY_OF_WEEK -> {
                date.plus(p.value, DateTimeUnit.WEEK)
            }

            // A stepping date carries on past the end of the month into the next.
            KavuaKind.DILUG_YOM_HACHODESH -> {
                dilugMonthDate(date)?.plusDays(p.step)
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

    /**
     * Every pattern in [ks], each with the source that completed it; with [notify], the notices they raise too, which
     * only the periods' own may.
     */
    private fun findPatterns(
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
                KavuaPattern(kind, onah, value, step, ids, inOnahs && kind.byInterval, why, set.any { it.fromFindings })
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
            val n = ks.intervalAt(j)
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
            // A weekday vest: from four periods; by the setting from three, kept lechumra until the fourth (BB 30:1;
            // rav question 7).
            val weekdays = ves.weekdayVest.intervals ?: m
            weeksApart(runValue)?.takeIf { !inOnahs }?.let { weeks ->
                fun weekday(
                    intervals: Int,
                    lechumraBy: RavQuestion? = null,
                ) = record(KavuaKind.DAY_OF_WEEK, weeks, 0, ks.subList(runStart, runStart + intervals + 1), lechumraBy)
                if (runLength >= weekdays && weekdays < m) weekday(weekdays, RavQuestion.WEEKDAY_VEST)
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

        // Past a month that has no such day, kept only lechumra by the setting (rav question 12).
        fun pastAShortMonth(chain: List<Source>) =
            RavQuestion.THIRTIETH_PAST_A_SHORT_MONTH.takeIf {
                ves.kavuaPastShortMonth == KavuaPastShortMonth.LECHUMRA &&
                    chain.dropLast(1).any { dateNextMonth(it.slot.dayDate) == null }
            }

        // Day of the month: the same day in each next month that has it; a period on another day between changes
        // nothing (Code of Jewish Family Purity, pp. 71 and 82; past a month without it, ADR 0076).
        chains(KavuaKind.YOM_HACHODESH, 0, ::pastAShortMonth) { periodOn(nextMonthDate(it.slot.dayDate), like = it) }
        // Sirug: the same day every few months, with no period on it in the months between.
        chains(KavuaKind.SIRUG, fixed.sirugMonths) { s ->
            val dates = monthDates(s.slot.dayDate).drop(1).take(fixed.sirugMonths).toList()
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
            val sameDayNext = prev?.let { dilugMonthDate(it.slot.dayDate) }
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

    /** The first day of the Hebrew month after the one containing [date]. */
    private fun nextMonthStart(date: LocalDate): LocalDate =
        hebrewMonthDays(date, clock::hebrewDate).endInclusive.plusDays(1)

    /** Day [day] of the Hebrew month that starts on [first], or null when the month is too short to have it. */
    private fun dayOfMonth(
        first: LocalDate,
        day: Int,
    ): LocalDate? = first.dayNumbered(day).takeIf { day <= clock.hebrewDate(first).monthLength }

    /** The same Hebrew date as [date] a month later, or null when that month is too short to have it. */
    private fun dateNextMonth(date: LocalDate): LocalDate? =
        dayOfMonth(nextMonthStart(date), clock.hebrewDate(date).dayOfMonth)

    /** The 29th and the 1st after it, around the 30th that the month after [date] lacks. */
    private fun aroundMissingDate(date: LocalDate): List<LocalDate> {
        val following = nextMonthStart(nextMonthStart(date))
        return listOf(following.plusDays(-1), following)
    }

    /**
     * The same day of the Hebrew month as [date] in the next month that has it. It always ends: Tishrei, Shevat,
     * Nisan, Sivan and Av have 30 days, so no more than three months of 29 days come in a row.
     */
    private fun nextMonthDate(date: LocalDate): LocalDate = sameDayInMonthsAfter(date).filterNotNull().first()

    /** [nextMonthDate] for a dilug of the date, kept to [DILUG_MONTHS_SEARCHED] months as before ADR 0076. */
    private fun dilugMonthDate(date: LocalDate): LocalDate? =
        sameDayInMonthsAfter(date).take(DILUG_MONTHS_SEARCHED).filterNotNull().firstOrNull()

    /** The same day of the Hebrew month as [date] in each month after it, without end; null where a month lacks it. */
    private fun sameDayInMonthsAfter(date: LocalDate): Sequence<LocalDate?> {
        val day = clock.hebrewDate(date).dayOfMonth
        return generateSequence(nextMonthStart(date), ::nextMonthStart).map { dayOfMonth(it, day) }
    }

    /** [date], then the same day in each next month that has it, by [nextMonthDate], without end. */
    private fun monthDates(date: LocalDate): Sequence<LocalDate> = generateSequence(date, ::nextMonthDate)

    /**
     * The same Hebrew date one month after [date], each with whether it was moved from a missing 30th. Usually one
     * date; when the month lacks it, none to three per [VestosRules.yomHachodeshMissingDay].
     */
    private fun sameDateNextMonth(date: LocalDate): List<Pair<LocalDate, Boolean>> {
        dateNextMonth(date)?.let { return listOf(it to false) }
        val (the29th, the1st) = aroundMissingDate(date).map { it to true }
        return when (ves.yomHachodeshMissingDay) {
            MissingMonthDay.BOTH_AND_NEXT_30TH -> {
                listOf(the29th, the1st, nextMonthDate(date) to false)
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

    /** The whole weeks between two periods [interval] days apart, both days counted (p. 65); null when not whole. */
    private fun weeksApart(interval: Int): Int? =
        (interval - 1).takeIf { it > 0 && it % DateTimeUnit.WEEK.days == 0 }?.div(DateTimeUnit.WEEK.days)

    private fun isPaused(slot: OnahSlot): Boolean = pauses.any { slot in it }

    /** As [isPaused], for the kavua [k]: one set within the months after a birth is not paused by them. */
    private fun isPaused(
        slot: OnahSlot,
        k: SetKavua,
    ): Boolean = pauses.any { slot in it && !k.setWithin(it) }

    /**
     * Whether the vest kavua of a date [k] is stopped on [slot]: it is kept again once the months after a birth end,
     * and one set within them is not stopped by them.
     */
    private fun datesPaused(
        slot: OnahSlot,
        k: SetKavua,
    ): Boolean = pauses.any { slot in it && it.datesFrom.let { end -> end == null || slot < end } && !k.setWithin(it) }

    private fun buildOnahs(
        found: Map<OnahSlot, MutableList<Reason>>,
        rangeStart: Instant,
        rangeEnd: Instant,
    ): List<VesesOnah> =
        found.entries
            .sortedBy { it.key }
            .mapNotNull { (slot, reasons) ->
                val window = slot.window()
                if (window.start >= rangeEnd) return@mapNotNull null
                // Only an onah while she is permitted calls for one, and once a period begins, whether or not it
                // counts for vestos, it no longer matters.
                val before = cycles.lastOrNull { it.start < window.start }
                val permitted = before == null || before.mikvahAt?.let { it < window.end } == true
                val bedikah =
                    bedikahAfter(
                        slot,
                        reasons,
                    ).takeIf { permitted && cycles.none { it.start >= window.start } }
                val needsBedikah = bedikah != null
                // At the start and the end of the onah, by the setting, for onah beinonis (DTH 6:8).
                val bedikos =
                    if (reasons.any { it is Reason.OnahBeinonis && beinonisBedikah(slot, it) }) {
                        ves.beinonisBedikah.count
                    } else {
                        ONE_BEDIKAH
                    }
                // An onah kept before a vest that is also a vest of its own lists that vest first.
                val ordered = reasons.sortedBy { it is Reason.Before }
                VesesOnah(
                    slot = slot,
                    hebrewDate = clock.hebrewDate(slot.dayDate),
                    start = window.start,
                    end = window.end,
                    reasons = ordered,
                    isApproximate = window.isApproximate,
                    startsSoonerHere = startsSoonerHere(slot, window),
                    bedikah = bedikah,
                    bedikos = bedikos,
                    bedikahAt =
                        bedikahEntries
                            .map { it.at }
                            .filter { it >= window.start }
                            .getOrNull(bedikos - 1)
                            ?.takeIf { needsBedikah },
                    bedikahAwaitedUntil = bedikah?.awaitedFor?.let { reminderUntil(slot, window.end + it) },
                )
            }
            // An onah before the range still belongs to it while a required bedikah keeps her separated into it.
            .filter { it.end > rangeStart || (it.heldUntil ?: rangeEnd) > rangeStart }

    /** Until when a reminder bedikah after [slot] is asked for: [aDay] after it, or later by the setting. */
    private fun reminderUntil(
        slot: OnahSlot,
        aDay: Instant,
    ): Instant = ves.reminderBedikahUntil.onahsAfter?.let { maxOf(aDay, slot.plusOnahs(it).window().end) } ?: aDay

    /** Whether [slot], at [window] here, after her latest period, begins sooner on another clock than at its place. */
    private fun startsSoonerHere(
        slot: OnahSlot,
        window: OnahWindow,
    ): Boolean {
        val last = sources.lastOrNull()?.takeIf { slot > it.slot } ?: return false
        val there = slot.window(last.place)
        return soonerOnAnotherClock(
            place,
            window.start,
            last.place,
            there.start,
            window.isApproximate || there.isApproximate,
        )
    }

    /** The onah of the cycle's mikvah night, as the hefsek planned it at its place. */
    private val Cycle.mikvahNightSlot: OnahSlot? get() = mikvahNightDate?.let(OnahSlot::nightAfter)

    /** Day 31 of onah beinonis by count, not by date. */
    private val Reason.OnahBeinonis.isDay31: Boolean get() = !byDate && day == fixed.beinonisSecondDay

    /**
     * The second day of onah beinonis by count, which needs less than its first day or the date: on mikvah night (BB
     * 18:6) and for its bedikah by the setting (BB 11:1). Day 31 alone is one only by the setting (rav question 24).
     */
    private val Reason.OnahBeinonis.isSecondDay: Boolean
        get() {
            val beside30 = beinonisDays(sightingId, from).any { !it.byDate && it.day == fixed.beinonisDay }
            return isDay31 && (beside30 || ves.day31Alone == Day31Alone.LIKE_A_SECOND_DAY)
        }

    /** Whether [reason] keeps her from immersing on its night: a vest's own onah, the night of day 30 (18:5). */
    private fun blocksMikvahNight(reason: Reason): Boolean =
        when (reason) {
            is Reason.OrZarua -> ves.orZaruaOnMikvahNight == OrZaruaOnMikvahNight.KEPT
            is Reason.BedikahOnah -> blocksMikvahNight(reason.of)
            is Reason.OnahBeinonis -> !reason.isSecondDay || sep.day31OnMikvahNight == Day31OnMikvahNight.KEPT
            else -> true
        }

    /** The open question whose stricter side has [reason], an onah on mikvah night, keep her from immersing. */
    private fun stricterBlock(reason: Reason): RavQuestion? =
        when {
            reason is Reason.OrZarua -> RavQuestion.OR_ZARUA_ON_MIKVAH_NIGHT
            reason is Reason.BedikahOnah -> stricterBlock(reason.of)
            reason !is Reason.OnahBeinonis || !reason.isDay31 -> null
            reason.isSecondDay -> RavQuestion.DAY_31_ON_MIKVAH_NIGHT
            else -> RavQuestion.DAY_31_ALONE
        }

    /**
     * The open questions whose stricter side alone keeps her from immersing on a night of [reasons]: none when another
     * of them would anyway, so a notice comes only where the question changes the night.
     */
    private fun blockingQuestions(reasons: List<Reason>): List<RavQuestion> {
        val questions = reasons.filter(::blocksMikvahNight).map(::stricterBlock)
        return if (null in questions) emptyList() else questions.filterNotNull().distinct()
    }

    /** The nights a vest's own onah keeps her from immersing on, from the mikvah night still ahead, if any. */
    private fun blockedNights(kavuahs: KavuaResult): Map<OnahSlot, List<Reason>> {
        val ahead = cycles.lastOrNull()?.takeIf { it.mikvahNightAhead }?.mikvahNightSlot ?: return emptyMap()
        return projectVestos(ahead.dayDate, ahead.dayDate.plusDays(MAX_MOVE_DAYS), kavuahs)
            .filterKeys { it.onah == Onah.NIGHT }
            .mapValues { (_, reasons) -> reasons.filter(::blocksMikvahNight) }
            .filterValues { it.isNotEmpty() }
    }

    /** A bedikah of the seven days after dawn but before sunrise, which counts for no day by the setting (question 15). */
    private fun flagBedikosBeforeSunrise(entries: List<Entry>) {
        if (sep.bedikahFrom != BedikahFrom.SUNRISE) return
        val fromDawn = clock.bedikahDates(entries, BedikahFrom.DAWN)
        // Only where the day has no bedikah that counts, and matters: then the question changes whether it does.
        val counted = bedikahDates.values.countedDays
        for (e in entries) {
            val fromSunrise = bedikahDates[e.id] ?: continue
            // Not for a count a sighting cancelled. It is recorded, so raised whatever she ticks.
            val matters =
                cycles.any {
                    !it.endedBySighting &&
                        it.missingIsRaised(fromSunrise.date, sep.missedMiddleDay, settings.bedikos, recorded = true)
                }
            if (!matters || fromSunrise.date in counted || fromSunrise.tooEarly == null) continue
            if (fromDawn.getValue(e.id).tooEarly == null) {
                flags += Flag.ask(RavQuestion.BEDIKAH_BEFORE_SUNRISE, e.at, e.id)
            }
        }
    }

    /** A note on each mikvah night that falls in an onah, by what the onah is and what the settings do with it. */
    private fun flagOnahsOnMikvahNight(found: Map<OnahSlot, MutableList<Reason>>) {
        for (c in cycles) {
            val night = c.mikvahNight ?: continue
            if (c.endedBySighting) continue
            val reasons = c.mikvahNightSlot?.let(found::get) ?: continue
            val orZarua =
                when (ves.orZaruaOnMikvahNight) {
                    OrZaruaOnMikvahNight.ASK_RAV -> FlagKind.ONAH_ON_MIKVAH_NIGHT
                    OrZaruaOnMikvahNight.WAIVED_AFTER_BEDIKAH -> FlagKind.OR_ZARUA_ON_MIKVAH_NIGHT_BEDIKAH
                    OrZaruaOnMikvahNight.KEPT, OrZaruaOnMikvahNight.WAIVED -> null
                }
            // A vest's onah that stays on mikvah night: apart that night, or a rav is asked, by the setting.
            val onVest =
                sep.vestOnahOnMikvahNight.run {
                    note.takeIf { reasons.any { blocksMikvahNight(it) && (!kavuaOnly || it.ofKavua) } }
                }
            val kinds =
                if (onVest != null) {
                    listOf(onVest)
                } else {
                    listOfNotNull(
                        FlagKind.DAY_31_ON_MIKVAH_NIGHT.takeIf {
                            sep.day31OnMikvahNight == Day31OnMikvahNight.ASK_RAV &&
                                reasons.any { it is Reason.OnahBeinonis && it.isSecondDay }
                        },
                        orZarua?.takeIf { reasons.any { it is Reason.OrZarua } },
                    )
                }
            flags += kinds.map { Flag(it, night, c.hefsekId) }
            // A vest's onah that stays apart on mikvah night by a stricter default: the question for the rav too.
            if (onVest != null) {
                val at = c.hefsekAt ?: night
                flags += blockingQuestions(reasons).map { Flag.ask(it, at, c.hefsekId) }
            }
        }
    }

    /**
     * Onah beinonis and a vest kavua require a bedikah after the onah (SA 189:4; Bneh Beisecha 11:1, 11:12); haflagah
     * and yom hachodesh only remind; Or Zarua needs none.
     */
    private fun bedikahAfter(
        slot: OnahSlot,
        reasons: List<Reason>,
    ): BedikahOnOnah? =
        reasons
            .mapNotNull {
                when (it) {
                    is Reason.OnahBeinonis -> BedikahOnOnah.REQUIRED.takeIf { _ -> beinonisBedikah(slot, it) }
                    is Reason.Haflagah, is Reason.YomHachodesh -> BedikahOnOnah.REMINDER_ONLY
                    else -> BedikahOnOnah.REQUIRED.takeIf { _ -> it is Reason.KavuaOnah }
                }
            }.maxOrNull()

    /** Whether onah beinonis [reason] asks for its bedikah after [slot]. */
    private fun beinonisBedikah(
        slot: OnahSlot,
        reason: Reason.OnahBeinonis,
    ): Boolean {
        val onDay = ves.beinonisBedikahDays == BeinonisBedikahDays.DAYS_30_AND_31 || !reason.isSecondDay
        // Once or twice in the onah kept: the day, or the sighting's onah alone.
        val inOnah =
            ves.beinonisBedikah == BeinonisBedikah.EACH_ONAH || slot.onah == Onah.DAY ||
                ves.onahBeinonisSpan == VestSpan.SIGHTING_ONAH
        return onDay && inOnah
    }

    private companion object {
        /** A Hebrew month of 29 days. */
        const val SHORT_MONTH = 29

        /** An onah's two ends, which share equally what it lacks of [OnahTimes.TWELVE_HOURS]. */
        const val ONAH_ENDS = 2

        /** Two terms in a row, intervals or dates, show a step: the second less the first. */
        const val TERMS_OF_A_STEP = 2

        /** How many nights past the planned one a mikvah night can move. */
        const val MAX_MOVE_DAYS = 7

        /** Days past each end of the range that vestos are projected for, so no onah reaching into it is missed. */
        const val PROJECTION_MARGIN_DAYS = 2

        /** The months a dilug of the date looks ahead: a stand-in, until it takes the very next month (ADR 0076). */
        const val DILUG_MONTHS_SEARCHED = 3

        /** The most dates a kavua of the calendar is followed for, a bound should [REPEAT_AHEAD_DAYS] not end it. */
        const val MAX_REPEATS = 400

        /** How far past the last period entered, or the months after a birth, a kavua of the calendar is followed. */
        const val REPEAT_AHEAD_DAYS = 800
    }
}
