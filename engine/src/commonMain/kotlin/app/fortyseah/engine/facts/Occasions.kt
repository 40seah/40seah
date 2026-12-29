package app.fortyseah.engine.facts

import app.fortyseah.engine.rules.BedikahTime
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.NextEntry
import app.fortyseah.engine.rules.PeriodKind
import app.fortyseah.engine.rules.Status
import app.fortyseah.engine.rules.Timeline
import app.fortyseah.engine.rules.VesesOnah
import app.fortyseah.engine.rules.bedikahDeadline
import app.fortyseah.engine.rules.cycleAt
import app.fortyseah.engine.rules.deadlines
import app.fortyseah.engine.rules.keptOn
import app.fortyseah.engine.rules.morningBedikahFrom
import app.fortyseah.engine.rules.periodAt
import app.fortyseah.engine.rules.sevenDaysOn
import app.fortyseah.places.Place
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.RestWindow
import app.fortyseah.zmanim.rounded
import app.fortyseah.zmanim.roundedEarlier
import app.fortyseah.zmanim.roundedLater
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

/**
 * Something a reminder can be about: the moment it is about, [at], and when it is over, [ends]. [at] is to the minute,
 * on its strict side (ADR 0126), but for [Rest]'s; [ends] is exact.
 */
sealed interface Occasion {
    val at: Instant
    val ends: Instant

    /** A hefsek is due by [at]: sunset, or candle lighting before Shabbos or Yom Tov. */
    data class Hefsek(
        override val at: Instant,
        override val ends: Instant,
    ) : Occasion

    /** Mikvah night begins at [at], nightfall, and lasts until dawn. */
    data class Mikvah(
        override val at: Instant,
        override val ends: Instant,
    ) : Occasion

    /** An onah begins at [at], by day or at night ([onah]), while she is permitted. */
    data class OnahStart(
        val onah: Onah,
        override val at: Instant,
        override val ends: Instant,
    ) : Occasion

    /**
     * Day [day] of the seven days falls on [date], with the bedikos she is reminded of on it, at [times]: the
     * morning one from [from], and all due by [at], its sunset.
     */
    data class BedikahDay(
        val date: LocalDate,
        val day: Int,
        override val at: Instant,
        override val ends: Instant,
        val from: Instant,
        val times: List<BedikahTime>,
    ) : Occasion

    /**
     * The bedikah after an onah, asked for from [at] until [ends]: as the onah ends, or from the start of the day
     * [bestOn] where it is best made then; or [inOnah], from its start, where it is all the onah asks for.
     */
    data class BedikahAfterOnah(
        override val at: Instant,
        override val ends: Instant,
        val bestOn: LocalDate? = null,
        val inOnah: Boolean = false,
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
        /** On [mikvahNight] itself instead ([MikvahPreparation.thatNight]). */
        val preparesThatNight: Boolean = false,
        /** An onah in it that asks only for a bedikah ([Timeline.checksAsked]). */
        val bedikahIn: OpenEndRange<Instant>? = null,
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
            }.forEach { (_, deadline) -> out += Occasion.Hefsek(deadline.roundedEarlier(), deadline) }
    }
    // Not while a shailah waits: mikvah night holds only if the answer is OK.
    val held = status.cycle?.mikvahHeld == true
    if (next is NextEntry.Mikvah && !held && ahead === timeline) {
        out += Occasion.Mikvah(next.night.roundedLater(), next.until)
    }
    if (status.vestosPausedBy == null) {
        ahead.onahsWhilePermitted
            .filter { it.end > now }
            .forEach { out += Occasion.OnahStart(it.beginsIn.onah, it.told.start, it.end) }
    }
    timeline.cycles.forEach { cycle ->
        cycle.sevenDays
            // Not once a sighting or the mikvah has ended the seven days.
            .filter { it in from..last && timeline.sevenDaysOn(it) == cycle }
            .forEach {
                val times = cycle.keptOn(it, settings.bedikos).ifEmpty { return@forEach }
                val deadline = clock.bedikahDeadline(it, place)
                out +=
                    Occasion.BedikahDay(
                        it,
                        cycle.bedikahDayNumber(it),
                        deadline.roundedEarlier(),
                        deadline,
                        clock.morningBedikahFrom(it, place),
                        times,
                    )
            }
    }
    val restWindows = clock.restWindows(from, last, place)
    (ahead.onahsAwaitingBedikah.map { it.bedikahAfter(restWindows) } + ahead.checksAsked.map { it.bedikahIn() })
        .filterTo(out) { it.at > from.atStartOfDayIn(place.timeZone) }
    restWindows.forEach { window ->
        val mikvah = timeline.cycles.firstOrNull { it.mikvahNightAhead && it.preparation?.date == window.eve }
        out +=
            Occasion.Rest(
                window.start,
                window.end,
                yomTov = window.days.any { it.isYomTov },
                state = restState(ahead, window),
                hefsekDue = hefsekDueBefore(timeline, window),
                mikvahNight =
                    mikvah?.run { if (preparation?.after == true) window.end else mikvahNight }?.roundedLater(),
                preparesThatNight = mikvah?.preparation?.thatNight == true,
                bedikahIn = ahead.checksAsked.firstOrNull { it.start in window }?.told,
            )
    }
    return out
}

/** The bedikah after this onah; the day it is best on in one of [rests], asked for before it, or else after it. */
private fun VesesOnah.bedikahAfter(rests: List<RestWindow>): Occasion.BedikahAfterOnah {
    val best = bedikahBest?.takeIf { day -> rests.none { day.from in it } }
    val rest = rests.firstOrNull { bedikahBest != null && end in it }
    return Occasion.BedikahAfterOnah(
        (best?.from ?: rest?.end ?: end).roundedLater(),
        bedikahAwaitedUntil ?: Instant.DISTANT_FUTURE,
        best?.date,
    )
}

/** The bedikah this onah of [Timeline.checksAsked] asks for: by day, best in the morning. */
private fun VesesOnah.bedikahIn() =
    Occasion.BedikahAfterOnah(told.start, end, slot.dayDate.takeIf { slot.onah == Onah.DAY }, inOnah = true)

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
    if (spans.singleOrNull() == window.span) return RestState.AllSeparated
    return RestState.SeparatedPart(spans.map { it.rounded() })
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
