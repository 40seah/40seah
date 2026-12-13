package app.fortyseah.engine

import app.fortyseah.engine.place.Place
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
import app.fortyseah.engine.rules.isBedikah
import app.fortyseah.engine.time.HalachicClock
import app.fortyseah.engine.time.plusDays
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * Entry point of the halachic engine.
 *
 * The engine is pure Kotlin with no platform dependencies: it takes the user's entries and settings and
 * calculates everything else. Zmanim, Hebrew dates and Shabbos and Yom Tov windows are in
 * [app.fortyseah.engine.time]; the rules are in [app.fortyseah.engine.rules]. Every function is a pure function
 * of its arguments, so a history and its expected result make a test.
 */
object Engine {
    /** How far ahead [status] looks for the next onah. */
    const val LOOK_AHEAD_DAYS: Int = 62

    /** How far back [status] looks for an onah still waiting for its bedikah. */
    const val LOOK_BACK_DAYS: Int = 35

    /**
     * Periods, onahs, cycles and flags for the civil dates [from] to [to] (inclusive) at [place], where the
     * user is now. Projected onahs take their times from [place]; entries use their own. [clock] must follow
     * [settings]; passing one that a caller keeps lets its cached zmanim serve the next run too.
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
            if (inCycle && period.kind == PeriodKind.NIDDAH) cycle.startSlot.dayDate.daysUntil(dayDate) + 1 else null
        val sevenDaysDay =
            if (inCycle && period.kind == PeriodKind.SEVEN_DAYS) {
                cycle.sevenDays
                    .indexOf(dayDate)
                    .takeIf { it >= 0 }
                    ?.plus(1)
            } else {
                null
            }
        val pending = timeline.pendingShailahs.lastOrNull()
        val next =
            when {
                pending != null -> {
                    NextEntry.Shailah(pending.entryId, cycle?.takeIf { inCycle }?.mikvahNight, pending.separates)
                }

                !inCycle -> {
                    NextEntry.Sighting
                }

                period.kind == PeriodKind.NIDDAH -> {
                    NextEntry.Hefsek(
                        earliestDate = cycle.earliestHefsekDate,
                        earliestDeadline = cycle.earliestHefsekDeadline,
                        deadlineToday =
                            if (today >= cycle.earliestHefsekDate) hefsekDeadline(settings, place, today) else null,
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
            bedikahNeeded =
                timeline.onahs
                    .lastOrNull { it.awaitsBedikah(now) }
                    ?.takeIf { period.kind == PeriodKind.PERMITTED && it.start >= period.start },
            missingBedikahDay =
                cycle?.takeIf { inCycle }?.let { missingBedikahDay(it, entries, settings, dayDate, clock) },
            kavuaSuggestions = timeline.kavuaSuggestions,
        )
    }

    /**
     * Day 1 or day 7 of [cycle]'s seven days, on the Hebrew day [today] right after it, when it had no bedikah (Code
     * of Jewish Family Purity, pp. 32 to 33). A bedikah counts for the Hebrew day it was done on; one held by a
     * shailah still waiting for its answer counts too, as it is already a question for a rav. None when the settings
     * turn the warning off or ask for no bedikos a day.
     */
    private fun missingBedikahDay(
        cycle: Cycle,
        entries: List<Entry>,
        settings: HalachicSettings,
        today: LocalDate,
        clock: HalachicClock,
    ): Int? {
        val sep = settings.separation
        if (!sep.warnMissingBedikah || sep.bedikosPerDay == 0 || cycle.sevenDays.isEmpty()) return null
        val days = cycle.sevenDays
        val n = listOf(1, days.size).firstOrNull { days[it - 1].plusDays(1) == today } ?: return null
        val bedikahDays =
            entries
                .filter { it.isBedikah || it.asksAboutBedikah(ShailahOutcome.PENDING) }
                .map { clock.classify(it.at, it.place).dayDate }
        return n.takeIf { days[it - 1] !in bedikahDays }
    }

    /** The hefsek deadline on the civil [date] at [place]: sunset, or candle lighting before Shabbos or Yom Tov. */
    fun hefsekDeadline(
        settings: HalachicSettings,
        place: Place,
        date: LocalDate,
        clock: HalachicClock = HalachicClock(settings.time),
    ): Instant = TimelineCalculator(settings, place, clock).hefsekDeadline(date, place)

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
