package app.fortyseah.engine

import app.fortyseah.engine.calculator.TimelineCalculator
import app.fortyseah.engine.facts.EntriesNow
import app.fortyseah.engine.facts.Snapshot
import app.fortyseah.engine.rules.BedikahOnOnah
import app.fortyseah.engine.rules.Cycle
import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.MissingBedikah
import app.fortyseah.engine.rules.NextEntry
import app.fortyseah.engine.rules.PeriodKind
import app.fortyseah.engine.rules.PlaceLeft
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.Status
import app.fortyseah.engine.rules.Timeline
import app.fortyseah.engine.rules.WithoutBedikah
import app.fortyseah.engine.rules.askedEachTime
import app.fortyseah.engine.rules.bedikahDate
import app.fortyseah.engine.rules.bedikahDeadline
import app.fortyseah.engine.rules.bedikahEnd
import app.fortyseah.engine.rules.countNeedsBedikah
import app.fortyseah.engine.rules.countedDays
import app.fortyseah.engine.rules.cycleAt
import app.fortyseah.engine.rules.dayInProgress
import app.fortyseah.engine.rules.dayOf
import app.fortyseah.engine.rules.firstDate
import app.fortyseah.engine.rules.hefsekDeadline
import app.fortyseah.engine.rules.keptOn
import app.fortyseah.engine.rules.madeUpFor
import app.fortyseah.engine.rules.periodAt
import app.fortyseah.engine.rules.ravQuestions
import app.fortyseah.engine.rules.uncountedDays
import app.fortyseah.engine.rules.withoutBedikahOn
import app.fortyseah.places.Place
import app.fortyseah.zmanim.EngineOnly
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.HalachicMoment
import app.fortyseah.zmanim.dayNumberOn
import app.fortyseah.zmanim.eveningBefore
import app.fortyseah.zmanim.plusDays
import app.fortyseah.zmanim.roundedEarlier
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.time.Instant

/** The halachic engine: pure functions from the user's entries and settings to everything else. */
object Engine {
    /**
     * The version of the app's answers: two phones with the same number answer alike. It goes up by one in each change
     * that makes the app answer differently; `RulesNumberTest` fails when it does not.
     */
    const val RULES_NUMBER: Int = 18

    /** How far ahead [status] looks for the next onah. */
    const val LOOK_AHEAD_DAYS: Int = 62

    /** How far past today a report's timeline runs, so the onahs and mikvah night to come are in it. */
    private const val REPORT_AHEAD_DAYS = 60

    /** How far back [status] looks: an onah still waiting for its bedikah, the latest onah for the ring. */
    const val LOOK_BACK_DAYS: Int = 45

    /**
     * Projected onahs and the open cycle go by [place], with [left] for the onah of a trip ([PlaceLeft]), and entries
     * and closed cycles by where she was (ADR 0082). A [clock] kept by the caller, matching [settings], saves work.
     */
    @EngineOnly
    fun computeTimeline(
        entries: List<Entry>,
        settings: HalachicSettings,
        place: Place,
        from: LocalDate,
        to: LocalDate,
        left: List<PlaceLeft>,
        clock: HalachicClock = HalachicClock(settings.time),
    ): Timeline = TimelineCalculator(settings, place, left, clock).compute(entries, from, to)

    /**
     * What the engine works out for [entries] at [place] at [now], one item a line, for a tester's problem report (ADR
     * 0049): the status then, and the timeline from the first entry to [REPORT_AHEAD_DAYS] ahead.
     */
    fun workings(
        entries: List<Entry>,
        settings: HalachicSettings,
        place: Place,
        now: Instant,
        left: List<PlaceLeft>,
    ): String {
        val today = place.dateOf(now)
        val first = entries.firstDate(place, today)
        // A clock of its own, as the app's is not shared across threads; both runs use it, so zmanim are worked out once.
        val clock = HalachicClock(settings.time)
        val current = EntriesNow(entries, settings, place, now, clock)
        val timeline =
            computeTimeline(current.counted, settings, place, first, today.plusDays(REPORT_AHEAD_DAYS), left, clock)
        val status = status(current.counted, settings, place, now, left, clock)
        // Every list in Timeline, so a new one is added here too.
        val items =
            listOf(
                "Period" to timeline.periods,
                "Onah" to timeline.onahs,
                "Bedikah alone" to timeline.checks,
                "Cycle" to timeline.cycles,
                "Flag" to timeline.flags,
                "Vest kavua" to timeline.kavuahs,
                "Pending shailah" to timeline.pendingShailahs,
                "Vest start" to timeline.vestStarts,
                "Bedikah" to timeline.bedikahDates.entries,
                "Day 1" to timeline.firstDays,
                "Entry day" to timeline.entryDays.entries,
            ).flatMap { (name, list) -> list.map { "$name: $it" } }
        val apart =
            listOf(
                "Vestos paused: ${timeline.vestosPaused}",
                "Nursing: ${timeline.nursing}",
                "Mikvah entered ahead: ${current.waiting?.at}",
            )
        return (listOf("Now: $now", "Rules: $settings", "Status: $status") + apart + items).joinToString("\n")
    }

    /** Everything the app shows about [entries] at [place] at [now]. [clock] as for [computeTimeline]. */
    fun snapshot(
        entries: List<Entry>,
        settings: HalachicSettings,
        place: Place,
        now: Instant,
        clock: HalachicClock = HalachicClock(settings.time),
        left: List<PlaceLeft> = emptyList(),
    ): Snapshot = Snapshot(entries, settings, place, left, now, clock)

    /** Where things stand at [now] at [place], and what the button offers next. [clock] as for [computeTimeline]. */
    @EngineOnly
    fun status(
        entries: List<Entry>,
        settings: HalachicSettings,
        place: Place,
        now: Instant,
        left: List<PlaceLeft>,
        clock: HalachicClock = HalachicClock(settings.time),
    ): Status {
        val today = place.dateOf(now)
        val timeline =
            computeTimeline(
                entries,
                settings,
                place,
                today.plusDays(-LOOK_BACK_DAYS),
                today.plusDays(LOOK_AHEAD_DAYS),
                left,
                clock,
            )
        return status(timeline, settings, place, now, clock)
    }

    /** [status] from a [timeline] already worked out, for a moment inside its range. */
    internal fun status(
        timeline: Timeline,
        settings: HalachicSettings,
        place: Place,
        now: Instant,
        clock: HalachicClock,
    ): Status {
        val period = timeline.periodAt(now)!!
        val cycle = timeline.cycleAt(now)
        val today = clock.dayInProgress(now, place)
        val moment = clock.classify(now, place)
        val inCycle = period.kind != PeriodKind.PERMITTED && cycle != null
        // The days before the hefsek count as the cycle's first day did; every other day, and a bedikah's, at sunset.
        val day =
            if (inCycle && period.kind == PeriodKind.NIDDAH) {
                settings.separation.dayOf(moment, cycle.startType, cycle.isRestart)
            } else {
                moment.dayDate
            }

        val niddahDay =
            if (inCycle && period.kind == PeriodKind.NIDDAH) cycle.firstDay.dayNumberOn(day) else null
        val sevenDaysDay =
            if (inCycle && period.kind == PeriodKind.SEVEN_DAYS) {
                cycle.dayOfSevenOn(day).takeIf { now < cycle.sevenDaysEnd!! }
            } else {
                null
            }
        val next =
            when {
                !inCycle -> {
                    NextEntry.Sighting
                }

                period.kind == PeriodKind.NIDDAH -> {
                    // From [day] on, but not on the day of a bedikah that was not clean (ADR 0129); after its deadline
                    // (sunset, or candle lighting), the day after.
                    val lastTry = cycle.failedTries.lastOrNull { it.at <= now }?.day
                    val first = listOfNotNull(cycle.earliestHefsekDate, day, lastTry?.plusDays(1)).max()
                    val deadline = clock.hefsekDeadline(first, place).takeIf { now < it }
                    NextEntry.Hefsek(
                        earliestDate = cycle.earliestHefsekDate,
                        earliestDeadline = cycle.earliestHefsekDeadline,
                        deadlineToday = deadline.takeIf { first == today },
                        nextDate = if (deadline == null) first.plusDays(1) else first,
                        nextDeadline = deadline ?: clock.hefsekDeadline(first.plusDays(1), place),
                    )
                }

                else -> {
                    NextEntry.Mikvah(cycle.mikvahNight!!, cycle.mikvahNightEnd!!)
                }
            }
        val nextOnah = timeline.onahs.firstOrNull { it.start > now }
        val mikvahTonight =
            cycle?.mikvahNight?.let { night ->
                cycle.isMikvahNight(today) || (now < night && cycle.isMikvahNight(today.eveningBefore()))
            } == true
        return Status(
            kind = period.kind,
            today = today,
            period = period,
            cycle = cycle,
            niddahDay = niddahDay,
            sevenDaysDay = sevenDaysDay,
            separatedBy = timeline.separatedBy(now),
            lastOnahEnd = timeline.onahs.filter { it.end <= now }.maxOfOrNull { it.end },
            // Where two overlap, the one that ends last: until then she is separated.
            onah = timeline.onahs.filter { now >= it.start && now < it.end }.maxByOrNull { it.end },
            nextOnah = nextOnah,
            next = next,
            mikvahTonight = mikvahTonight,
            vestosPausedBy = timeline.vestosPaused?.takeIf { it.from <= now && nextOnah == null }?.by,
            nursing = timeline.nursing?.contains(now) == true,
            bedikahNeeded =
                timeline.onahsAwaitingBedikah
                    .filter { it.awaitsBedikah(now) && timeline.periodAt(it.start) == period }
                    // One due already before one best made later.
                    .maxWithOrNull(
                        compareBy(
                            { it.bedikah == BedikahOnOnah.REQUIRED },
                            { it.bedikahAskedFrom <= now },
                            { it.start },
                        ),
                    ),
            bedikahFirst = timeline.checksAsked.firstOrNull { it.start <= now && now < it.end },
            missingBedikos =
                cycle?.takeIf { inCycle }?.let { missingBedikos(it, timeline, settings, moment, clock) }.orEmpty(),
            ravQuestions = timeline.ravQuestions(until = now),
            pendingShailah = timeline.waitingShailah(now),
            warnings = if (inCycle) timeline.flags.filter { it.at >= (cycle.hefsekAt ?: cycle.start) } else emptyList(),
        )
    }

    /** The days of the seven with no bedikah in their time, once that is over at [moment] (CJFP pp. 32-33). */
    private fun missingBedikos(
        cycle: Cycle,
        timeline: Timeline,
        settings: HalachicSettings,
        moment: HalachicMoment,
        clock: HalachicClock,
    ): List<MissingBedikah> {
        val now = clock.bedikahDate(moment.instant, moment.place, settings.separation, timeline.firstDays)
        val dates = timeline.bedikahDates.values
        val counted = dates.countedDays
        val uncounted = dates.uncountedDays
        return cycle.bedikahDays
            .filter { now.isPast(it) && it !in counted }
            // Raised where she is reminded of one, or one was recorded that does not count.
            .filter { it in uncounted || cycle.keptOn(it, settings.bedikos).isNotEmpty() }
            .map { date ->
                val missed = date in cycle.countedAsMissed
                // Where the count needs it: asked while none is recorded, by the setting; else said, or for her rav.
                val needed = cycle.countNeedsBedikah(date)
                val asks = settings.separation.missedBedikahDay.asksHer
                val without = settings.separation.withoutBedikahOn(date, cycle.sevenDays.first(), dates)
                val stays = needed && !missed && without == WithoutBedikah.NIGHT_STAYS
                val madeUp = stays && dates.madeUpFor(date)
                // That night or the day after it; once that is over, she is asked as about any other.
                val checkFirst = stays && moment.dayDate == date.plusDays(1)
                val asked = needed && asks && !missed && date !in uncounted && !checkFirst && !madeUp
                val forRav =
                    needed && !asked && !checkFirst &&
                        (!asks || RavQuestion.MISSED_BEDIKAH_DAY in settings.askedEachTime)
                val startsAgain = asked && without != WithoutBedikah.ADDS_A_DAY
                val until = clock.bedikahEnd(date, moment.place, settings.separation, timeline.firstDays)
                MissingBedikah(
                    cycle.bedikahDayNumber(date),
                    asked,
                    date,
                    recorded = date in uncounted,
                    countedAsMissed = missed,
                    forRav = forRav,
                    startsAgain = startsAgain,
                    byOtherDays =
                        settings.separation.missedBedikahDay.byOtherDays && cycle.bedikahDayNumber(date) != 1 &&
                            if (missed) date < cycle.sevenDays.first() else startsAgain,
                    checkFirst = checkFirst,
                    madeUp = madeUp,
                    countedUntil = until.takeIf { it > clock.bedikahDeadline(date, moment.place) }?.roundedEarlier(),
                )
            }
    }
}
