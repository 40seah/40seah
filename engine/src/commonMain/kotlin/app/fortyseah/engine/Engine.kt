package app.fortyseah.engine

import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.BedikahOnOnah
import app.fortyseah.engine.rules.Cycle
import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.NextEntry
import app.fortyseah.engine.rules.PeriodKind
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.engine.rules.Status
import app.fortyseah.engine.rules.Timeline
import app.fortyseah.engine.rules.TimelineCalculator
import app.fortyseah.engine.rules.asksAboutBedikah
import app.fortyseah.engine.rules.hefsekDeadline
import app.fortyseah.engine.rules.isBedikah
import app.fortyseah.engine.time.HalachicClock
import app.fortyseah.engine.time.dayNumberOn
import app.fortyseah.engine.time.plusDays
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** The halachic engine: pure functions from the user's entries and settings to everything else. */
object Engine {
    /** How far ahead [status] looks for the next onah. */
    const val LOOK_AHEAD_DAYS: Int = 62

    /** How far back [status] looks for an onah still waiting for its bedikah. */
    const val LOOK_BACK_DAYS: Int = 35

    /**
     * Projected onahs take their times from [place], where she is now; entries use their own. A [clock] the caller
     * keeps (matching [settings]) lets its cached zmanim serve the next run.
     */
    fun computeTimeline(
        entries: List<Entry>,
        settings: HalachicSettings,
        place: Place,
        from: LocalDate,
        to: LocalDate,
        clock: HalachicClock = HalachicClock(settings.time),
    ): Timeline = TimelineCalculator(settings, place, clock).compute(entries, from, to)

    /** Where things stand at [now] at [place], and what the button offers next. [clock] as for [computeTimeline]. */
    fun status(
        entries: List<Entry>,
        settings: HalachicSettings,
        place: Place,
        now: Instant,
        clock: HalachicClock = HalachicClock(settings.time),
    ): Status {
        val today = now.toLocalDateTime(place.timeZone).date
        val timeline =
            computeTimeline(
                entries,
                settings,
                place,
                today.plusDays(-LOOK_BACK_DAYS),
                today.plusDays(LOOK_AHEAD_DAYS),
                clock,
            )
        val period = timeline.periods.last { it.start <= now }
        val cycle = timeline.cycles.lastOrNull { it.start <= now }
        val dayDate = clock.classify(now, place).dayDate
        val inCycle = period.kind != PeriodKind.PERMITTED && cycle != null

        val niddahDay =
            if (inCycle && period.kind == PeriodKind.NIDDAH) cycle.startSlot.dayDate.dayNumberOn(dayDate) else null
        val sevenDaysDay =
            if (inCycle && period.kind == PeriodKind.SEVEN_DAYS) {
                val days = cycle.sevenDays
                days.first().dayNumberOn(dayDate).coerceIn(0, days.size).takeIf {
                    now < clock.boundaries(days.last(), place).nightfall
                }
            } else {
                null
            }
        val next =
            when {
                !inCycle -> {
                    NextEntry.Sighting
                }

                period.kind == PeriodKind.NIDDAH -> {
                    NextEntry.Hefsek(
                        earliestDate = cycle.earliestHefsekDate,
                        earliestDeadline = cycle.earliestHefsekDeadline,
                        // Until sunset: after it, the day of the next hefsek has begun.
                        deadlineToday =
                            if (dayDate == today && today >= cycle.earliestHefsekDate) {
                                clock.hefsekDeadline(today, place)
                            } else {
                                null
                            },
                        nextDate = maxOf(cycle.earliestHefsekDate, dayDate),
                    )
                }

                else -> {
                    NextEntry.Mikvah(cycle.mikvahNight!!)
                }
            }
        return Status(
            kind = period.kind,
            period = period,
            cycle = cycle,
            niddahDay = niddahDay,
            sevenDaysDay = sevenDaysDay,
            onah = timeline.onahs.firstOrNull { now >= it.start && now < it.end },
            nextOnah = timeline.onahs.firstOrNull { it.start > now },
            next = next,
            vestosPaused = timeline.vestosPausedFrom != null && timeline.vestosPausedFrom <= now,
            nursing = timeline.nursingUntil?.let { now < it } == true,
            bedikahNeeded =
                timeline.onahs
                    .filter { it.awaitsBedikah(now) && it.start >= period.start }
                    .maxWithOrNull(compareBy({ it.bedikah == BedikahOnOnah.REQUIRED }, { it.start }))
                    ?.takeIf { period.kind == PeriodKind.PERMITTED },
            missingBedikahDay =
                cycle?.takeIf { inCycle }?.let { missingBedikahDay(it, entries, dayDate, clock) },
            kavuaSuggestions = timeline.kavuaSuggestions,
            pendingShailah = timeline.pendingShailahs.lastOrNull(),
            warnings = if (inCycle) timeline.flags.filter { it.at >= (cycle.hefsekAt ?: cycle.start) } else emptyList(),
        )
    }

    /**
     * Day 1 or 7 of the seven days with no bedikah (Code of Jewish Family Purity, pp. 32-33); one held by a pending
     * shailah counts.
     */
    private fun missingBedikahDay(
        cycle: Cycle,
        entries: List<Entry>,
        today: LocalDate,
        clock: HalachicClock,
    ): Int? {
        if (cycle.sevenDays.isEmpty()) return null
        val days = cycle.sevenDays
        val n = listOf(1, days.size).firstOrNull { days[it - 1].plusDays(1) == today } ?: return null
        val bedikahDays =
            entries
                .filter { it.isBedikah || it.asksAboutBedikah(ShailahOutcome.PENDING) }
                .map { clock.classify(it.at, it.place).dayDate }
        return n.takeIf { days[it - 1] !in bedikahDays }
    }

    /**
     * What [status] would be if the shailah [shailahId] were answered [outcome]: the answer sheet shows it, such as
     * "Mikvah night moves to Monday", before the answer is saved.
     */
    fun previewShailah(
        entries: List<Entry>,
        settings: HalachicSettings,
        place: Place,
        now: Instant,
        shailahId: String,
        outcome: ShailahOutcome,
        clock: HalachicClock = HalachicClock(settings.time),
    ): Status {
        require(entries.any { it.id == shailahId && it.type == EntryType.SHAILAH }) { "No shailah $shailahId" }
        val answered = entries.map { if (it.id == shailahId) it.copy(outcome = outcome) else it }
        return status(answered, settings, place, now, clock)
    }
}
