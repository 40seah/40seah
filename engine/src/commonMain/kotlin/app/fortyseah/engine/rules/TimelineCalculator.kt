package app.fortyseah.engine.rules

import app.fortyseah.engine.place.Place
import app.fortyseah.engine.time.HalachicClock
import app.fortyseah.engine.time.HalachicMoment
import app.fortyseah.engine.time.Onah
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlin.time.Instant

/**
 * Calculates a [Timeline] from entries. One instance per calculation: it caches zmanim and is not thread-safe.
 *
 * The whole history is always walked, because vestos and fixed patterns depend on earlier periods; only the
 * output is limited to the range asked for. Projected onahs use [place] (where the user is now) for their times,
 * since an onah begins at sunset where she is then. Entries use their own place.
 */
internal class TimelineCalculator(
    private val settings: HalachicSettings,
    private val place: Place,
) {
    private val clock = HalachicClock(settings.time)
    private val sep = settings.separation
    private val ves = settings.vestos

    /** A classified entry. */
    private class Item(
        val entry: Entry,
        val moment: HalachicMoment,
    ) {
        val slot = OnahSlot(moment.dayDate, moment.onah)
    }

    /** A period start that sets vestos. */
    private class Source(
        val id: String,
        val slot: OnahSlot,
        val origins: List<OnahSlot>,
        /** Sources in one segment are counted together for haflagah; a pause starts a new segment. */
        val segment: Int,
    )

    private enum class State { PERMITTED, NIDDAH, SEVEN_DAYS, BEFORE_MIKVAH }

    private val periods = mutableListOf<Period>()
    private val cycles = mutableListOf<Cycle>()
    private val flags = mutableListOf<Flag>()
    private val sources = mutableListOf<Source>()
    private val pendingShailahs = mutableListOf<Entry>()

    /** Stretches of onah slots in which vestos are paused: [first, second), second null when still paused. */
    private val pauses = mutableListOf<Pair<OnahSlot, OnahSlot?>>()

    private var state = State.PERMITTED
    private var cycle: Cycle? = null
    private var pendingBeforeMikvah: Instant? = null
    private var segment = 0
    private var pausedSince: OnahSlot? = null
    private var pausedFromInstant: Instant? = null
    private var awaitingResume = false

    fun compute(
        entries: List<Entry>,
        from: LocalDate,
        to: LocalDate,
    ): Timeline {
        require(from <= to) { "from must not be after to" }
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

        val rangeStart = from.atTime(LocalTime(0, 0)).toInstant(place.timeZone)
        val rangeEnd = to.plus(ONE_DAY).atTime(LocalTime(0, 0)).toInstant(place.timeZone)
        val vestos = projectVestos(items, from, to)
        val onahs = buildOnahs(vestos, rangeStart, rangeEnd)
        flagOnahsOnMikvahNight(vestos)

        return Timeline(
            periods = periods.filter { it.start < rangeEnd && (it.end == null || it.end > rangeStart) },
            onahs = onahs,
            cycles = cycles.filterIndexed { i, c -> c.start < rangeEnd && cycleEnd(i) > rangeStart },
            flags = flags.filter { it.at >= rangeStart && it.at < rangeEnd }.sortedBy { it.at },
            vestosPausedFrom = pausedFromInstant,
            pendingShailahs = pendingShailahs.map { PendingShailah(it.id, it.at, pendingUntil(it)) },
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
                pause(item)
                awaitingResume = true
                sighting(item, setsVestos = false)
            }

            EntryType.PREGNANCY -> {
                pause(item)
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

            EntryType.BEDIKAH -> {
                Unit
            }
        }
    }

    private fun shailah(item: Item) {
        val e = item.entry
        when (e.shailahOutcome) {
            ShailahOutcome.PENDING -> {
                flags += Flag(FlagKind.SHAILAH_PENDING, e.at, e.id)
                pendingShailahs += e
                cycle?.let {
                    if (state !=
                        State.PERMITTED
                    ) {
                        cycle = it.copy(pendingShailahIds = it.pendingShailahIds + e.id)
                    }
                }
            }

            ShailahOutcome.CONTINUE -> {
                Unit
            }

            ShailahOutcome.NIDDAH -> {
                sighting(item, setsVestos = sep.shailahNiddahSetsVestos)
            }
        }
    }

    private fun pause(item: Item) {
        if (pausedSince == null) {
            pausedSince = item.slot
            pausedFromInstant = item.entry.at
            pauses += item.slot to null
            segment++
            flags += Flag(FlagKind.PREDICTIONS_PAUSED, item.entry.at, item.entry.id)
        }
    }

    private fun sighting(
        item: Item,
        setsVestos: Boolean,
    ) {
        val e = item.entry
        if (e.type == EntryType.SIGHTING && item.moment.isBeinHashmashos) {
            flags += Flag(FlagKind.BEIN_HASHMASHOS_SIGHTING, e.at, e.id)
        }
        when (state) {
            State.PERMITTED -> {
                startCycle(item, isRestart = false, setsVestos = setsVestos)
            }

            State.NIDDAH -> {
                val current = cycle!!
                val days = current.startSlot.dayDate.daysUntil(item.slot.dayDate)
                if (sep.missingEntriesAfterDays > 0 && days >= sep.missingEntriesAfterDays) {
                    flags += Flag(FlagKind.MISSING_ENTRIES, e.at, e.id)
                    startCycle(item, isRestart = false, setsVestos = setsVestos)
                }
                // Otherwise it is part of the same flow and changes nothing.
            }

            State.SEVEN_DAYS, State.BEFORE_MIKVAH -> {
                cycle = cycle!!.copy(endedBySighting = true)
                pendingBeforeMikvah = null
                startCycle(item, isRestart = true, setsVestos = setsVestos && ves.sightingInSevenDaysSetsVestos)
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
                item.slot.dayDate.plus(ONE_DAY)
            } else {
                item.slot.dayDate
            }
        val minimum = if (isRestart) sep.minimumDaysAfterRestart else sep.minimumDaysBeforeHefsek
        val earliest = countFrom.plus(DatePeriod(days = minimum - 1))
        cycle =
            Cycle(
                startEntryId = e.id,
                startType = e.type,
                start = e.at,
                startSlot = item.slot,
                isRestart = isRestart,
                earliestHefsekDate = earliest,
                earliestHefsekDeadline = hefsekDeadline(earliest, e.place),
            )
        state = State.NIDDAH
        begin(PeriodKind.NIDDAH, e.at, Reason.FromEntry(e.id, e.type))

        if (setsVestos && e.type != EntryType.BIRTH && e.type != EntryType.MISCARRIAGE) {
            if (pausedSince != null) {
                if (!awaitingResume) return
                // The first period after a birth or miscarriage resumes vestos, counted afresh.
                pauses[pauses.lastIndex] = pauses.last().first to item.slot
                pausedSince = null
                pausedFromInstant = null
                awaitingResume = false
            }
            val origins = mutableListOf(item.slot)
            if (item.moment.isBeinHashmashos && ves.beinHashmashosSighting == BeinHashmashosSighting.BOTH_ONAHS) {
                origins += if (item.slot.onah == Onah.NIGHT) item.slot.plusOnahs(-1) else item.slot.plusOnahs(1)
            }
            sources += Source(e.id, item.slot, origins, segment)
        }
    }

    private fun hefsek(item: Item) {
        val e = item.entry
        val current = cycle
        if (state != State.NIDDAH || current == null) {
            flags += Flag(FlagKind.HEFSEK_NOT_EXPECTED, e.at, e.id)
            return
        }
        var day = item.slot.dayDate
        if (item.moment.onah == Onah.NIGHT) {
            // After the night began: it is already the next Hebrew day, and after that day's deadline.
            flags += Flag(FlagKind.HEFSEK_AFTER_DEADLINE, e.at, e.id)
        } else if (e.at > hefsekDeadline(day, e.place)) {
            val sunset = clock.boundaries(day, e.place).sunset
            if (e.at < sunset) {
                flags += Flag(FlagKind.HEFSEK_AFTER_CANDLE_LIGHTING, e.at, e.id)
            } else {
                flags += Flag(FlagKind.HEFSEK_AFTER_DEADLINE, e.at, e.id)
                day = day.plus(ONE_DAY)
            }
        }
        if (day < current.earliestHefsekDate) {
            flags += Flag(FlagKind.HEFSEK_TOO_EARLY, e.at, e.id)
            return
        }
        val sevenDays = (1..7).map { day.plus(DatePeriod(days = it)) }
        val night = clock.boundaries(sevenDays.last(), e.place)
        val mikvahNight = night.nightfall
        if (night.isApproximate) flags += Flag(FlagKind.APPROXIMATE_TIME, mikvahNight, e.id)
        val holiday = clock.calendarDay(sevenDays.last().plus(ONE_DAY), e.place)
        when {
            holiday.isYomKippur -> flags += Flag(FlagKind.MIKVAH_NIGHT_YOM_KIPPUR, mikvahNight, e.id)
            holiday.yomTov != null -> flags += Flag(FlagKind.MIKVAH_NIGHT_YOM_TOV, mikvahNight, e.id)
            holiday.isTishaBav -> flags += Flag(FlagKind.MIKVAH_NIGHT_TISHA_BAV, mikvahNight, e.id)
        }
        cycle =
            current.copy(
                hefsekId = e.id,
                hefsekAt = e.at,
                sevenDays = sevenDays,
                mikvahNight = mikvahNight,
            )
        state = State.SEVEN_DAYS
        begin(PeriodKind.SEVEN_DAYS, e.at, Reason.FromEntry(e.id, e.type))
        pendingBeforeMikvah = mikvahNight
    }

    private fun mikvah(item: Item) {
        val e = item.entry
        val current = cycle
        if (state == State.PERMITTED || current == null) {
            flags += Flag(FlagKind.MIKVAH_NOT_EXPECTED, e.at, e.id)
            return
        }
        if (state != State.BEFORE_MIKVAH) flags += Flag(FlagKind.MIKVAH_EARLY, e.at, e.id)
        if (current.pendingShailahIds.isNotEmpty()) flags += Flag(FlagKind.MIKVAH_WITH_SHAILAH_PENDING, e.at, e.id)
        pendingBeforeMikvah = null
        cycles += current.copy(mikvahId = e.id, mikvahAt = e.at)
        cycle = null
        state = State.PERMITTED
        begin(PeriodKind.PERMITTED, e.at, Reason.FromEntry(e.id, e.type))
    }

    private fun beginBeforeMikvah(at: Instant) {
        pendingBeforeMikvah = null
        state = State.BEFORE_MIKVAH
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

    /** The hefsek deadline on the civil [date]: sunset, or candle lighting before Shabbos or Yom Tov. */
    fun hefsekDeadline(
        date: LocalDate,
        at: Place,
    ): Instant {
        val day = clock.boundaries(date, at)
        if (sep.hefsekDeadline == HefsekDeadline.SUNSET) return day.sunset
        val today = clock.calendarDay(date, at)
        val tomorrow = clock.calendarDay(date.plus(ONE_DAY), at)
        return if (tomorrow.isRestDay && !today.isRestDay) day.candleLighting else day.sunset
    }

    // ---- Vestos ------------------------------------------------------------------------------------------

    /** Onah slots with their reasons, in the order the reasons were found. */
    private fun projectVestos(
        items: List<Item>,
        from: LocalDate,
        to: LocalDate,
    ): Map<OnahSlot, MutableList<Reason>> {
        val found = LinkedHashMap<OnahSlot, MutableList<Reason>>()
        val last = OnahSlot(to.plus(DatePeriod(days = 2)), Onah.DAY)
        val first = OnahSlot(from.plus(DatePeriod(days = -2)), Onah.NIGHT)

        fun add(
            slot: OnahSlot,
            reason: Reason,
            orZarua: Boolean,
        ) {
            if (isPaused(slot)) return
            if (slot in first..last) found.getOrPut(slot) { mutableListOf() } += reason
            if (orZarua && ves.orZarua) {
                val before = slot.plusOnahs(-1)
                if (!isPaused(before) && before in first..last) {
                    found.getOrPut(before) { mutableListOf() } += Reason.OrZarua(reason)
                }
            }
        }

        val kavua = KavuaTracker()
        var activeIntervals = listOf<Int>()
        for ((i, s) in sources.withIndex()) {
            val previous = sources.getOrNull(i - 1)?.takeIf { it.segment == s.segment }
            val next = sources.getOrNull(i + 1)
            // Vestos that belong to the latest period end when the next period begins.
            val until = next?.slot

            fun keep(slot: OnahSlot) = until == null || slot <= until

            val interval = previous?.let { it.slot.dayDate.daysUntil(s.slot.dayDate) + 1 }
            if (previous == null) kavua.reset()
            kavua.add(s, interval)

            // Onah beinonis.
            if (ves.onahBeinonis && (ves.onahBeinonisWithKavua || !kavua.isActive)) {
                for (o in s.origins) {
                    for ((day, orZarua) in listOf(30 to true, 31 to ves.orZaruaOnDay31)) {
                        if (day == 31 && !ves.onahBeinonisDay31) continue
                        val target = o.plusDays(day - 1)
                        val slots =
                            when (ves.onahBeinonisSpan) {
                                OnahBeinonisSpan.ONAH -> {
                                    listOf(target)
                                }

                                OnahBeinonisSpan.FULL_DAY -> {
                                    listOf(
                                        OnahSlot(target.dayDate, Onah.NIGHT),
                                        target.copy(onah = Onah.DAY),
                                    )
                                }
                            }
                        val reason = Reason.OnahBeinonis(s.id, o, day)
                        for ((k, slot) in slots.withIndex()) {
                            if (keep(slot)) add(slot, reason, orZarua && k == 0)
                        }
                    }
                }
            }

            // Haflagah.
            if (interval != null) {
                activeIntervals =
                    when (ves.haflagahKept) {
                        HaflagahKept.LAST_INTERVAL -> listOf(interval)
                        HaflagahKept.UNTIL_PASSED -> activeIntervals.filter { it > interval } + interval
                    }
            } else {
                activeIntervals = emptyList()
            }
            if (ves.haflagah) {
                for (days in activeIntervals.sorted()) {
                    if (kavua.haflagahInterval == days) continue
                    for (o in s.origins) {
                        val slot = o.plusDays(days - 1)
                        if (keep(slot)) add(slot, Reason.Haflagah(s.id, o, days), orZarua = true)
                    }
                }
            }
            kavua.haflagahInterval?.let { days ->
                val slot = s.slot.plusDays(days - 1)
                if (keep(slot)) add(slot, Reason.KavuaHaflagah(days, s.slot, kavua.haflagahIds), orZarua = true)
            }

            // Yom hachodesh: kept whether or not another period comes first.
            if (ves.yomHachodesh) {
                for (o in s.origins) {
                    val (target, moved) = sameDateNextMonth(o.dayDate) ?: continue
                    add(OnahSlot(target, o.onah), Reason.YomHachodesh(s.id, o, moved), orZarua = true)
                }
            }
        }

        // Fixed day of the month: every month from the last match until uprooted.
        kavua.hachodesh?.let { (day, onah, ids, lastMatch) ->
            projectKavuaHachodesh(day, onah, ids, lastMatch, last, ::add)
        }
        return found
    }

    private fun projectKavuaHachodesh(
        dayOfMonth: Int,
        onah: Onah,
        ids: List<String>,
        lastMatch: OnahSlot,
        last: OnahSlot,
        add: (OnahSlot, Reason, Boolean) -> Unit,
    ) {
        val known = sources.lastOrNull()?.slot ?: return
        var misses = 0
        var date = lastMatch.dayDate
        val reason = Reason.KavuaHachodesh(dayOfMonth, ids)
        while (true) {
            date = nextMonthDate(date, dayOfMonth) ?: break
            val slot = OnahSlot(date, onah)
            if (slot > last) break
            if (slot <= known) {
                val hit = sources.any { matchesKavuaDay(it.slot, slot) }
                misses = if (hit) 0 else misses + 1
                if (misses >= ves.kavuaUprootMisses) break
            }
            add(slot, reason, true)
        }
    }

    private fun matchesKavuaDay(
        a: OnahSlot,
        b: OnahSlot,
    ): Boolean = a.dayDate == b.dayDate && (!ves.kavuaSameOnah || a.onah == b.onah)

    /** The date with [dayOfMonth] in the Hebrew month after the one containing [date], skipping missing days. */
    private fun nextMonthDate(
        date: LocalDate,
        dayOfMonth: Int,
    ): LocalDate? {
        var d = date
        repeat(3) {
            d = d.plus(DatePeriod(days = 29))
            for (step in 0..1) {
                val candidate = d.plus(DatePeriod(days = step))
                if (clock.hebrewDate(candidate).day == dayOfMonth) return candidate
            }
        }
        return null
    }

    /** The same Hebrew date one month after [date], with whether it was moved from a missing 30th. */
    private fun sameDateNextMonth(date: LocalDate): Pair<LocalDate, Boolean>? {
        val day = clock.hebrewDate(date).day
        val d29 = date.plus(DatePeriod(days = 29))
        val d30 = date.plus(DatePeriod(days = 30))
        return when {
            clock.hebrewDate(d30).day == day -> d30 to false
            clock.hebrewDate(d29).day == day -> d29 to false
            ves.yomHachodeshMissingDay == MissingMonthDay.FIRST_OF_FOLLOWING_MONTH -> d30 to true
            else -> null
        }
    }

    private fun isPaused(slot: OnahSlot): Boolean =
        pauses.any { (start, end) ->
            slot >= start &&
                (end == null || slot < end)
        }

    /** Finds simple fixed patterns as sources arrive, and uproots them after enough misses. */
    private inner class KavuaTracker {
        private val intervals = mutableListOf<Pair<Int, Source>>()
        private val run = mutableListOf<Source>()
        var haflagahInterval: Int? = null
            private set
        var haflagahIds: List<String> = emptyList()
            private set
        private var haflagahMisses = 0

        /** Day of month, onah, the sightings that set it, and the last of them. */
        var hachodesh: KavuaDay? = null
            private set

        val isActive: Boolean get() = haflagahInterval != null || hachodesh != null

        fun reset() {
            intervals.clear()
            run.clear()
        }

        fun add(
            s: Source,
            interval: Int?,
        ) {
            if (!ves.vesesKavua) return
            val sameOnahAsLast = run.lastOrNull()?.let { !ves.kavuaSameOnah || it.slot.onah == s.slot.onah } ?: true

            // Fixed interval.
            val fixed = haflagahInterval
            if (fixed != null && interval != null) {
                haflagahMisses = if (interval == fixed && sameOnahAsLast) 0 else haflagahMisses + 1
                if (haflagahMisses >= ves.kavuaUprootMisses) {
                    haflagahInterval = null
                    haflagahIds = emptyList()
                    haflagahMisses = 0
                }
            }
            if (interval != null) intervals += interval to s
            val recent = intervals.takeLast(ves.kavuaMatches)
            if (haflagahInterval == null && recent.size == ves.kavuaMatches) {
                val first = recent.first().first
                val onahs = recent.map { it.second.slot.onah }.toSet()
                if (recent.all { it.first == first } && (!ves.kavuaSameOnah || onahs.size == 1)) {
                    haflagahInterval = first
                    haflagahIds = recent.map { it.second.id }
                    haflagahMisses = 0
                }
            }

            // A fixed day of the month already in effect: a match renews it; months passed without one uproot it.
            hachodesh?.let { k ->
                if (clock.hebrewDate(s.slot.dayDate).day == k.dayOfMonth &&
                    (!ves.kavuaSameOnah || s.slot.onah == k.onah)
                ) {
                    hachodesh = k.copy(lastMatch = s.slot)
                } else if (missedMonths(k, s.slot) >= ves.kavuaUprootMisses) {
                    hachodesh = null
                }
            }

            // Fixed day of the month: consecutive months on the same day (and onah).
            val previous = run.lastOrNull()
            val day = clock.hebrewDate(s.slot.dayDate).day
            val continues =
                previous != null &&
                    clock.hebrewDate(previous.slot.dayDate).day == day &&
                    nextMonthDate(previous.slot.dayDate, day) == s.slot.dayDate &&
                    sameOnahAsLast
            if (!continues) run.clear()
            run += s
            if (run.size >= ves.kavuaMatches && hachodesh == null) {
                hachodesh = KavuaDay(day, s.slot.onah, run.takeLast(ves.kavuaMatches).map { it.id }, s.slot)
            }
        }
    }

    /** Kavua dates after the last match and before [until] that had no sighting on them. */
    private fun missedMonths(
        k: KavuaDay,
        until: OnahSlot,
    ): Int {
        var count = 0
        var date = k.lastMatch.dayDate
        while (true) {
            date = nextMonthDate(date, k.dayOfMonth) ?: return count
            val slot = OnahSlot(date, k.onah)
            if (slot >= until) return count
            if (sources.none { matchesKavuaDay(it.slot, slot) }) count++
        }
    }

    private data class KavuaDay(
        val dayOfMonth: Int,
        val onah: Onah,
        val ids: List<String>,
        val lastMatch: OnahSlot,
    )

    private fun buildOnahs(
        found: Map<OnahSlot, MutableList<Reason>>,
        rangeStart: Instant,
        rangeEnd: Instant,
    ): List<VesesOnah> =
        found.entries
            .sortedBy { it.key }
            .mapNotNull { (slot, reasons) ->
                val window = clock.onahWindow(slot.dayDate, slot.onah, place)
                if (window.end <= rangeStart || window.start >= rangeEnd) return@mapNotNull null
                // An or zarua that is also a veses of its own lists the veses first.
                val ordered = reasons.sortedBy { if (it is Reason.OrZarua) 1 else 0 }
                VesesOnah(
                    slot = slot,
                    hebrewDate = clock.hebrewDate(slot.dayDate),
                    start = window.start,
                    end = window.end,
                    reasons = ordered,
                    isApproximate = window.isApproximate,
                )
            }

    private fun flagOnahsOnMikvahNight(found: Map<OnahSlot, MutableList<Reason>>) {
        for (c in cycles) {
            val night = c.mikvahNight ?: continue
            if (c.endedBySighting) continue
            val slot = OnahSlot(c.sevenDays.last().plus(ONE_DAY), Onah.NIGHT)
            if (slot in found) flags += Flag(FlagKind.ONAH_ON_MIKVAH_NIGHT, night, c.hefsekId)
        }
    }

    private companion object {
        val ONE_DAY = DatePeriod(days = 1)
    }
}
