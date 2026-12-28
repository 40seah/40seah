package app.fortyseah.engine.facts

import app.fortyseah.engine.rules.BedikahTime
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.NextEntry
import app.fortyseah.engine.rules.PeriodKind
import app.fortyseah.engine.rules.Status
import app.fortyseah.engine.rules.Timeline
import app.fortyseah.engine.rules.VesesOnah
import app.fortyseah.engine.rules.bedikahDeadline
import app.fortyseah.engine.rules.bedikahStart
import app.fortyseah.engine.rules.cycleAt
import app.fortyseah.engine.rules.deadlines
import app.fortyseah.engine.rules.keptOn
import app.fortyseah.engine.rules.periodAt
import app.fortyseah.engine.rules.sevenDaysOn
import app.fortyseah.places.Place
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.RestWindow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atStartOfDayIn
import kotlin.time.Instant

/** The status over a whole Shabbos or Yom Tov, for its one notification. */
sealed interface RestState {
    data object AllPermitted : RestState

    data object AllSeparated : RestState

    /** Separated for part of it: during each of [spans], in order, with permitted time between them. */
    data class SeparatedPart(
        val spans: List<OpenEndRange<Instant>>,
    ) : RestState
}

/** Something a reminder can be about: the moment it is about, [at], and when it is over, [ends]. */
sealed interface Occasion {
    val at: Instant
    val ends: Instant

    /** A hefsek is due by [at]: sunset, or candle lighting before Shabbos or Yom Tov. */
    data class Hefsek(
        override val at: Instant,
    ) : Occasion {
        override val ends: Instant get() = at
    }

    /** Mikvah night begins at [at], nightfall, and lasts until dawn. */
    data class Mikvah(
        override val at: Instant,
        override val ends: Instant,
    ) : Occasion

    /** The [onah] begins at [at] while she is permitted. */
    data class OnahStart(
        val onah: Onah,
        override val at: Instant,
        override val ends: Instant,
    ) : Occasion

    /**
     * Day [day] of the seven days falls on [date], with the bedikos she is reminded of on it, at [times]; they count from [from]
     * and are due by [at], its sunset.
     */
    data class BedikahDay(
        val date: LocalDate,
        val day: Int,
        override val at: Instant,
        val from: Instant,
        val times: List<BedikahTime>,
    ) : Occasion {
        override val ends: Instant get() = at
    }

    /**
     * The bedikah after an onah, asked for from [at] until [ends]: as the onah ends, or from the start of the day
     * [bestOn] where it is best made then.
     */
    data class BedikahAfterOnah(
        override val at: Instant,
        override val ends: Instant,
        val bestOn: LocalDate? = null,
    ) : Occasion

    /** A Shabbos or Yom Tov from [at] to [ends], when no reminder goes; one note before it says where things stand. */
    data class Rest(
        override val at: Instant,
        override val ends: Instant,
        val yomTov: Boolean,
        val state: RestState,
        /** A hefsek is due before candle lighting. */
        val hefsekDue: Boolean,
        /** When she can go to the mikvah, that night or once it [ends]: she prepares before candle lighting. */
        val mikvahNight: Instant?,
    ) : Occasion {
        operator fun contains(instant: Instant): Boolean = instant >= at && instant < ends
    }
}

/**
 * The occasions from [from] to [last] at [place], from [timeline] and the [status] now, and from [ahead], which has a
 * mikvah entered ahead too. A hefsek or mikvah recorded, or an onah past, drops out.
 */
internal fun occasions(
    timeline: Timeline,
    ahead: Timeline,
    status: Status,
    place: Place,
    clock: HalachicClock,
    now: Instant,
    from: LocalDate,
    last: LocalDate,
    settings: HalachicSettings,
): List<Occasion> {
    val out = mutableListOf<Occasion>()
    val next = status.next
    if (next is NextEntry.Hefsek) {
        next
            .deadlines(clock, place)
            .takeWhile { (date, _) ->
                date <= last
            }.forEach { out += Occasion.Hefsek(it.second) }
    }
    // Not while a shailah waits: mikvah night holds only if the answer is OK.
    val held = status.cycle?.mikvahHeld == true
    if (next is NextEntry.Mikvah && !held && ahead === timeline) out += Occasion.Mikvah(next.night, next.until)
    if (!status.vestosPaused) {
        ahead.onahsWhilePermitted
            .filter { it.end > now }
            .forEach { out += Occasion.OnahStart(it.slot.onah, it.start, it.end) }
    }
    timeline.cycles.forEach { cycle ->
        cycle.sevenDays
            // Not once a sighting or the mikvah has ended the seven days.
            .filter { it in from..last && timeline.sevenDaysOn(it) == cycle }
            .forEach {
                val times = cycle.keptOn(it, settings.bedikos).ifEmpty { return@forEach }
                out +=
                    Occasion.BedikahDay(
                        it,
                        cycle.bedikahDayNumber(it),
                        clock.bedikahDeadline(it, place),
                        clock.bedikahStart(it, place, settings.separation.bedikahFrom),
                        times,
                    )
            }
    }
    val restWindows = clock.restWindows(from, last, place)
    ahead.onahsAwaitingBedikah
        .map { it.bedikahAfter(restWindows) }
        .filterTo(out) { it.at > from.atStartOfDayIn(place.timeZone) }
    restWindows.forEach { window ->
        out +=
            Occasion.Rest(
                window.start,
                window.end,
                yomTov = window.days.any { it.isYomTov },
                state = restState(ahead, window),
                hefsekDue = hefsekDueBefore(timeline, window),
                mikvahNight =
                    timeline.cycles
                        .firstOrNull { it.mikvahNightAhead && it.preparation?.date == window.eve }
                        ?.run { if (preparation?.after == true) window.end else mikvahNight },
            )
    }
    return out
}

/** The bedikah after this onah; the day it is best on in one of [rests], asked for before it, or else after it. */
private fun VesesOnah.bedikahAfter(rests: List<RestWindow>): Occasion.BedikahAfterOnah {
    val until = bedikahAwaitedUntil ?: Instant.DISTANT_FUTURE
    val best = bedikahBest ?: return Occasion.BedikahAfterOnah(end, until)
    if (rests.none { best.from in it }) return Occasion.BedikahAfterOnah(best.from, until, best.date)
    return Occasion.BedikahAfterOnah(rests.firstOrNull { end in it }?.end ?: end, until)
}

/** Separated (any period but permitted, an onah, or a shailah) for none, all or part of [window]. */
internal fun restState(
    timeline: Timeline,
    window: RestWindow,
): RestState {
    val spans =
        timeline.separatedSpans
            .map { maxOf(it.start, window.start)..<minOf(it.end ?: window.end, window.end) }
            .filterNot { it.isEmpty() }
            .joinTouching({ it.start }, { it.endExclusive }) { span, end -> span.start..<end }
    if (spans.isEmpty()) return RestState.AllPermitted
    return if (spans.singleOrNull() == window.span) RestState.AllSeparated else RestState.SeparatedPart(spans)
}

/**
 * A hefsek could be done on [window]'s eve and was not tried: the note before it keeps saying so during the window,
 * while the hefsek reminders follow how things stand now.
 */
private fun hefsekDueBefore(
    timeline: Timeline,
    window: RestWindow,
): Boolean {
    if (timeline.periodAt(window.start)?.kind != PeriodKind.NIDDAH) return false
    val cycle = timeline.cycleAt(window.start) ?: return false
    if (cycle.failedTries.any { it.day == window.eve }) return false
    return cycle.earliestHefsekDate <= window.eve
}
