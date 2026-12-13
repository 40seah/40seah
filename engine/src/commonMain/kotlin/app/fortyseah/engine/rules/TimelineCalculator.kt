package app.fortyseah.engine.rules

import app.fortyseah.engine.place.Place
import app.fortyseah.engine.time.CalendarDay
import app.fortyseah.engine.time.HalachicClock
import app.fortyseah.engine.time.HalachicMoment
import app.fortyseah.engine.time.Onah
import app.fortyseah.engine.time.civilDays
import app.fortyseah.engine.time.hebrewMonthDays
import app.fortyseah.engine.time.plusDays
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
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
    private val clock: HalachicClock = HalachicClock(settings.time),
) {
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
        val at: Instant,
        val slot: OnahSlot,
        val origins: List<OnahSlot>,
        /** Sources in one segment are counted together for haflagah; a pause starts a new segment. */
        val segment: Int,
        /** Looked at when finding a veses kavua. */
        val countsForKavua: Boolean,
    )

    private val periods = mutableListOf<Period>()
    private val cycles = mutableListOf<Cycle>()
    private val flags = mutableListOf<Flag>()
    private val sources = mutableListOf<Source>()
    private val pendingShailahs = mutableListOf<Entry>()

    /** Stretches of onah slots in which vestos are paused: [first, second), second null when still paused. */
    private val pauses = mutableListOf<Pair<OnahSlot, OnahSlot?>>()

    private var state = PeriodKind.PERMITTED
    private var cycle: Cycle? = null
    private var pendingBeforeMikvah: Instant? = null
    private var segment = 0
    private var pausedSince: OnahSlot? = null
    private var pausedFromInstant: Instant? = null
    private var awaitingResume = false
    private var lastMikvahDate: LocalDate? = null

    /** With [AfterBirth.EXEMPT_24_MONTHS]: vestos stay paused until this slot. */
    private var nursingUntil: OnahSlot? = null

    /** With [VestosRules.noKavuaWithin24MonthsOfBirth]: no kavua from periods before this slot. */
    private var noKavuaUntil: OnahSlot? = null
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
        val waived = flagOnahsOnMikvahNight(vestos)
        val onahs = buildOnahs(vestos - waived, rangeStart, rangeEnd)

        return Timeline(
            periods = periods.filter { it.start < rangeEnd && (it.end == null || it.end > rangeStart) },
            onahs = onahs,
            cycles = cycles.filterIndexed { i, c -> c.start < rangeEnd && cycleEnd(i) > rangeStart },
            flags = flags.filter { it.at >= rangeStart && it.at < rangeEnd }.sortedBy { it.at },
            vestosPausedFrom = pausedFromInstant,
            pendingShailahs =
                pendingShailahs.map {
                    PendingShailah(it.id, it.at, pendingUntil(it), separates = sep.separatedWhileShailahPending)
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
                pause(item, item.slot)
                awaitingResume = true
                if (e.type == EntryType.BIRTH) {
                    val twoYears = OnahSlot(item.slot.dayDate.plus(DatePeriod(months = 24)), item.slot.onah)
                    if (ves.afterBirth == AfterBirth.EXEMPT_24_MONTHS) nursingUntil = twoYears
                    if (ves.noKavuaWithin24MonthsOfBirth) noKavuaUntil = twoYears
                }
                sighting(item, setsVestos = false)
            }

            EntryType.PREGNANCY -> {
                val threeMonths =
                    lastMikvahDate
                        ?.takeIf { ves.pregnancyStops == PregnancyStops.AT_THREE_MONTHS }
                        ?.let { OnahSlot(it.plusDays(THREE_MONTHS_DAYS), Onah.NIGHT) }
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

            EntryType.BEDIKAH -> {
                Unit
            }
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

            ShailahOutcome.CONTINUE -> {
                Unit
            }

            ShailahOutcome.NIDDAH -> {
                sighting(item, setsVestos = sep.shailahNiddahSetsVestos)
            }
        }
    }

    /** Pauses vestos from [from]: the entry's own onah, or later for a pregnancy counted from three months. */
    private fun pause(
        item: Item,
        from: OnahSlot,
    ) {
        if (pausedSince == null) {
            pausedSince = from
            pausedFromInstant =
                if (from == item.slot) item.entry.at else clock.onahWindow(from.dayDate, from.onah, place).start
            pauses += from to null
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
            PeriodKind.PERMITTED -> {
                startCycle(item, isRestart = false, setsVestos = setsVestos)
            }

            PeriodKind.NIDDAH -> {
                val current = cycle!!
                val days = current.startSlot.dayDate.daysUntil(item.slot.dayDate)
                if (sep.missingEntriesAfterDays > 0 && days >= sep.missingEntriesAfterDays) {
                    flags += Flag(FlagKind.MISSING_ENTRIES, e.at, e.id)
                    startCycle(item, isRestart = false, setsVestos = setsVestos)
                }
                // Otherwise it is part of the same flow and changes nothing.
            }

            PeriodKind.SEVEN_DAYS, PeriodKind.BEFORE_MIKVAH -> {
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
                item.slot.dayDate.plusDays(1)
            } else {
                item.slot.dayDate
            }
        val minimum =
            when {
                isRestart -> sep.minimumDaysAfterRestart
                e.type == EntryType.SHAILAH -> sep.minimumDaysAfterShailah
                else -> sep.minimumDaysBeforeHefsek
            }
        val earliest = countFrom.plusDays(minimum - 1)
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
        state = PeriodKind.NIDDAH
        begin(PeriodKind.NIDDAH, e.at, Reason.FromEntry(e.id, e.type))

        if (setsVestos && e.countsForVestos && e.type != EntryType.BIRTH && e.type != EntryType.MISCARRIAGE) {
            val since = pausedSince
            if (since != null && item.slot >= since) {
                if (!awaitingResume) return
                nursingUntil?.let { if (item.slot < it) return }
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
            val kavuaOk = e.countsForKavua && noKavuaUntil.let { it == null || item.slot >= it }
            sources += Source(e.id, e.at, item.slot, origins, segment, kavuaOk)
        }
    }

    private fun hefsek(item: Item) {
        val e = item.entry
        val current = cycle
        if (state != PeriodKind.NIDDAH || current == null) {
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
                day = day.plusDays(1)
            }
        }
        if (day < current.earliestHefsekDate) {
            flags += Flag(FlagKind.HEFSEK_TOO_EARLY, e.at, e.id)
            return
        }
        val sevenDays = (1..7).map { day.plusDays(it) }
        var night = clock.boundaries(sevenDays.last(), e.place)
        var mikvahNight = night.nightfall
        val holiday = clock.calendarDay(sevenDays.last().plusDays(1), e.place)
        val fast = holiday.isYomKippur || holiday.isTishaBav
        val moved =
            if (fast) {
                sep.mikvahNightOnFast == MikvahNightOnFast.NEXT_NIGHT
            } else {
                // Only onto a plain night: one that is Shabbos, Yom Tov or a fast keeps it after the rest day.
                val next = clock.calendarDay(sevenDays.last().plusDays(2), e.place)
                sep.mikvahNightAfterRestDay == MikvahNightAfterRestDay.NEXT_NIGHT &&
                    restDayEndingOn(sevenDays.last(), e.place) != null && !next.isRestDay && !next.isTishaBav
            }
        if (moved) {
            // The next night, with a note on the day.
            flags += Flag(FlagKind.MIKVAH_NIGHT_MOVED, mikvahNight, e.id)
            night = clock.boundaries(sevenDays.last().plusDays(1), e.place)
            mikvahNight = night.nightfall
        }
        if (night.isApproximate) flags += Flag(FlagKind.APPROXIMATE_TIME, mikvahNight, e.id)
        if (!moved) {
            when {
                holiday.isYomKippur -> flags += Flag(FlagKind.MIKVAH_NIGHT_YOM_KIPPUR, mikvahNight, e.id)
                holiday.isTishaBav -> flags += Flag(FlagKind.MIKVAH_NIGHT_TISHA_BAV, mikvahNight, e.id)
            }
        }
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
     * Mikvah night is the evening of the civil date [evening]. When that night is Shabbos or Yom Tov, tevilah stays in
     * its time (YD 197:2); when it is the night after one, she prepares before it, in daylight (Code of Jewish
     * Family Purity, p. 41). Either way she prepares on the last weekday before the run of rest days, since nothing
     * can be prepared in between. Not for a night on Yom Kippur, which is flagged or moved instead.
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
        if (state != PeriodKind.BEFORE_MIKVAH) flags += Flag(FlagKind.MIKVAH_EARLY, e.at, e.id)
        if (current.pendingShailahIds.isNotEmpty()) flags += Flag(FlagKind.MIKVAH_WITH_SHAILAH_PENDING, e.at, e.id)
        pendingBeforeMikvah = null
        lastMikvahDate = item.slot.dayDate
        cycles += current.copy(mikvahId = e.id, mikvahAt = e.at)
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

    /** The hefsek deadline on the civil [date]: sunset, or candle lighting before Shabbos or Yom Tov. */
    fun hefsekDeadline(
        date: LocalDate,
        at: Place,
    ): Instant {
        val day = clock.boundaries(date, at)
        if (sep.hefsekDeadline == HefsekDeadline.SUNSET) return day.sunset
        val today = clock.calendarDay(date, at)
        val tomorrow = clock.calendarDay(date.plusDays(1), at)
        return if (tomorrow.isRestDay && !today.isRestDay) day.candleLighting else day.sunset
    }

    // ---- Vestos ------------------------------------------------------------------------------------------

    /** The first night onah after a source's hefsek, from which onahs are counted for a haflagah in onahs. */
    private val countStart: Map<String, OnahSlot> by lazy {
        (cycles + listOfNotNull(cycle))
            .filter { it.sevenDays.isNotEmpty() }
            .associate { it.startEntryId to OnahSlot(it.sevenDays.first(), Onah.NIGHT) }
    }

    /** Each period's flow, from its first onah through the day of its hefsek (or the earliest hefsek day). */
    private val flows: List<ClosedRange<OnahSlot>> by lazy {
        (cycles + listOfNotNull(cycle)).map { c ->
            val lastDay = c.sevenDays.firstOrNull()?.plusDays(-1) ?: c.earliestHefsekDate
            c.startSlot..OnahSlot(lastDay, Onah.DAY)
        }
    }

    /** The interval between two sources: days, both counted; or onahs from [previous]'s hefsek. */
    private fun interval(
        previous: Source,
        s: Source,
    ): Int? =
        when (ves.haflagahCount) {
            HaflagahCount.DAYS_ONSET_TO_ONSET -> {
                previous.slot.dayDate.daysUntil(s.slot.dayDate) + 1
            }

            HaflagahCount.ONAHS_HEFSEK_TO_ONSET -> {
                countStart[previous.id]?.let { (s.slot.index - it.index + 1).toInt() }?.takeIf { it > 0 }
            }
        }

    /** The onah [interval] after [s], counted from [origin] in days, or from [s]'s hefsek in onahs. */
    private fun afterInterval(
        s: Source,
        origin: OnahSlot,
        interval: Int,
    ): OnahSlot? =
        when (ves.haflagahCount) {
            HaflagahCount.DAYS_ONSET_TO_ONSET -> origin.plusDays(interval - 1)
            HaflagahCount.ONAHS_HEFSEK_TO_ONSET -> countStart[s.id]?.plusOnahs(interval - 1)
        }

    private val inOnahs get() = ves.haflagahCount == HaflagahCount.ONAHS_HEFSEK_TO_ONSET

    /** Onah slots with their reasons, in the order the reasons were found. */
    private fun projectVestos(
        from: LocalDate,
        to: LocalDate,
        kavuahs: KavuaResult,
    ): Map<OnahSlot, MutableList<Reason>> {
        val found = LinkedHashMap<OnahSlot, MutableList<Reason>>()
        val last = OnahSlot(to.plusDays(2), Onah.DAY)
        // An onah since the last period that still awaits its required bedikah keeps her separated into the range.
        val held = cycles.lastOrNull()?.startSlot?.takeIf { ves.bedikahOnOnah == BedikahOnOnah.REQUIRED }
        val first = listOfNotNull(OnahSlot(from.plusDays(-2), Onah.NIGHT), held).min()

        fun open(slot: OnahSlot) = !isPaused(slot) && !isSkipped(slot) && slot in first..last

        fun add(
            slot: OnahSlot,
            reason: Reason,
            orZarua: Boolean,
        ) {
            if (isPaused(slot) || isSkipped(slot)) return
            if (slot in first..last) found.getOrPut(slot) { mutableListOf() } += reason
            val kavua = reason is Reason.KavuaHaflagah || reason is Reason.KavuaHachodesh || reason is Reason.Kavua
            if (orZarua && ves.orZarua && (kavua || ves.orZaruaFor == OrZaruaFor.EVERY_VESES)) {
                val before = slot.plusOnahs(-1)
                if (open(before)) found.getOrPut(before) { mutableListOf() } += Reason.OrZarua(reason)
            }
        }

        /** The onah [target] alone, or both onahs of its day; the or zarua goes before the first. */
        fun addSpan(
            target: OnahSlot,
            span: OnahBeinonisSpan,
            reason: Reason,
            orZarua: Boolean,
            keep: (OnahSlot) -> Boolean = { true },
        ) {
            val slots =
                when (span) {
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
            for ((k, slot) in slots.withIndex()) {
                if (keep(slot)) add(slot, reason, orZarua && k == 0)
            }
        }

        var activeIntervals = listOf<Int>()
        val longCycles = LongCycleTracker()
        for ((i, s) in sources.withIndex()) {
            val previous = sources.getOrNull(i - 1)?.takeIf { it.segment == s.segment }
            val next = sources.getOrNull(i + 1)
            // Vestos that belong to the latest period end when the next period begins.
            val until = next?.slot

            fun keep(slot: OnahSlot) = until == null || slot <= until

            val days = previous?.let { it.slot.dayDate.daysUntil(s.slot.dayDate) + 1 }
            val interval = previous?.let { interval(it, s) }
            if (previous == null) longCycles.reset()
            longCycles.add(days)
            val inEffect = kavuahs.set.filter { it.inEffectAt(s.slot) }

            // Onah beinonis.
            val beinonis =
                ves.onahBeinonis && inEffect.none { it.cancelsOnahBeinonis } && !longCycles.exempt
            if (beinonis) {
                for (o in s.origins) {
                    if (ves.onahBeinonisDay30) {
                        addSpan(
                            o.plusDays(29),
                            ves.onahBeinonisSpan,
                            Reason.OnahBeinonis(s.id, o, 30),
                            ves.orZaruaBeforeBeinonis,
                            ::keep,
                        )
                    }
                    if (ves.onahBeinonisDay31) {
                        addSpan(
                            o.plusDays(30),
                            ves.onahBeinonisDay31Span,
                            Reason.OnahBeinonis(s.id, o, 31),
                            ves.orZaruaOnDay31,
                            ::keep,
                        )
                    }
                    if (ves.onahBeinonisOnDate) {
                        for ((target, _) in sameDateNextMonth(o.dayDate)) {
                            val count = o.dayDate.daysUntil(target) + 1
                            addSpan(
                                OnahSlot(target, o.onah),
                                ves.onahBeinonisSpan,
                                Reason.OnahBeinonis(s.id, o, count, onDate = true),
                                ves.orZaruaBeforeBeinonis,
                                ::keep,
                            )
                        }
                    }
                }
            }

            // Haflagah.
            activeIntervals =
                when {
                    interval == null -> emptyList()
                    ves.haflagahKept == HaflagahKept.LAST_INTERVAL -> listOf(interval)
                    else -> activeIntervals.filter { it > interval } + interval
                }
            if (ves.haflagah) {
                val fixed =
                    inEffect
                        .filter { it.pattern.kind == KavuaKind.HAFLAGAH }
                        .map { it.pattern.value }
                        .toSet()
                for (n in activeIntervals.sorted()) {
                    if (n in fixed) continue
                    val origins = if (inOnahs) listOf(s.slot) else s.origins
                    for (o in origins) {
                        val slot = afterInterval(s, o, n) ?: continue
                        if (keep(slot)) add(slot, Reason.Haflagah(s.id, o, n, inOnahs), orZarua = true)
                    }
                }
            }
            for (k in inEffect) {
                val n = k.nextInterval[s.slot] ?: continue
                val slot = afterInterval(s, s.slot, n) ?: continue
                if (keep(slot)) add(slot, k.reason(n, s.slot), orZarua = true)
            }

            // Yom hachodesh: kept whether or not another period comes first.
            if (ves.yomHachodesh) {
                for (o in s.origins) {
                    for ((target, moved) in sameDateNextMonth(o.dayDate)) {
                        val slot = OnahSlot(target, o.onah)
                        addSpan(slot, ves.yomHachodeshSpan, Reason.YomHachodesh(s.id, o, moved), orZarua = true)
                        // A date she was already niddah on, from a later flow, was never tested: kept once more.
                        val untested = flows.any { slot > it.start && slot <= it.endInclusive && it.start > s.slot }
                        if (ves.yomHachodeshDuringFlow == HachodeshDuringFlow.CARRIED && untested) {
                            for ((again, movedAgain) in sameDateNextMonth(target)) {
                                addSpan(
                                    OnahSlot(again, o.onah),
                                    ves.yomHachodeshSpan,
                                    Reason.YomHachodesh(s.id, o, movedAgain, carried = true),
                                    orZarua = true,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Kavuahs that repeat on the calendar: every expected date from the one that set them until uprooted.
        for (k in kavuahs.set) {
            for (slot in k.repeats) {
                if (slot > last) break
                add(slot, k.reason(0, slot), orZarua = true)
            }
        }
        return found
    }

    /** With [VestosRules.skipDaysAfterSighting]: an onah in the days after a period began, when she is niddah. */
    private fun isSkipped(slot: OnahSlot): Boolean {
        val days = ves.skipDaysAfterSighting
        if (days == 0) return false
        return sources.any { slot > it.slot && slot.dayDate < it.slot.dayDate.plusDays(days) }
    }

    /** Whether onah beinonis is set aside for long cycles, from the intervals in days so far. */
    private inner class LongCycleTracker {
        private val recent = mutableListOf<Int>()
        var exempt = false
            private set
        private var longRun = 0
        private var shortRun = 0

        fun reset() {
            recent.clear()
            exempt = false
            longRun = 0
            shortRun = 0
        }

        fun add(days: Int?) {
            if (days == null) return
            recent += days
            when (ves.onahBeinonisLongCycles) {
                LongCycles.NEVER -> {
                    exempt = false
                }

                LongCycles.AFTER_THREE_LONG -> {
                    if (days > 31) {
                        longRun++
                        shortRun = 0
                    } else {
                        shortRun++
                        longRun = 0
                    }
                    if (longRun >= LONG_CYCLE_RUN) exempt = true
                    if (shortRun >= LONG_CYCLE_RUN) exempt = false
                }

                LongCycles.TWO_DAYS_AWAY -> {
                    val last = recent.takeLast(LONG_CYCLE_RUN)
                    exempt = last.size == LONG_CYCLE_RUN && (last.all { it >= 32 } || last.all { it <= 28 })
                }
            }
        }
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

        /** The source or expected onah at which it was uprooted, or null while in effect. */
        var uprootedAt: OnahSlot? = null

        fun inEffectAt(slot: OnahSlot): Boolean = slot >= setSlot && uprootedAt.let { it == null || slot < it }

        fun toKavua() = Kavua(pattern, automatic, cancelsOnahBeinonis, setAt, uprootedAt != null)

        fun reason(
            interval: Int,
            from: OnahSlot,
        ): Reason =
            when (pattern.kind) {
                KavuaKind.HAFLAGAH -> Reason.KavuaHaflagah(interval, from, pattern.sightingIds, pattern.inOnahs)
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
        if (!ves.vesesKavua) return KavuaResult(emptyList(), emptyList())
        val kavuaSources = sources.filter { it.countsForKavua }
        val patterns = findPatterns(kavuaSources)
        val decisions = settings.kavuaDecisions.associateBy { it.key }
        val set = mutableListOf<SetKavua>()
        val suggestions = mutableListOf<KavuaPattern>()
        for ((pattern, setSource) in patterns.sortedBy { it.second.slot }) {
            val decision = decisions[pattern.key]
            val automatic =
                ves.kavuaActivation == KavuaActivation.AUTOMATIC_SIMPLE &&
                    (pattern.kind == KavuaKind.HAFLAGAH || pattern.kind == KavuaKind.YOM_HACHODESH)
            val accepted = decision?.choice == KavuaChoice.ACCEPTED
            val kept = accepted || (automatic && decision?.choice != KavuaChoice.IGNORED)
            val k =
                SetKavua(
                    pattern,
                    setSource.slot,
                    setSource.at,
                    automatic = !accepted,
                    cancelsOnahBeinonis = decision?.cancelsOnahBeinonis ?: !ves.onahBeinonisWithKavua,
                )
            follow(k, kavuaSources)
            // The same veses already in effect (a broken run that started again) is not set twice.
            val twin = set.any { it.pattern.sameVesesAs(pattern) && it.inEffectAt(setSource.slot) }
            when {
                twin -> {
                    Unit
                }

                kept -> {
                    set += k
                    flagOffPattern(k, kavuaSources)
                }

                decision == null && ves.suggestKavua && k.uprootedAt == null -> {
                    suggestions += pattern
                }
            }
        }
        // A day-of-week pattern whose interval is already a fixed haflagah adds nothing to suggest.
        val shown =
            suggestions.filterNot { p ->
                p.kind == KavuaKind.DAY_OF_WEEK &&
                    set.any {
                        it.uprootedAt == null && it.pattern.kind == KavuaKind.HAFLAGAH &&
                            it.pattern.value == p.value * 7 && it.pattern.onah == p.onah
                    }
            }
        return KavuaResult(set, shown)
    }

    private fun KavuaPattern.sameVesesAs(other: KavuaPattern): Boolean =
        kind == other.kind && value == other.value && step == other.step && onah == other.onah &&
            inOnahs == other.inOnahs && kind != KavuaKind.DILUG_HAFLAGAH && kind != KavuaKind.DILUG_YOM_HACHODESH

    /** Whether [s] falls in the pattern's onah, when the onah matters. */
    private fun onahMatches(
        pattern: KavuaPattern,
        s: Source,
    ): Boolean = !ves.kavuaSameOnah || s.slot.onah == pattern.onah

    /** Works out where [k] expects periods after it was set, and when enough misses uproot it. */
    private fun follow(
        k: SetKavua,
        kavuaSources: List<Source>,
    ) {
        val p = k.pattern
        val start = kavuaSources.indexOfFirst { it.slot == k.setSlot }
        when (p.kind) {
            KavuaKind.HAFLAGAH, KavuaKind.DILUG_HAFLAGAH -> {
                // The interval expected next: fixed, or growing by the step with each match.
                val matches = ves.kavuaMatches
                var expected = if (p.kind == KavuaKind.HAFLAGAH) p.value else p.value + p.step * matches
                var misses = 0
                k.nextInterval[k.setSlot] = expected
                for (j in start + 1 until kavuaSources.size) {
                    val s = kavuaSources[j]
                    val prev = kavuaSources[j - 1].takeIf { it.segment == s.segment }
                    val got = prev?.let { interval(it, s) }
                    if (got != null) {
                        if (got == expected && onahMatches(p, s)) {
                            misses = 0
                            if (p.kind == KavuaKind.DILUG_HAFLAGAH) expected += p.step
                        } else {
                            misses++
                            if (misses >= ves.kavuaUprootMisses) {
                                k.uprootedAt = s.slot
                                return
                            }
                        }
                    }
                    if (expected > 0) k.nextInterval[s.slot] = expected
                }
            }

            else -> {
                val known = sources.lastOrNull()?.slot ?: return
                var misses = 0
                var slot = k.setSlot
                // Enough to reach past any range asked for: a year of months or weeks beyond the last entry.
                repeat(MAX_REPEATS) {
                    val nextDate = nextExpected(p, slot.dayDate) ?: return
                    slot = OnahSlot(nextDate, p.onah)
                    if (slot <= known) {
                        val hit = kavuaSources.any { it.slot.dayDate == slot.dayDate && onahMatches(p, it) }
                        misses = if (hit) 0 else misses + 1
                        if (misses >= ves.kavuaUprootMisses) {
                            k.uprootedAt = slot
                            return
                        }
                    }
                    k.repeats += slot
                    if (slot.dayDate > known.dayDate.plusDays(REPEAT_AHEAD_DAYS)) return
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

            KavuaKind.DILUG_YOM_HACHODESH -> {
                val sameDay = nextMonthDate(date)
                val target = sameDay?.plusDays(p.step)
                val month = sameDay?.let { clock.hebrewDate(it).month }
                when {
                    target == null -> null
                    ves.dilugCrossesMonth || clock.hebrewDate(target).month == month -> target
                    else -> null
                }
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
            val onPattern =
                when (p.kind) {
                    KavuaKind.HAFLAGAH, KavuaKind.DILUG_HAFLAGAH -> {
                        val prev = kavuaSources.getOrNull(j - 1)?.takeIf { it.segment == s.segment }
                        val expected = prev?.let { k.nextInterval[it.slot] }
                        prev == null || (expected == interval(prev, s) && onahMatches(p, s))
                    }

                    else -> {
                        k.repeats.any { it.dayDate == s.slot.dayDate && onahMatches(p, s) }
                    }
                }
            if (!onPattern) flags += Flag(FlagKind.KAVUA_OFF_PATTERN, s.at, s.id)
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
            inOnahs: Boolean = false,
        ) {
            val p = KavuaPattern(kind, set.last().slot.onah, value, step, inOnahs, set.map { it.id })
            if (p.key !in found) found[p.key] = p to set.last()
        }
        val m = ves.kavuaMatches

        fun linked(j: Int) = !ves.kavuaSameOnah || ks[j].slot.onah == ks[j - 1].slot.onah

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
        for (j in 1 until ks.size) {
            val n = intervalAt(j)
            if (n == null) {
                runLength = 0
                dilugLength = 0
                continue
            }
            val firstOk = !ves.kavuaSameOnah || !ves.kavuaFirstSightingSameOnah || linked(j)
            if (runLength > 0 && n == runValue && linked(j)) {
                runLength++
            } else if (firstOk) {
                runStart = j - 1
                runValue = n
                runLength = 1
            } else {
                runLength = 0
            }
            if (runLength >= m) {
                val set = ks.subList(runStart, runStart + m + 1)
                record(KavuaKind.HAFLAGAH, runValue, 0, set, inOnahs)
                if (!inOnahs && runValue % 7 == 0) record(KavuaKind.DAY_OF_WEEK, runValue / 7, 0, set)
            }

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
            } else if (firstOk) {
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
                    inOnahs,
                )
            }
        }

        // Day of the month: the same day, or a day that steps, in consecutive months.
        var dateRun = 0
        var dateStart = 0
        var stepRun = 0
        var stepStart = 0
        var step = 0
        for (j in ks.indices) {
            val day = clock.hebrewDate(ks[j].slot.dayDate).day
            val prev = ks.getOrNull(j - 1)?.takeIf { it.segment == ks[j].segment }
            val prevDay = prev?.let { clock.hebrewDate(it.slot.dayDate).day }
            val sameDayNext = prev?.let { nextMonthDate(it.slot.dayDate) }
            val nextMonth = sameDayNext?.let { clock.hebrewDate(it) }
            val here = clock.hebrewDate(ks[j].slot.dayDate)
            val inNextMonth = nextMonth != null && here.month == nextMonth.month && here.year == nextMonth.year
            val link = prev != null && linked(j)

            if (link && sameDayNext == ks[j].slot.dayDate) {
                dateRun++
            } else {
                dateStart = j
                dateRun = 1
            }
            if (dateRun >= m) record(KavuaKind.YOM_HACHODESH, day, 0, ks.subList(dateStart, dateStart + m))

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
                record(KavuaKind.DILUG_YOM_HACHODESH, clock.hebrewDate(set.first().slot.dayDate).day, step, set)
            }
        }

        // Sirug: the same day every second month, with no sighting on it in the months between.
        for (a in ks) {
            val day = clock.hebrewDate(a.slot.dayDate).day
            val chain = mutableListOf(a)
            while (chain.size < m) {
                val tail = chain.last()
                val between = nextMonthDate(tail.slot.dayDate) ?: break
                val target = nextMonthDate(between) ?: break
                if (ks.any { it.slot.dayDate == between }) break
                val hit =
                    ks.firstOrNull {
                        it.slot.dayDate == target && it.segment == tail.segment &&
                            (!ves.kavuaSameOnah || it.slot.onah == tail.slot.onah)
                    } ?: break
                chain += hit
            }
            if (chain.size < m) continue
            // Only from the start of a chain, so one sirug is one pattern.
            val before = previousMonthDate(previousMonthDate(a.slot.dayDate))
            val continues =
                before != null &&
                    ks.any { it.slot.dayDate == before && (!ves.kavuaSameOnah || it.slot.onah == a.slot.onah) }
            if (!continues) record(KavuaKind.SIRUG, day, 2, chain)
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

    /** The same day of the Hebrew month as [date], one month back; null when that month is too short. */
    private fun previousMonthDate(date: LocalDate?): LocalDate? {
        if (date == null) return null
        val day = clock.hebrewDate(date).day
        return dayOfMonth(hebrewMonthDays(date.plusDays(-day), clock::hebrewDate).start, day)
    }

    /**
     * The same day of the Hebrew month as [date] in the next month that has it. Looks three months on: null for
     * a 30th followed by three months of 29 days.
     */
    private fun nextMonthDate(date: LocalDate): LocalDate? {
        val day = clock.hebrewDate(date).day
        var first = nextMonthStart(date)
        repeat(3) {
            dayOfMonth(first, day)?.let { return it }
            first = nextMonthStart(first)
        }
        return null
    }

    /**
     * The same Hebrew date one month after [date], each with whether it was moved from a missing 30th. Usually one
     * date; none or two when the month lacks the date, per [VestosRules.yomHachodeshMissingDay].
     */
    private fun sameDateNextMonth(date: LocalDate): List<Pair<LocalDate, Boolean>> {
        val first = nextMonthStart(date)
        dayOfMonth(first, clock.hebrewDate(date).day)?.let { return listOf(it to false) }
        val firstOfFollowing = nextMonthStart(first)
        val lastOfMonth = firstOfFollowing.plusDays(-1)
        return when (ves.yomHachodeshMissingDay) {
            MissingMonthDay.SKIP -> emptyList()
            MissingMonthDay.FIRST_OF_FOLLOWING_MONTH -> listOf(firstOfFollowing to true)
            MissingMonthDay.LAST_OF_MONTH -> listOf(lastOfMonth to true)
            MissingMonthDay.BOTH -> listOf(lastOfMonth to true, firstOfFollowing to true)
        }
    }

    private fun isPaused(slot: OnahSlot): Boolean =
        pauses.any { (start, end) ->
            slot >= start &&
                (end == null || slot < end)
        }

    private fun buildOnahs(
        found: Map<OnahSlot, MutableList<Reason>>,
        rangeStart: Instant,
        rangeEnd: Instant,
    ): List<VesesOnah> =
        found.entries
            .sortedBy { it.key }
            .mapNotNull { (slot, reasons) ->
                val window = clock.onahWindow(slot.dayDate, slot.onah, place)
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

    /**
     * Flags an onah on mikvah night, and returns the or zarua onahs that give way to it under
     * [VestosRules.orZaruaWaivedOnMikvahNight].
     */
    private fun flagOnahsOnMikvahNight(found: Map<OnahSlot, MutableList<Reason>>): Set<OnahSlot> {
        val waived = mutableSetOf<OnahSlot>()
        for (c in cycles) {
            val night = c.mikvahNight ?: continue
            if (c.endedBySighting) continue
            val slot = OnahSlot(clock.classify(night, place).dayDate, Onah.NIGHT)
            val reasons = found[slot] ?: continue
            if (ves.orZaruaWaivedOnMikvahNight && reasons.all { it is Reason.OrZarua }) {
                waived += slot
            } else {
                flags += Flag(FlagKind.ONAH_ON_MIKVAH_NIGHT, night, c.hefsekId)
            }
        }
        return waived
    }

    /**
     * The bedikah an onah with [reasons] calls for, the most any of them asks, or null for none. Onah beinonis (day 31
     * only with [VestosRules.bedikahOnDay31]) and a vest kavua ask for [VestosRules.bedikahOnOnah] (SA 184:9 with the
     * Rema), an irregular vest for
     * [VestosRules.bedikahOnIrregular]; an or zarua alone asks for none.
     */
    private fun bedikahAfter(reasons: List<Reason>): BedikahOnOnah? =
        reasons
            .mapNotNull {
                when (it) {
                    is Reason.OnahBeinonis -> ves.bedikahOnOnah.takeIf { _ -> !it.isDay31 || ves.bedikahOnDay31 }
                    is Reason.KavuaHaflagah, is Reason.KavuaHachodesh, is Reason.Kavua -> ves.bedikahOnOnah
                    is Reason.Haflagah, is Reason.YomHachodesh -> ves.bedikahOnIrregular
                    else -> null
                }
            }.maxOrNull()
            ?.takeIf { it != BedikahOnOnah.NONE }

    /** Day 31 of onah beinonis, not the Shach's date onah: the booklet asks for no bedikah after it (pp. 68 to 69). */
    private val Reason.OnahBeinonis.isDay31: Boolean get() = day == 31 && !onDate

    private companion object {
        const val THREE_MONTHS_DAYS = 90
        const val LONG_CYCLE_RUN = 3
        const val MAX_REPEATS = 400
        const val REPEAT_AHEAD_DAYS = 800
    }
}
