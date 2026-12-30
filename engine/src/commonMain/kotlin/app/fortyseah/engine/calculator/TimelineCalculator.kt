package app.fortyseah.engine.calculator

import app.fortyseah.engine.rules.Cycle
import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.FailedTry
import app.fortyseah.engine.rules.Flag
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.OnahSlot
import app.fortyseah.engine.rules.PendingShailah
import app.fortyseah.engine.rules.PlaceLeft
import app.fortyseah.engine.rules.Reason
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.engine.rules.Timeline
import app.fortyseah.engine.rules.VestStart
import app.fortyseah.engine.rules.askedEachTime
import app.fortyseah.engine.rules.asksAboutBedikah
import app.fortyseah.engine.rules.isBedikah
import app.fortyseah.engine.rules.meantDate
import app.fortyseah.engine.rules.slot
import app.fortyseah.places.Place
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.civilDays
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/**
 * Works out the timeline: makes the steps, runs them in order over the whole history, since vestos depend on earlier
 * periods, and starts over when a first pass shows it must. Onahs and the open cycle take [place]'s times (ADR 0082).
 */
internal class TimelineCalculator(
    private val settings: HalachicSettings,
    private val place: Place,
    /** The places she left on the way to [place]. */
    private val left: List<PlaceLeft>,
    private val clock: HalachicClock,
    /** Nights a vest's own onah keeps her from immersing, with the reasons, found by a first pass; else null. */
    private val blockedNights: Map<OnahSlot, List<Reason>>? = null,
    /** The start of the cycle still open, whose times are [place]'s, where she is now (ADR 0082); null at first. */
    private val openFrom: Instant? = null,
    /** Each hefsek's place of the mikvah that counted for it, found by the first pass (ADR 0082); null until then. */
    private val mikvahPlaces: Map<String, Place>? = null,
) {
    fun compute(
        entries: List<Entry>,
        from: LocalDate,
        to: LocalDate,
    ): Timeline {
        require(from <= to) { "from must not be after to" }
        val sep = settings.separation
        val ves = settings.vestos
        val fixed = settings.fixed
        val askedEachTime = settings.askedEachTime
        // In the order raised; the same flag raised twice is kept once.
        val flags = LinkedHashSet<Flag>()
        val windows = OnahWindows(clock, settings.onahTimes, place)
        val months = MonthDates(clock)
        val beinonis = BeinonisCount(ves, fixed, clock, months)
        val record = VestRecord(ves, clock, windows, flags)
        val onMikvahNight = MikvahNightOnahs(sep, ves, beinonis, flags)

        /** Starts over, with what this pass found: the nights blocked, the open cycle's start, the mikvahs' places. */
        fun again(
            blocked: Map<OnahSlot, List<Reason>>?,
            openStart: Instant?,
            mikvahs: Map<String, Place>?,
        ) = TimelineCalculator(settings, place, left, clock, blocked, openStart, mikvahs).compute(entries, from, to)
        // The bedikah entries in time order, with where each was recorded.
        val bedikahEntries = entries.filter { it.isBedikah }.sortedBy { it.at }
        // The onah of the latest entry she made, estimates for the days ahead left out: a kavua's onah after it is
        // projected, not yet passed, and a day of the seven before its day is over.
        val entered =
            entries
                .filter { !it.deleted && !it.estimated }
                .maxOfOrNull { clock.classify(it.at, it.place).slot }
        val bedikos = SevenDayBedikos(clock, sep, entries, entered, flags)
        val items =
            entries
                .asSequence()
                .filter { !it.deleted && it.type != EntryType.BEDIKAH && it.type != EntryType.MISSED_BEDIKAH }
                // A shailah at the moment of another entry is after it: a bedikah then cancels a hefsek (ADR 0129).
                .sortedWith(compareBy<Entry>({ it.at }, { it.type == EntryType.SHAILAH }, { it.id }))
                .map { EntryMoment(it, clock.classify(it.at, it.place)) }
                .toList()

        val notClean =
            items
                .filter { it.entry.asksAboutBedikah(ShailahOutcome.NIDDAH) }
                .associate { it.entry.id to FailedTry(it.entry.at, it.moment.meantDate(EntryType.HEFSEK)) }
        val walk =
            SeparationWalk(
                sep,
                ves,
                fixed,
                clock,
                place,
                openFrom,
                mikvahPlaces,
                blockedNights,
                flags,
                record,
                onMikvahNight,
                bedikos,
                notClean,
            )
        for (item in items) walk.process(item)
        // An entry made elsewhere: once more, the open cycle on this place's times and each closed one on its mikvah's.
        val open = walk.cycle
        val openElsewhere = open != null && items.any { it.entry.at >= open.start && !it.entry.place.sameSpot(place) }
        val closedElsewhere = items.any { item -> walk.mikvahsAt[item.entry.id]?.sameSpot(item.entry.place) == false }
        if (mikvahPlaces == null && (openElsewhere || closedElsewhere)) {
            return again(blockedNights, open?.start ?: Instant.DISTANT_FUTURE, walk.mikvahsAt)
        }
        val cycles = walk.close()

        val (rangeStart, rangeEnd) = from.civilDays(place.timeZone, to)
        val flows = Flows(ves, record.flows)
        val patterns = KavuaPatterns(ves, fixed, clock, flows, months)
        val kavuahs =
            KavuaFinder(
                ves,
                fixed,
                flags,
                record,
                flows,
                months,
                windows,
                patterns,
                bedikahEntries,
                entered,
            ).find()
        val projection = VestosProjection(ves, fixed, flags, record, cycles, flows, months, beinonis)
        val vestos = projection.project(from, to, kavuahs)
        // A vest's own onah on the mikvah night still ahead, where that moves it: once more, with that night blocked.
        if (blockedNights == null && sep.vestOnahOnMikvahNight.moves) {
            val blocked = onMikvahNight.blockedNights(cycles, projection, kavuahs)
            if (cycles.lastOrNull()?.mikvahNightSlot in blocked) return again(blocked, openFrom, mikvahPlaces)
        }
        onMikvahNight.flag(cycles, vestos.onahs)
        bedikos.flagBeforeSunrise(cycles)
        val seenAt = entries.associate { it.id to it.place }
        val afterTravel = OnahsAfterTravel(ves.onahAfterTravel, clock, windows, place, left, seenAt)
        val builder = OnahBuilder(ves, clock, windows, afterTravel, cycles, bedikahEntries, beinonis)
        val kept = onMikvahNight.withoutSetAside(cycles, vestos.onahs)
        // A bedikah that alone is asked for on a day is asked for on an onah she keeps then too.
        val withChecks = kept.mapValues { (slot, reasons) -> reasons + vestos.checks[slot].orEmpty() }

        val pendingShailahs =
            walk.pendingShailahs.map { pending(it, cycles) }

        return Timeline(
            periods = walk.periods.filter { it.start < rangeEnd && (it.end == null || it.end > rangeStart) },
            onahs = builder.build(withChecks, rangeStart, rangeEnd),
            checks = builder.build(vestos.checks - kept.keys, rangeStart, rangeEnd),
            cycles =
                cycles
                    .mapIndexed { i, c -> c.copy(mikvahHeld = mikvahHeld(c, cycleEnd(cycles, i), pendingShailahs)) }
                    .filterIndexed { i, c -> c.start < rangeEnd && cycleEnd(cycles, i) > rangeStart },
            flags =
                flags
                    // A question only where her rav answered that he is to be asked each time (ADR 0162).
                    .filter { it.question == null || it.question in askedEachTime }
                    .filter { it.at >= rangeStart && it.at < rangeEnd }
                    .sortedBy { it.at },
            vestosPaused = record.paused,
            nursing = record.nursing?.run { windows.of(start).start..<windows.of(endExclusive).start },
            pendingShailahs = pendingShailahs,
            kavuahs = kavuahs.map { it.toKavua(windows) },
            vestStarts =
                record.sources.indices
                    .filterNot { record.sources[it].keptOnce }
                    .map { VestStart(record.sources[it].slot, record.sources.daysAt(it)) },
            bedikahDates = bedikos.dates,
            firstDays = bedikos.firstDays,
            entryDays = walk.entryDays,
        )
    }

    /**
     * [shailah] with when it no longer waits without an answer: mikvah night of its cycle, or the start of the next if
     * sooner. Never, once she entered the mikvah (Code of Jewish Family Purity, p. 24; ADR 0120).
     */
    private fun pending(
        shailah: Entry,
        cycles: List<Cycle>,
    ): PendingShailah {
        val index = cycles.indexOfLast { shailah.id in it.pendingShailahIds && it.mikvahAt == null }
        val night = cycles.getOrNull(index)?.mikvahNight?.takeIf { it > shailah.at }
        val next = if (index < 0) null else cycles.getOrNull(index + 1)?.start
        val date = clock.meantDate(shailah.type, shailah.at, shailah.place)
        return PendingShailah(shailah.id, shailah.at, date, until = listOfNotNull(night, next).minOrNull(), next)
    }

    private fun cycleEnd(
        cycles: List<Cycle>,
        index: Int,
    ): Instant = cycles[index].mikvahAt ?: cycles.getOrNull(index + 1)?.start ?: Instant.DISTANT_FUTURE

    /** [Cycle.mikvahHeld] of [cycle], which ends at [end]. */
    private fun mikvahHeld(
        cycle: Cycle,
        end: Instant,
        pending: List<PendingShailah>,
    ): Boolean =
        cycle.mikvahNight != null && cycle.mikvahNight <= end && pending.any { it.at < end && it.waitsAt(cycle.start) }

    /** The same spot for the times: a label is display only. */
    private fun Place.sameSpot(other: Place): Boolean = copy(label = null) == other.copy(label = null)
}
