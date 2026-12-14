package app.fortyseah.engine.rules

import app.fortyseah.engine.place.Place
import app.fortyseah.engine.time.CalendarDay
import app.fortyseah.engine.time.HalachicClock
import app.fortyseah.engine.time.HalachicMoment
import app.fortyseah.engine.time.Onah
import app.fortyseah.engine.time.civilDays
import app.fortyseah.engine.time.hebrewMonthDays
import app.fortyseah.engine.time.monthLength
import app.fortyseah.engine.time.plusDays
import app.fortyseah.engine.time.plusHebrewMonths
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlin.time.Instant

/**
 * One per calculation (caches zmanim, not thread-safe). Walks the whole history, since vestos depend on earlier
 * periods; projected onahs take [place]'s times, entries their own.
 */
internal class TimelineCalculator(
    private val settings: HalachicSettings,
    private val place: Place,
    private val clock: HalachicClock = HalachicClock(settings.time),
) {
    private val sep = settings.separation
    private val ves = settings.vestos

    private class Item(
        val entry: Entry,
        val moment: HalachicMoment,
    ) {
        val slot = moment.slot
    }

    /** The onah of the last period entered: what comes after it is known only if nothing more is entered. */
    private val known: OnahSlot get() = sources.last().slot

    /** A period start that sets vestos. */
    private class Source(
        val id: String,
        val at: Instant,
        val slot: OnahSlot,
        val origins: List<OnahSlot>,
        /** Sources in one segment are counted together for haflagah; a pause starts a new segment. */
        val segment: Int,
        /** Looked at when finding a veses kavua. */
        val countsForKavua: Boolean,
        /** Seen while vestos are stopped: it counts only as an irregular period, whose own vestos are kept. */
        val whileStopped: Boolean,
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
         * After a birth, the end of the 24 months: vestos stay stopped until the first period after it, but a vest
         * kavua of a date is expected again from it (Code of Jewish Family Purity, p. 75).
         */
        var exemptUntil: OnahSlot? = null
    }

    private val periods = mutableListOf<Period>()
    private val cycles = mutableListOf<Cycle>()
    private val flags = mutableListOf<Flag>()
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
    private val bedikahs = mutableListOf<Instant>()

    fun compute(
        entries: List<Entry>,
        from: LocalDate,
        to: LocalDate,
    ): Timeline {
        require(from <= to) { "from must not be after to" }
        bedikahs += entries.filter { it.isBedikah }.map { it.at }.sorted()
        val items =
            entries
                .asSequence()
                .filter { !it.deleted && it.type != EntryType.BEDIKAH }
                .sortedWith(compareBy<Entry>({ it.at }, { it.id }))
                .map { Item(it, clock.classify(it.at, it.place)) }
                .toList()

        periods += Period(PeriodKind.PERMITTED, Instant.DISTANT_PAST, null, Reason.NoEntries)
        for (item in items) process(item)
        pendingBeforeMikvah?.let { beginBeforeMikvah(it) }
        cycle?.let { cycles += it }

        val (rangeStart, rangeEnd) = from.civilDays(place.timeZone, to)
        val kavuahs = findKavuahs()
        val vestos = projectVestos(from, to, kavuahs)
        flagOnahsOnMikvahNight(vestos)
        val onahs = buildOnahs(vestos, rangeStart, rangeEnd)

        return Timeline(
            periods = periods.filter { it.start < rangeEnd && (it.end == null || it.end > rangeStart) },
            onahs = onahs,
            cycles = cycles.filterIndexed { i, c -> c.start < rangeEnd && cycleEnd(i) > rangeStart },
            flags = flags.filter { it.at >= rangeStart && it.at < rangeEnd }.sortedBy { it.at },
            vestosPausedFrom = pausedFromInstant,
            pendingShailahs =
                pendingShailahs.map {
                    PendingShailah(it.id, it.at, pendingUntil(it))
                },
            kavuaSuggestions = kavuahs.suggestions,
            kavuahs = kavuahs.set.map { it.toKavua() },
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
                // No vestos until 24 Hebrew months after a birth (Code of Jewish Family Purity, p. 75).
                if (e.type == EntryType.BIRTH) {
                    pauses.last().exemptUntil = OnahSlot(item.slot.dayDate.plusHebrewMonths(24), item.slot.onah)
                }
                sighting(item, setsVestos = false)
            }

            EntryType.PREGNANCY -> {
                // Vestos stop from the fourth Hebrew month (Code of Jewish Family Purity, p. 75).
                val threeMonths = lastMikvahDate?.let { OnahSlot(it.plusHebrewMonths(3), Onah.NIGHT) }
                pause(item, maxOf(item.slot, threeMonths ?: item.slot))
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

            EntryType.BEDIKAH -> {}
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
                // Niddah, but no vest: a shailah is a stain, not the start of a flow (Bnei Beisecha, p. 91, par. 7).
                sighting(item, setsVestos = false)
            }
        }
    }

    /** Pauses vestos from [from]: the entry's own onah, or later for a pregnancy counted from three months. */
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

    /** The times of an onah, where the user is now. */
    private fun OnahSlot.window() = clock.onahWindow(dayDate, onah, place)

    /** The pause vestos are in now, while the entries are walked. */
    private val openPause: Pause? get() = pauses.lastOrNull()?.takeIf { it.isOpen }

    private fun sighting(
        item: Item,
        setsVestos: Boolean,
    ) {
        val e = item.entry
        if (e.type == EntryType.SIGHTING && item.moment.isBeinHashmashos) {
            flags += Flag(FlagKind.BEIN_HASHMASHOS_SIGHTING, e.at, e.id)
        }
        when (state) {
            PeriodKind.PERMITTED -> {
                startCycle(item, isRestart = false, setsVestos = setsVestos)
            }

            PeriodKind.NIDDAH -> {
                val current = cycle!!
                val days = current.startSlot.dayDate.daysUntil(item.slot.dayDate)
                when {
                    days >= MISSING_ENTRIES_DAYS -> {
                        flags += Flag(FlagKind.MISSING_ENTRIES, e.at, e.id)
                        startCycle(item, isRestart = false, setsVestos = setsVestos)
                    }

                    // A flow after a stain, or after a sighting that sets no vest, sets its own: the day the bleeding
                    // begins counts (Code of Jewish Family Purity, p. 66). After a birth it is the birth's flow.
                    current.startType != EntryType.BIRTH && current.startType != EntryType.MISCARRIAGE &&
                        sources.none { it.slot >= current.startSlot } -> {
                        addSource(item, setsVestos)
                    }
                }
                // Otherwise it is part of the same flow and changes nothing.
            }

            PeriodKind.SEVEN_DAYS, PeriodKind.BEFORE_MIKVAH -> {
                val current = cycle!!
                pendingBeforeMikvah = null
                if (state == PeriodKind.BEFORE_MIKVAH &&
                    current.sevenDays.last().daysUntil(item.slot.dayDate) >= MISSING_ENTRIES_DAYS
                ) {
                    // Weeks after mikvah night, most likely a mikvah not entered: a period of its own, with its days.
                    flags += Flag(FlagKind.MISSING_ENTRIES, e.at, e.id)
                    startCycle(item, isRestart = false, setsVestos = setsVestos)
                } else {
                    cycle = current.copy(endedBySighting = true)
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
        // A sighting in bein hashmashos counts its days from the later of the two days it could belong to.
        val countFrom =
            if (item.moment.isBeinHashmashos && item.moment.onah == Onah.DAY) {
                item.slot.dayDate.plusDays(1)
            } else {
                item.slot.dayDate
            }
        // The hefsek on the fifth day at the earliest, a stain too; after a sighting in the seven days or before
        // the mikvah, the same day (Code of Jewish Family Purity, pp. 25 and 33 to 34).
        val earliest = if (isRestart) countFrom else countFrom.plusDays(MINIMUM_DAYS - 1)
        cycle =
            Cycle(
                startEntryId = e.id,
                startType = e.type,
                start = e.at,
                startSlot = item.slot,
                isRestart = isRestart,
                earliestHefsekDate = earliest,
                earliestHefsekDeadline = clock.hefsekDeadline(earliest, e.place),
            )
        state = PeriodKind.NIDDAH
        begin(PeriodKind.NIDDAH, e.at, Reason.FromEntry(e.id, e.type))
        addSource(item, setsVestos)
    }

    /** Sets vestos from [item], the start of a flow, unless it sets none. */
    private fun addSource(
        item: Item,
        setsVestos: Boolean,
    ) {
        val e = item.entry
        if (setsVestos && e.countsForVestos) {
            val pause = openPause?.takeIf { item.slot in it }
            val stopped = pause != null && (!awaitingResume || pause.exemptUntil.let { it != null && item.slot < it })
            if (stopped) {
                // Its vestos are kept, so they are not shown as paused.
                pausedFromInstant = null
            } else if (pause != null) {
                // The first period after a birth or miscarriage resumes vestos; its interval from a sighting while
                // they were stopped counts, as that one was an irregular period (Code of Jewish Family Purity, p. 75).
                pause.until = item.slot
                pausedFromInstant = null
                awaitingResume = false
            }
            val origins = mutableListOf(item.slot)
            // Bein hashmashos: vestos from both onahs it could belong to, the cautious reading of a time the booklet
            // says to note and ask about (Code of Jewish Family Purity, p. 84).
            if (item.moment.isBeinHashmashos) {
                origins += if (item.slot.onah == Onah.NIGHT) item.slot.plusOnahs(-1) else item.slot.plusOnahs(1)
            }
            // A sighting while vestos are stopped counts only as an irregular period (Code of Jewish Family Purity,
            // p. 75).
            sources += Source(e.id, e.at, item.slot, origins, segment, !stopped && e.countsForKavua, stopped)
        }
    }

    private fun hefsek(item: Item) {
        val e = item.entry
        val current = cycle
        if (state == PeriodKind.PERMITTED || current == null) {
            flags += Flag(FlagKind.HEFSEK_NOT_EXPECTED, e.at, e.id)
            return
        }
        var day = item.slot.dayDate
        if (item.moment.onah == Onah.NIGHT) {
            // After the night began: it is already the next Hebrew day, and after that day's deadline.
            flags += Flag(FlagKind.HEFSEK_AFTER_DEADLINE, e.at, e.id)
        } else if (e.at > clock.hefsekDeadline(day, e.place)) {
            val sunset = clock.boundaries(day, e.place).sunset
            if (e.at < sunset) {
                flags += Flag(FlagKind.HEFSEK_AFTER_CANDLE_LIGHTING, e.at, e.id)
            } else {
                flags += Flag(FlagKind.HEFSEK_AFTER_DEADLINE, e.at, e.id)
                day = day.plusDays(1)
            }
        }
        if (day < current.earliestHefsekDate) {
            flags += Flag(FlagKind.HEFSEK_TOO_EARLY, e.at, e.id)
            return
        }
        // Another hefsek after the first: she counts anew from it (Code of Jewish Family Purity, p. 33).
        if (state != PeriodKind.NIDDAH) flags += Flag(FlagKind.HEFSEK_AGAIN, e.at, e.id)
        val sevenDays = (1..7).map { day.plusDays(it) }
        var night = clock.boundaries(sevenDays.last(), e.place)
        var mikvahNight = night.nightfall
        val holiday = clock.calendarDay(sevenDays.last().plusDays(1), e.place)
        val fast = holiday.isYomKippur || holiday.isTishaBav
        // A fast moves it to the next night (Code of Jewish Family Purity, p. 49). After a rest day the setting may
        // move it, only onto a plain night: one that is Shabbos, Yom Tov or a fast keeps it.
        val next = clock.calendarDay(sevenDays.last().plusDays(2), e.place)
        val afterRestDay =
            sep.mikvahNightAfterRestDay == MikvahNightAfterRestDay.NEXT_NIGHT &&
                restDayEndingOn(sevenDays.last(), e.place) != null && !next.isRestDay && !next.isTishaBav
        val moved = fast || afterRestDay
        if (moved) {
            // The next night, with a note on the day.
            flags += Flag(FlagKind.MIKVAH_NIGHT_MOVED, mikvahNight, e.id)
            night = clock.boundaries(sevenDays.last().plusDays(1), e.place)
            mikvahNight = night.nightfall
        }
        if (night.isApproximate) flags += Flag(FlagKind.APPROXIMATE_TIME, mikvahNight, e.id)
        cycle =
            current.copy(
                hefsekId = e.id,
                hefsekAt = e.at,
                sevenDays = sevenDays,
                mikvahNight = mikvahNight,
                preparation = preparation(night.date, e.place),
            )
        state = PeriodKind.SEVEN_DAYS
        begin(PeriodKind.SEVEN_DAYS, e.at, Reason.FromEntry(e.id, e.type))
        pendingBeforeMikvah = mikvahNight
    }

    /**
     * Tevilah on Shabbos or Yom Tov night stays in its time (YD 197:2); before the night after one she prepares in
     * daylight (Code of Jewish Family Purity, p. 41). Both on the last weekday before; Yom Kippur nights move.
     */
    private fun preparation(
        evening: LocalDate,
        place: Place,
    ): MikvahPreparation? {
        val night = clock.calendarDay(evening.plusDays(1), place)
        val holy = if (night.isRestDay) night.takeUnless { it.isYomKippur } else restDayEndingOn(evening, place)
        if (holy == null) return null
        var eve = evening
        while (clock.calendarDay(eve, place).isRestDay) eve = eve.plusDays(-1)
        return MikvahPreparation(eve, yomTov = holy.yomTov != null, after = !night.isRestDay)
    }

    /** The Shabbos or Yom Tov on the civil date [evening] when the night that follows is not one, else null. */
    private fun restDayEndingOn(
        evening: LocalDate,
        place: Place,
    ): CalendarDay? =
        clock.calendarDay(evening, place).takeIf {
            it.isRestDay && !clock.calendarDay(evening.plusDays(1), place).isRestDay
        }

    private fun mikvah(item: Item) {
        val e = item.entry
        val current = cycle
        if (state == PeriodKind.PERMITTED || current == null) {
            flags += Flag(FlagKind.MIKVAH_NOT_EXPECTED, e.at, e.id)
            return
        }
        val afterSevenDays = current.sevenDays.lastOrNull()?.let { clock.boundaries(it, e.place).nightfall }
        // Before mikvah night it is asked about; before nightfall after day 7, or with no hefsek, it is no tevilah
        // and changes nothing (Code of Jewish Family Purity, pp. 36 and 50).
        if (current.mikvahNight.let { it == null || e.at < it }) flags += Flag(FlagKind.MIKVAH_EARLY, e.at, e.id)
        if (afterSevenDays == null || e.at < afterSevenDays) return
        if (current.pendingShailahIds.isNotEmpty()) flags += Flag(FlagKind.MIKVAH_WITH_SHAILAH_PENDING, e.at, e.id)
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
        (cycles + listOfNotNull(cycle)).map { c ->
            val lastDay = c.sevenDays.firstOrNull()?.plusDays(-1) ?: c.earliestHefsekDate
            c.startSlot..OnahSlot(lastDay, Onah.DAY)
        }
    }

    /** Whether [slot] falls in the flow of a period that began after [after] and before it, so was never tested. */
    private fun duringLaterFlow(
        slot: OnahSlot,
        after: OnahSlot,
    ): Boolean = flows.any { slot > it.start && slot <= it.endInclusive && it.start > after }

    /** The interval between two sources in days, both counted (Code of Jewish Family Purity, p. 65). */
    private fun interval(
        previous: Source,
        s: Source,
    ): Int = previous.slot.dayDate.daysUntil(s.slot.dayDate) + 1

    /** Onah slots with their reasons, in the order the reasons were found. */
    private fun projectVestos(
        from: LocalDate,
        to: LocalDate,
        kavuahs: KavuaResult,
    ): Map<OnahSlot, MutableList<Reason>> {
        val found = LinkedHashMap<OnahSlot, MutableList<Reason>>()
        val last = OnahSlot(to.plusDays(2), Onah.DAY)
        // An onah since the last period that still awaits its required bedikah keeps her separated into the range.
        val held = cycles.lastOrNull()?.startSlot
        val first = listOfNotNull(OnahSlot(from.plusDays(-2), Onah.NIGHT), held).min()

        /** Adds [reason] on [slot], and its or zarua before it, unless vestos are [paused] there. */
        fun add(
            slot: OnahSlot,
            reason: Reason,
            paused: (OnahSlot) -> Boolean,
        ) {
            fun put(
                at: OnahSlot,
                why: Reason,
            ) {
                if (at in first..last) found.getOrPut(at) { mutableListOf() } += why
            }
            if (paused(slot)) return
            put(slot, reason)
            // The onah before every vest, regular or irregular (Code of Jewish Family Purity, pp. 63 and 68).
            val before = slot.plusOnahs(-1)
            if (!paused(before)) put(before, Reason.OrZarua(reason))
        }

        // A period on a vest kavua, or the one that set it, sets only the kavua, and ends the yom hachodesh and
        // haflagah still due from earlier periods (Code of Jewish Family Purity, pp. 72, 74 and 81).
        val onKavua = sources.map { it.slot }.filter { slot -> kavuahs.set.any { slot in it.hits } }.toSet()
        var activeIntervals = listOf<Int>()
        for ((i, s) in sources.withIndex()) {
            val previous = sources.getOrNull(i - 1)?.takeIf { it.segment == s.segment }
            val next = sources.getOrNull(i + 1)
            // Vestos that belong to the latest period end when the next period begins.
            val until = next?.slot

            fun keep(slot: OnahSlot) = until == null || slot <= until

            // A sighting while vestos are stopped keeps its own vestos through the pause; no kavua applies to it.
            val paused: (OnahSlot) -> Boolean = if (s.whileStopped) ({ false }) else ::isPaused
            val interval = previous?.let { interval(it, s) }
            val inEffect = if (s.whileStopped) emptyList() else kavuahs.set.filter { it.inEffectAt(s.slot) }
            val cancelling = inEffect.filter { it.cancelsOnahBeinonis }

            // Onah beinonis, except while a kavua that cancels it is in effect: from the day such a kavua is set
            // aside, it is kept for the current period too (Code of Jewish Family Purity, p. 74).
            fun keepBeinonis(slot: OnahSlot) = keep(slot) && cancelling.none { it.inEffectAt(slot) }
            // Days 30 and 31, each in the onah of the sighting (Code of Jewish Family Purity, pp. 65 to 66 and 79).
            for (o in s.origins) {
                for (day in BEINONIS_DAYS) {
                    val slot = o.plusDays(day - 1)
                    if (keepBeinonis(slot)) add(slot, Reason.OnahBeinonis(s.id, o, day), paused)
                }
            }

            // Haflagah: a longer interval stays until a period passes it (Code of Jewish Family Purity, pp. 71 and 82).
            activeIntervals =
                when {
                    interval == null || s.slot in onKavua -> emptyList()
                    else -> activeIntervals.filter { it > interval } + interval
                }
            val fixed =
                inEffect
                    .filter { it.pattern.kind == KavuaKind.HAFLAGAH }
                    .map { it.pattern.value }
                    .toSet()
            for (n in activeIntervals.sorted()) {
                if (n in fixed) continue
                for (o in s.origins) {
                    val slot = o.plusDays(n - 1)
                    if (keep(slot)) add(slot, Reason.Haflagah(s.id, o, n), paused)
                }
            }
            for (k in inEffect) {
                val n = k.nextInterval[s.slot] ?: continue
                val slot = s.slot.plusDays(n - 1)
                if (keep(slot)) add(slot, k.reason(n, s.slot), paused)
            }

            // Yom hachodesh: kept whether or not another period comes first, unless one comes on a vest kavua.
            fun keepHachodesh(slot: OnahSlot) = onKavua.none { it > s.slot && it < slot }
            if (s.slot !in onKavua) {
                for (o in s.origins) {
                    for ((target, moved) in sameDateNextMonth(o.dayDate)) {
                        val slot = OnahSlot(target, o.onah)
                        if (keepHachodesh(slot)) add(slot, Reason.YomHachodesh(s.id, o, moved), paused)
                        // A date she was already niddah on, from a later flow, was never tested: kept once more
                        // (Code of Jewish Family Purity, pp. 85 and 91).
                        if (!duringLaterFlow(slot, after = s.slot)) continue
                        for ((again, movedAgain) in sameDateNextMonth(target)) {
                            val next = OnahSlot(again, o.onah)
                            val reason = Reason.YomHachodesh(s.id, o, movedAgain, carried = true)
                            if (keepHachodesh(next)) add(next, reason, paused)
                        }
                    }
                }
            }
        }

        // Kavuahs that repeat on the calendar: every expected date from the one that set them until uprooted.
        for (k in kavuahs.set) {
            for (slot in k.repeats) {
                if (slot > last) break
                add(slot, k.reason(0, slot), ::datesPaused)
            }
        }
        return found
    }

    // ---- Veses kavua -------------------------------------------------------------------------------------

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

        /** Where it is set aside now, if nothing brings it back. */
        val uprootedAt: OnahSlot? get() = aside.lastOrNull()?.takeIf { it.isOpen }?.from

        /** Set aside by the entries themselves, by [slot]; not only if nothing more is entered. */
        fun uprootedBy(slot: OnahSlot): Boolean = uprootedAt.let { it != null && it <= slot }

        fun inEffectAt(slot: OnahSlot): Boolean = slot >= setSlot && aside.none { slot in it }

        fun setAside(from: OnahSlot) {
            aside += Stretch(from)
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
            )

        fun reason(
            interval: Int,
            from: OnahSlot,
        ): Reason =
            when (pattern.kind) {
                KavuaKind.HAFLAGAH -> Reason.KavuaHaflagah(interval, from, pattern.sightingIds)
                KavuaKind.YOM_HACHODESH -> Reason.KavuaHachodesh(pattern.value, pattern.sightingIds)
                else -> Reason.Kavua(pattern)
            }
    }

    private class KavuaResult(
        val set: List<SetKavua>,
        val suggestions: List<KavuaPattern>,
    )

    /** Finds every pattern, then keeps those accepted or set by themselves and offers the rest. */
    private fun findKavuahs(): KavuaResult {
        if (sources.isEmpty()) return KavuaResult(emptyList(), emptyList())
        val kavuaSources = sources.filter { it.countsForKavua }
        val patterns = findPatterns(kavuaSources).sortedBy { it.second.slot }
        val decisions = settings.kavuaDecisions.associateBy { it.key }
        val set = mutableListOf<SetKavua>()
        val suggestions = mutableListOf<KavuaPattern>()

        fun kept(
            pattern: KavuaPattern,
            decision: KavuaDecision? = decisions[pattern.key],
        ): Boolean {
            val automatic = ves.kavuaActivation == KavuaActivation.AUTOMATIC_SIMPLE && pattern.kind.simple
            return decision?.choice == KavuaChoice.ACCEPTED || (automatic && decision?.choice != KavuaChoice.IGNORED)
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
                    cancelsOnahBeinonis = decision?.cancelsOnahBeinonis ?: true,
                )
            // Once set aside, it cannot come back after another vest kavua was set (Code of Jewish Family Purity,
            // Appendix B, example 3).
            val replacedAt =
                patterns
                    .filter { (other, at) -> at.slot > setSource.slot && !other.sameVesesAs(pattern) && kept(other) }
                    .map { it.second.slot }
            follow(k, kavuaSources, replacedAt)
            // The same veses already in effect (a broken run that started again) is not set twice.
            val twin = set.any { it.pattern.sameVesesAs(pattern) && it.inEffectAt(setSource.slot) }
            when {
                twin -> {}

                kept(pattern, decision) -> {
                    set += k
                    flagOffPattern(k, kavuaSources)
                }

                decision == null && !k.uprootedBy(known) -> {
                    suggestions += pattern
                }
            }
        }
        // A day-of-week pattern whose interval is already a fixed haflagah adds nothing to suggest.
        val shown =
            suggestions.filterNot { p ->
                p.kind == KavuaKind.DAY_OF_WEEK &&
                    set.any {
                        !it.uprootedBy(known) && it.pattern.kind == KavuaKind.HAFLAGAH &&
                            weeksApart(it.pattern.value) == p.value && it.pattern.onah == p.onah
                    }
            }
        return KavuaResult(set, shown)
    }

    private fun KavuaPattern.sameVesesAs(other: KavuaPattern): Boolean =
        kind == other.kind && value == other.value && step == other.step && onah == other.onah &&
            kind != KavuaKind.DILUG_HAFLAGAH && kind != KavuaKind.DILUG_YOM_HACHODESH

    /** Whether [s] falls in the pattern's onah: every period of a kavua must (Code of Jewish Family Purity, p. 80). */
    private fun onahMatches(
        pattern: KavuaPattern,
        s: Source,
    ): Boolean = s.slot.onah == pattern.onah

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

        /** Counts a miss; with enough of them, sets the kavua aside from [from] and says so. */
        fun miss(from: OnahSlot): Boolean {
            misses++
            if (misses < KAVUA_TIMES) return false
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
                var expected = if (p.kind == KavuaKind.HAFLAGAH) p.value else p.value + p.step * KAVUA_TIMES
                var last = kavuaSources[start]
                k.nextInterval[k.setSlot] = expected
                for (j in start + 1 until kavuaSources.size) {
                    val s = kavuaSources[j]
                    val prev = kavuaSources[j - 1].takeIf { it.segment == s.segment }
                    val got = prev?.let { interval(it, s) }
                    val on = got == expected && onahMatches(p, s)
                    when {
                        k.uprootedAt != null -> {
                            if (on && comesBack(s.slot)) hit(s.slot) else continue
                        }

                        got == null -> {}

                        on -> {
                            hit(s.slot)
                            if (p.kind == KavuaKind.DILUG_HAFLAGAH) expected += p.step
                        }

                        // A period before the kavua's day never reached it (p. 82).
                        got < expected -> {}

                        else -> {
                            // Missed when its onah passed.
                            val passed = prev.slot.plusDays(expected - 1).plusOnahs(1)
                            if (miss(minOf(passed, s.slot))) continue
                        }
                    }
                    if (expected > 0) k.nextInterval[s.slot] = expected
                    last = s
                }
                // With one miss to go, its next onah passing with no period entered sets it aside.
                val next = last.slot.plusDays(expected - 1)
                if (k.uprootedAt == null && !isPaused(next)) {
                    if (misses + 1 >= KAVUA_TIMES) k.setAside(next.plusOnahs(1))
                }
            }

            else -> {
                var slot = k.setSlot
                // Enough to reach past any range asked for: a year of months or weeks beyond the last entry, or
                // beyond the 24 months after a birth, when a kavua of a date is kept again.
                val horizon = listOfNotNull(known, pauses.lastOrNull()?.exemptUntil).max().dayDate
                repeat(MAX_REPEATS) {
                    val nextDate = nextExpected(p, slot.dayDate) ?: return
                    slot = OnahSlot(nextDate, p.onah)
                    val on =
                        kavuaSources.firstOrNull { it.slot.dayDate == slot.dayDate && onahMatches(p, it) }?.slot
                    when {
                        k.uprootedAt != null -> {
                            // Nothing after the last entry can bring it back.
                            if (slot > known) return
                            if (on != null && comesBack(on)) hit(on) else return@repeat
                        }

                        on != null -> {
                            hit(on)
                        }

                        // Not tested while vestos are stopped (SA 189:34), nor while she was still niddah from a
                        // period that came early, when such a date is carried (p. 91).
                        datesPaused(slot) -> {}

                        duringLaterFlow(slot, after = k.setSlot) -> {}

                        // She keeps the onah of the miss that sets it aside.
                        else -> {
                            miss(slot.plusOnahs(1))
                        }
                    }
                    k.repeats += slot
                    if (slot.dayDate > horizon.plusDays(REPEAT_AHEAD_DAYS)) return
                }
            }
        }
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
                nextMonthDate(date)?.let(::nextMonthDate)
            }

            KavuaKind.DAY_OF_WEEK -> {
                date.plusDays(7 * p.value)
            }

            // A stepping date carries on past the end of the month into the next.
            KavuaKind.DILUG_YOM_HACHODESH -> {
                nextMonthDate(date)?.plusDays(p.step)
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

    /** Every pattern in [ks], each with the source that completed it. */
    private fun findPatterns(ks: List<Source>): List<Pair<KavuaPattern, Source>> {
        val found = LinkedHashMap<String, Pair<KavuaPattern, Source>>()

        fun record(
            kind: KavuaKind,
            value: Int,
            step: Int,
            set: List<Source>,
        ) {
            val p = KavuaPattern(kind, set.last().slot.onah, value, step, set.map { it.id })
            if (p.key !in found) found[p.key] = p to set.last()
        }
        val m = KAVUA_TIMES

        // Each period of a kavua, the first one too, in the same onah (Code of Jewish Family Purity, pp. 67 and 80).
        fun linked(j: Int) = ks[j].slot.onah == ks[j - 1].slot.onah

        fun intervalAt(j: Int) = ks[j - 1].takeIf { it.segment == ks[j].segment }?.let { interval(it, ks[j]) }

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
            val n = intervalAt(j)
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
            if (runLength >= m) {
                val set = ks.subList(runStart, runStart + m + 1)
                record(KavuaKind.HAFLAGAH, runValue, 0, set)
                weeksApart(runValue)?.let { record(KavuaKind.DAY_OF_WEEK, it, 0, set) }
            }
            // Equal intervals in mixed onahs set no kavua but carry some of its stringencies: ask a rav (Code of
            // Jewish Family Purity, pp. 67 to 68 and 80).
            if (looseLength == m && runLength < m) flags += Flag(FlagKind.KAVUA_MIXED_ONAHS, ks[j].at, ks[j].id)

            if (dilugLength >= 1 && linked(j)) {
                val diff = n - lastInterval
                when {
                    dilugLength >= 2 && diff == dilugStep -> {
                        dilugLength++
                    }

                    diff != 0 -> {
                        dilugStart = j - 2
                        dilugFirst = lastInterval
                        dilugStep = diff
                        dilugLength = 2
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

        /** The period on the same day [months] Hebrew months after [s], in its onah and segment. */
        fun monthsAfter(
            s: Source,
            months: Int,
        ): Source? {
            var date: LocalDate? = s.slot.dayDate
            repeat(months) { date = date?.let(::nextMonthDate) }
            return byDay[date]?.firstOrNull { it.slot.onah == s.slot.onah && it.segment == s.segment }
        }

        /** Records [kind] from each chain that [next] makes, [m] long, from its first period only. */
        fun chains(
            kind: KavuaKind,
            step: Int,
            next: (Source) -> Source?,
        ) {
            val following = ks.associateWith(next)
            val continued = following.values.toSet()
            for (a in ks) {
                if (a in continued) continue
                val chain = generateSequence(a) { following[it] }.take(m).toList()
                if (chain.size == m) record(kind, clock.hebrewDate(a.slot.dayDate).dayOfMonth, step, chain)
            }
        }

        // Day of the month: the same day in consecutive months; a period on another day between changes nothing
        // (Code of Jewish Family Purity, pp. 71 and 82).
        chains(KavuaKind.YOM_HACHODESH, 0) { monthsAfter(it, 1) }
        // Sirug: the same day every second month, with no period on it in the month between.
        chains(KavuaKind.SIRUG, 2) { s ->
            monthsAfter(s, 2)?.takeIf { nextMonthDate(s.slot.dayDate)?.let(byDay::get) == null }
        }

        // Day of the month that steps, in consecutive months.
        var stepRun = 0
        var stepStart = 0
        var step = 0
        for (j in ks.indices) {
            val day = clock.hebrewDate(ks[j].slot.dayDate).dayOfMonth
            val prev = ks.getOrNull(j - 1)?.takeIf { it.segment == ks[j].segment }
            val prevDay = prev?.let { clock.hebrewDate(it.slot.dayDate).dayOfMonth }
            val sameDayNext = prev?.let { nextMonthDate(it.slot.dayDate) }
            val nextMonth = sameDayNext?.let { clock.hebrewDate(it) }
            val here = clock.hebrewDate(ks[j].slot.dayDate)
            val inNextMonth = nextMonth != null && here.month == nextMonth.month && here.year == nextMonth.year
            val link = prev != null && linked(j)
            val diff = if (prevDay != null) day - prevDay else 0
            when {
                link && inNextMonth && diff != 0 && stepRun >= 2 && diff == step -> {
                    stepRun++
                }

                link && inNextMonth && diff != 0 -> {
                    stepStart = j - 1
                    step = diff
                    stepRun = 2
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
    ): LocalDate? = first.plusDays(day - 1).takeIf { day <= clock.hebrewDate(first).monthLength }

    /**
     * The same day of the Hebrew month as [date] in the next month that has it. Looks three months on: null for
     * a 30th followed by three months of 29 days.
     */
    private fun nextMonthDate(date: LocalDate): LocalDate? {
        val day = clock.hebrewDate(date).dayOfMonth
        var first = nextMonthStart(date)
        repeat(3) {
            dayOfMonth(first, day)?.let { return it }
            first = nextMonthStart(first)
        }
        return null
    }

    /**
     * The same Hebrew date one month after [date], each with whether it was moved from a missing 30th. Usually one
     * date; when the month lacks it, none to three per [VestosRules.yomHachodeshMissingDay].
     */
    private fun sameDateNextMonth(date: LocalDate): List<Pair<LocalDate, Boolean>> {
        val first = nextMonthStart(date)
        dayOfMonth(first, clock.hebrewDate(date).dayOfMonth)?.let { return listOf(it to false) }
        val firstOfFollowing = nextMonthStart(first)
        val the29th = firstOfFollowing.plusDays(-1) to true
        val the1st = firstOfFollowing to true
        return when (ves.yomHachodeshMissingDay) {
            MissingMonthDay.BOTH_AND_NEXT_30TH -> {
                listOfNotNull(
                    the29th,
                    the1st,
                    nextMonthDate(date)?.let { it to false },
                )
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
    private fun weeksApart(interval: Int): Int? = (interval - 1).takeIf { it > 0 && it % 7 == 0 }?.div(7)

    private fun isPaused(slot: OnahSlot): Boolean = pauses.any { slot in it }

    /** Whether a vest kavua of a date is stopped on [slot]: it is kept again from the end of the 24 months. */
    private fun datesPaused(slot: OnahSlot): Boolean =
        pauses.any { slot in it && it.exemptUntil.let { end -> end == null || slot < end } }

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
                val bedikah = bedikahAfter(reasons).takeIf { permitted && cycles.none { it.start >= window.start } }
                val needsBedikah = bedikah != null
                // An onah before the range still belongs to it while its bedikah is awaited, as she is separated.
                if (window.end <= rangeStart && !needsBedikah) return@mapNotNull null
                // An or zarua that is also a veses of its own lists the veses first.
                val ordered = reasons.sortedBy { if (it is Reason.OrZarua) 1 else 0 }
                VesesOnah(
                    slot = slot,
                    hebrewDate = clock.hebrewDate(slot.dayDate),
                    start = window.start,
                    end = window.end,
                    reasons = ordered,
                    isApproximate = window.isApproximate,
                    bedikah = bedikah,
                    bedikahAt = bedikahs.firstOrNull { it >= window.start }?.takeIf { needsBedikah },
                )
            }.filter { it.end > rangeStart || (it.heldUntil ?: rangeEnd) > rangeStart }

    private fun flagOnahsOnMikvahNight(found: Map<OnahSlot, MutableList<Reason>>) {
        for (c in cycles) {
            val night = c.mikvahNight ?: continue
            if (c.endedBySighting) continue
            val slot = OnahSlot(clock.classify(night, place).dayDate, Onah.NIGHT)
            if (slot in found) flags += Flag(FlagKind.ONAH_ON_MIKVAH_NIGHT, night, c.hefsekId)
        }
    }

    /**
     * Code of Jewish Family Purity, pp. 68-69: day 30 and a vest kavua require one (SA 184:9, Rema); haflagah and
     * yom hachodesh only remind; day 31 and or zarua need none.
     */
    private fun bedikahAfter(reasons: List<Reason>): BedikahOnOnah? =
        reasons
            .mapNotNull {
                when (it) {
                    is Reason.OnahBeinonis -> BedikahOnOnah.REQUIRED.takeIf { _ -> it.day == BEINONIS_DAYS.first() }
                    is Reason.KavuaHaflagah, is Reason.KavuaHachodesh, is Reason.Kavua -> BedikahOnOnah.REQUIRED
                    is Reason.Haflagah, is Reason.YomHachodesh -> BedikahOnOnah.REMINDER_ONLY
                    else -> null
                }
            }.maxOrNull()

    private companion object {
        /** The hefsek on the fifth day at the earliest (Code of Jewish Family Purity, p. 25). */
        const val MINIMUM_DAYS = 5

        /**
         * Past periods are often entered as sightings alone: one this long after a period began, with no hefsek or
         * mikvah between, starts a new period flagged as missing entries.
         */
        const val MISSING_ENTRIES_DAYS = 14

        /** Days 30 and 31 of onah beinonis, counting the day of the sighting (pp. 65 to 66). */
        val BEINONIS_DAYS = listOf(30, 31)

        /** Three times set a vest kavua, and three misses set it aside (pp. 67 and 69). */
        const val KAVUA_TIMES = 3
        const val MAX_REPEATS = 400
        const val REPEAT_AHEAD_DAYS = 800
    }
}
