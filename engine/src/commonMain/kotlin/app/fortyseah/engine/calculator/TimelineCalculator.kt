package app.fortyseah.engine.calculator

import app.fortyseah.engine.rules.BedikahDate
import app.fortyseah.engine.rules.BedikahFrom
import app.fortyseah.engine.rules.Cycle
import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.Flag
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.OnahSlot
import app.fortyseah.engine.rules.PendingShailah
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.Reason
import app.fortyseah.engine.rules.Timeline
import app.fortyseah.engine.rules.VestOnahOnMikvahNight
import app.fortyseah.engine.rules.VestStart
import app.fortyseah.engine.rules.bedikahDates
import app.fortyseah.engine.rules.countNeedsBedikah
import app.fortyseah.engine.rules.countedDays
import app.fortyseah.engine.rules.isBedikah
import app.fortyseah.engine.rules.leavesToRav
import app.fortyseah.engine.rules.missedBedikahDates
import app.fortyseah.engine.rules.settled
import app.fortyseah.engine.rules.slot
import app.fortyseah.engine.rules.uncountedDays
import app.fortyseah.places.Place
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.civilDays
import app.fortyseah.zmanim.plusDays
import kotlinx.datetime.LocalDate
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
    private val fixed = settings.fixed

    /** In the order raised; the same flag raised twice is kept once. */
    private val flags = LinkedHashSet<Flag>()
    private val windows = OnahWindows(clock, settings.onahTimes, place)
    private val months = MonthDates(clock)
    private val beinonis = BeinonisRules(ves, fixed, clock, months)
    private val record = VestRecord(ves, clock, windows, flags)
    private val onMikvahNight = MikvahNightOnahs(sep, ves, beinonis, flags)

    fun compute(
        entries: List<Entry>,
        from: LocalDate,
        to: LocalDate,
    ): Timeline {
        require(from <= to) { "from must not be after to" }
        // The bedikah entries in time order, with where each was recorded.
        val bedikahEntries = entries.filter { it.isBedikah }.sortedBy { it.at }
        // The onah of the latest entry she made, estimates for the days ahead left out: a kavua's onah after it is
        // projected, not yet passed, and a day of the seven before its day is over.
        val entered =
            entries
                .filter { !it.deleted && !it.estimated }
                .maxOfOrNull { clock.classify(it.at, it.place).slot }
        // Each bedikah entry's day, by the setting for when a bedikah counts from.
        val bedikahDates = clock.bedikahDates(entries, sep.bedikahFrom)
        // Days of the seven days she said she did not check on, where the setting asks her.
        val missedDays = mutableSetOf<LocalDate>()
        // Days already over whose recorded bedikos all count for no day, by that setting.
        val overUncounted = mutableSetOf<LocalDate>()
        if (sep.missedBedikahDay.asksHer) {
            missedDays += clock.missedBedikahDates(entries)
            // A day whose bedikos all count for no day, too early or late, is missed too, once it is over (an entry made on
            // a later Hebrew day): the stricter side. Only day 1 and the last move it.
            val over = entered?.dayDate
            overUncounted += bedikahDates.values.uncountedDays.filter { over != null && it < over }
            missedDays += overUncounted
        }
        val items =
            entries
                .asSequence()
                .filter { !it.deleted && it.type != EntryType.BEDIKAH && it.type != EntryType.MISSED_BEDIKAH }
                .sortedWith(compareBy<Entry>({ it.at }, { it.id }))
                .map { EntryMoment(it, clock.classify(it.at, it.place)) }
                .toList()

        val walk =
            SeparationWalk(
                settings,
                clock,
                place,
                openFrom,
                mikvahPlaces,
                blockedNights,
                flags,
                record,
                onMikvahNight,
                missedDays,
                overUncounted,
            )
        for (item in items) walk.process(item)
        // An entry made elsewhere: once more, the open cycle on this place's times and each closed one on its mikvah's.
        val open = walk.open
        val openElsewhere = open != null && items.any { it.entry.at >= open.start && !it.entry.place.sameSpot(place) }
        val closedElsewhere = items.any { item -> walk.mikvahsAt[item.entry.id]?.sameSpot(item.entry.place) == false }
        if (mikvahPlaces == null && (openElsewhere || closedElsewhere)) {
            val openStart = open?.start ?: Instant.DISTANT_FUTURE
            return TimelineCalculator(
                settings,
                place,
                clock,
                blockedNights,
                openStart,
                walk.mikvahsAt,
            ).compute(entries, from, to)
        }
        walk.close()
        val cycles = walk.cycles

        val (rangeStart, rangeEnd) = from.civilDays(place.timeZone, to)
        val flows = Flows(ves, cycles)
        val patterns = KavuaPatterns(ves, fixed, clock, flags, flows, months)
        val kavuahs =
            KavuaFinder(
                settings,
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
        if (blockedNights == null && sep.vestOnahOnMikvahNight == VestOnahOnMikvahNight.MOVES) {
            val blocked = blockedNights(cycles, projection, kavuahs)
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
        onMikvahNight.flag(cycles, vestos)
        flagBedikosBeforeSunrise(entries, bedikahDates, cycles)
        val onahs =
            OnahBuilder(ves, clock, place, windows, cycles, record, bedikahEntries, beinonis)
                .build(vestos, rangeStart, rangeEnd)

        // A question is raised only where her preset leaves it to her rav, and until he answers (ADRs 0086, 0087).
        val answered = settled(settings.ravAnswers)

        fun raised(question: RavQuestion?) =
            question == null || (question !in answered && settings.leavesToRav(question))
        return Timeline(
            periods = walk.periods.filter { it.start < rangeEnd && (it.end == null || it.end > rangeStart) },
            onahs = onahs,
            cycles = cycles.filterIndexed { i, c -> c.start < rangeEnd && cycleEnd(cycles, i) > rangeStart },
            flags =
                flags
                    .filter { it.at >= rangeStart && it.at < rangeEnd && raised(it.question) }
                    .sortedBy { it.at },
            vestosPausedFrom = record.pausedFromInstant,
            nursing = record.nursing?.run { windows.of(start).start..<windows.of(endExclusive).start },
            pendingShailahs =
                walk.pendingShailahs.map {
                    PendingShailah(it.id, it.at, pendingUntil(cycles, it))
                },
            kavuaSuggestions = kavuahs.suggestions,
            kavuahs = kavuahs.set.map { it.toKavua(windows) },
            vestStarts =
                record.sources.indices
                    .filterNot { record.sources[it].keptOnce }
                    .map { VestStart(record.sources[it].slot, record.sources.daysAt(it)) },
            bedikahDates = bedikahDates,
        )
    }

    /** Mikvah night of the cycle the shailah was asked in, if it was asked during that cycle's seven days. */
    private fun pendingUntil(
        cycles: List<Cycle>,
        shailah: Entry,
    ): Instant? = cycles.lastOrNull { shailah.id in it.pendingShailahIds }?.mikvahNight?.takeIf { it > shailah.at }

    private fun cycleEnd(
        cycles: List<Cycle>,
        index: Int,
    ): Instant = cycles[index].mikvahAt ?: cycles.getOrNull(index + 1)?.start ?: Instant.DISTANT_FUTURE

    /** The same spot for the times: a label is display only. */
    private fun Place.sameSpot(other: Place): Boolean = copy(label = null) == other.copy(label = null)

    /** The nights a vest's own onah keeps her from immersing on, from the mikvah night still ahead, if any. */
    private fun blockedNights(
        cycles: List<Cycle>,
        projection: VestosProjection,
        kavuahs: KavuaResult,
    ): Map<OnahSlot, List<Reason>> {
        val ahead = cycles.lastOrNull()?.takeIf { it.mikvahNightAhead }?.mikvahNightSlot ?: return emptyMap()
        return projection
            .project(ahead.dayDate, ahead.dayDate.plusDays(SeparationWalk.MAX_MOVE_DAYS), kavuahs)
            .filterKeys { it.onah == Onah.NIGHT }
            .mapValues { (_, reasons) -> reasons.filter(onMikvahNight::blocksMikvahNight) }
            .filterValues { it.isNotEmpty() }
    }

    /** A bedikah of the seven days after dawn but before sunrise, which counts for no day by the setting. */
    private fun flagBedikosBeforeSunrise(
        entries: List<Entry>,
        bedikahDates: Map<String, BedikahDate>,
        cycles: List<Cycle>,
    ) {
        if (sep.bedikahFrom != BedikahFrom.SUNRISE) return
        val fromDawn = clock.bedikahDates(entries, BedikahFrom.DAWN)
        // Only where the day has no bedikah that counts, and the count needs one: then the question changes it.
        val counted = bedikahDates.values.countedDays
        for (e in entries) {
            val fromSunrise = bedikahDates[e.id] ?: continue
            // Not for a count a sighting cancelled. It is recorded, so raised whatever she ticks.
            val needed = cycles.any { !it.endedBySighting && it.countNeedsBedikah(fromSunrise.date) }
            if (!needed || fromSunrise.date in counted || fromSunrise.tooEarly == null) continue
            if (fromDawn.getValue(e.id).tooEarly == null) {
                flags += Flag.ask(RavQuestion.BEDIKAH_BEFORE_SUNRISE, e.at, e.id)
            }
        }
    }
}
