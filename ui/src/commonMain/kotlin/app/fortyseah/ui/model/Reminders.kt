package app.fortyseah.ui.model

import app.fortyseah.data.BedikahSlot
import app.fortyseah.engine.Engine
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.NextEntry
import app.fortyseah.engine.rules.PeriodKind
import app.fortyseah.engine.rules.Timeline
import app.fortyseah.engine.time.HalachicClock
import app.fortyseah.engine.time.Onah
import app.fortyseah.engine.time.RestWindow
import app.fortyseah.engine.time.plusDays
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.notif_bedikah_lead
import app.fortyseah.ui.res.notif_bedikos
import app.fortyseah.ui.res.notif_hefsek
import app.fortyseah.ui.res.notif_lead
import app.fortyseah.ui.res.notif_mikvah
import app.fortyseah.ui.res.notif_mikvah_lead
import app.fortyseah.ui.res.notif_onah
import app.fortyseah.ui.res.shabbos_lead
import app.fortyseah.ui.res.shabbos_status
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * The kinds of reminder, each with its own switch and how long before: for the bedikos, how long before sunset the
 * afternoon one goes (the others go at clock times).
 * [key] and [leadKey] are their names in the stored settings; [defaultLead] is how long before, until changed.
 * [title] names the switch and [leadTitle] the lead times under it.
 */
enum class ReminderKind(
    val key: String,
    val leadKey: String,
    val defaultLead: Duration,
    val title: StringResource,
    val leadTitle: StringResource,
) {
    HEFSEK("hefsek", "hefsek-lead", 1.hours, Res.string.notif_hefsek, Res.string.notif_lead),
    ONAH("onah", "onah-lead", 1.hours, Res.string.notif_onah, Res.string.notif_lead),
    BEDIKAH("bedikos", "bedikah-lead", 30.minutes, Res.string.notif_bedikos, Res.string.notif_bedikah_lead),

    /** "Afternoon of day 7": this long before nightfall. */
    MIKVAH("mikvah", "mikvah-lead", 3.hours, Res.string.notif_mikvah, Res.string.notif_mikvah_lead),

    /** The one status notification before Shabbos or Yom Tov. */
    REST_STATUS("rest-status", "rest-lead", 1.hours, Res.string.shabbos_status, Res.string.shabbos_lead),
}

/** The status over a whole Shabbos or Yom Tov, for its one notification. */
sealed interface RestState {
    data object AllPermitted : RestState

    data object AllSeparated : RestState

    /** Separated for part of it: from [from] to [to]. */
    data class SeparatedPart(
        val from: Instant,
        val to: Instant,
    ) : RestState
}

/** What a reminder says, in a form each phone turns into text in the user's language. */
sealed interface ReminderText {
    data class Hefsek(
        val deadline: Instant,
    ) : ReminderText

    data class OnahStart(
        val onah: Onah,
        val start: Instant,
    ) : ReminderText

    /**
     * The bedikah [slot] on [day] of the seven days; the afternoon one goes before [sunset], which it names. The
     * one after an onah has no day.
     */
    data class Bedikah(
        val slot: BedikahSlot,
        val day: Int? = null,
        val sunset: Instant? = null,
    ) : ReminderText

    data class Mikvah(
        val night: Instant,
    ) : ReminderText

    data class RestStatus(
        val yomTov: Boolean,
        val state: RestState,
        /** A hefsek is due before candle lighting. */
        val hefsekDue: Boolean,
        /** Mikvah night falls inside it or right after it, then: she prepares before candle lighting. */
        val mikvahNight: Instant? = null,
    ) : ReminderText
}

/** One scheduled notification. [exact] asks the phone not to move it (the hefsek deadline). */
data class Reminder(
    val kind: ReminderKind,
    val at: Instant,
    val text: ReminderText,
    val exact: Boolean = false,
) {
    /** Stable for the same reminder from one rebuild to the next, so a rebuild replaces rather than adds. */
    val key: String get() = "${kind.name}-${at.epochSeconds}"

    /** The bedikah this reminds of, which its Done button checks off; null for the other kinds. */
    val bedikahSlot: BedikahSlot? get() = (text as? ReminderText.Bedikah)?.slot
}

/** The per-phone notification settings: never backed up or synced. */
data class NotificationPrefs(
    /** The kinds turned off; every kind starts on. */
    val off: Set<ReminderKind> = emptySet(),
    /** How long before, for each kind that has a lead time. */
    val leads: Map<ReminderKind, Duration> = DEFAULT_LEADS,
    /**
     * Clock times of the day's bedikos, as many as the custom has a day. The last ([sunsetSlot]) goes before sunset
     * instead, by the bedikah lead, so its clock time is not used.
     */
    val bedikahTimes: List<LocalTime> = DEFAULT_BEDIKAH_TIMES,
    /** Neutral wording on the unlocked phone too, with the user's own text. */
    val discreet: Boolean = false,
    val discreetText: String = "",
) {
    fun on(kind: ReminderKind): Boolean = kind !in off

    fun lead(kind: ReminderKind): Duration = leads[kind] ?: kind.defaultLead

    fun turned(
        kind: ReminderKind,
        on: Boolean,
    ): NotificationPrefs = copy(off = if (on) off - kind else off + kind)

    fun withLead(
        kind: ReminderKind,
        lead: Duration,
    ): NotificationPrefs = copy(leads = leads + (kind to lead))

    /**
     * When bedikah [number] (from 1) of [perDay] on [date] is due: the last one before that day's [sunset], the rest
     * at their clock times.
     */
    fun bedikahAt(
        date: LocalDate,
        number: Int,
        perDay: Int,
        sunset: Instant,
        tz: TimeZone,
    ): Instant =
        if (number == sunsetSlot(perDay)) {
            sunset - lead(ReminderKind.BEDIKAH)
        } else {
            LocalDateTime(date, bedikahTimes.getOrElse(number - 1) { DEFAULT_BEDIKAH_TIMES[number - 1] }).toInstant(tz)
        }

    companion object {
        /** Morning, midday and afternoon: enough for four a day, as the last of the day goes before sunset. */
        val DEFAULT_BEDIKAH_TIMES: List<LocalTime> = listOf(LocalTime(9, 0), LocalTime(12, 30), LocalTime(16, 0))

        val DEFAULT_LEADS: Map<ReminderKind, Duration> =
            ReminderKind.entries.associateWith { it.defaultLead }
    }
}

/**
 * The rolling schedule: reminders from [now] for [days] days, at most [MAX_REMINDERS]. Nothing is ever scheduled
 * inside a Shabbos or Yom Tov window, since the phone is not checked then; instead one status notification goes
 * out before each window. Rebuilt whenever entries, settings, the place or the time zone change.
 */
object Reminders {
    const val DAYS: Int = 8

    /** iPhones keep at most 64 pending notifications; the same rolling limit is used on both phones. */
    const val MAX_REMINDERS: Int = 48

    /** [checkedOff] holds the day's bedikos already checked off or asked about, which need no reminder. */
    fun schedule(
        entries: List<Entry>,
        settings: HalachicSettings,
        prefs: NotificationPrefs,
        place: Place,
        now: Instant,
        days: Int = DAYS,
        clock: HalachicClock = HalachicClock(settings.time),
        checkedOff: Set<Pair<LocalDate, BedikahSlot>> = emptySet(),
    ): List<Reminder> {
        val tz = place.timeZone
        val today = now.toLocalDateTime(tz).date
        val last = today.plusDays(days)
        val until = last.atStartOfDayIn(tz)
        val timeline = Engine.computeTimeline(entries, settings, place, today.plusDays(-1), last, clock)
        val windows = clock.restWindows(today, last, place)
        val status = Engine.status(entries, settings, place, now, clock)
        val out = mutableListOf<Reminder>()

        /** A reminder of [kind], its lead time before [at]. */
        fun before(
            kind: ReminderKind,
            at: Instant,
            text: ReminderText,
            exact: Boolean = false,
        ) = Reminder(kind, at - prefs.lead(kind), text, exact)

        val next = status.next
        if (prefs.on(ReminderKind.HEFSEK) && next is NextEntry.Hefsek) {
            var date = maxOf(next.earliestDate, today)
            repeat(HEFSEK_DAYS) {
                val deadline = Engine.hefsekDeadline(settings, place, date, clock)
                out += before(ReminderKind.HEFSEK, deadline, ReminderText.Hefsek(deadline), exact = true)
                date = date.plusDays(1)
            }
        }

        if (prefs.on(ReminderKind.MIKVAH) && next is NextEntry.Mikvah) {
            out += before(ReminderKind.MIKVAH, next.night, ReminderText.Mikvah(next.night))
        }

        if (prefs.on(ReminderKind.ONAH) && !status.vestosPaused) {
            timeline.onahs
                .filter { it.start > now && kindAt(timeline, it.start) == PeriodKind.PERMITTED }
                .forEach { out += before(ReminderKind.ONAH, it.start, ReminderText.OnahStart(it.slot.onah, it.start)) }
        }

        if (prefs.on(ReminderKind.BEDIKAH)) {
            timeline.cycles.forEach { cycle ->
                val hefsekAt = cycle.hefsekAt ?: return@forEach
                val end = cycle.mikvahNight ?: return@forEach
                if (cycle.endedBySighting) return@forEach
                cycle.sevenDays.forEachIndexed { index, date ->
                    val sunset = clock.boundaries(date, place).sunset
                    val perDay = settings.separation.bedikosPerDay
                    daySlots(perDay).forEach { slot ->
                        val at = prefs.bedikahAt(date, slot.number, perDay, sunset, tz)
                        if (at > hefsekAt && at < end && (date to slot) !in checkedOff) {
                            val before = sunset.takeIf { slot.number == sunsetSlot(perDay) }
                            out += Reminder(ReminderKind.BEDIKAH, at, ReminderText.Bedikah(slot, index + 1, before))
                        }
                    }
                }
            }
            // The bedikah after an onah that calls for one, as the onah ends.
            timeline.onahs
                .filter { it.bedikah != null && it.bedikahAt == null }
                .filter { kindAt(timeline, it.end) == PeriodKind.PERMITTED }
                .forEach { out += Reminder(ReminderKind.BEDIKAH, it.end, ReminderText.Bedikah(BedikahSlot.AfterOnah)) }
        }

        if (prefs.on(ReminderKind.REST_STATUS)) {
            windows.filter { it.start > now }.forEach { window ->
                out +=
                    before(
                        ReminderKind.REST_STATUS,
                        window.start,
                        ReminderText.RestStatus(
                            yomTov = window.days.any { it.yomTov != null },
                            state = restState(timeline, window),
                            hefsekDue = hefsekDue(timeline, window, tz),
                            mikvahNight =
                                timeline.cycles
                                    .filter { !it.endedBySighting && it.mikvahAt == null }
                                    .firstOrNull { c ->
                                        c.mikvahNight?.let { it in window } == true ||
                                            c.preparationOn(window.start.toLocalDateTime(tz).date) != null
                                    }?.mikvahNight,
                        ),
                    )
            }
        }

        return out
            .filter { r -> r.at > now && r.at < until && windows.none { r.at in it } }
            .distinctBy { it.key }
            .sortedBy { it.at }
            .take(MAX_REMINDERS)
    }

    /** Separated (any period but permitted, an onah, or a shailah) for none, all or part of [window]. */
    fun restState(
        timeline: Timeline,
        window: RestWindow,
    ): RestState {
        val spans =
            (
                timeline.periods
                    .filter { it.kind != PeriodKind.PERMITTED }
                    .map { it.start to (it.end ?: window.end) } +
                    timeline.onahs.map { it.start to (it.heldUntil ?: window.end) } +
                    timeline.pendingShailahs.filter { it.separates }.map { it.at to (it.until ?: window.end) }
            ).mapNotNull { (s, e) ->
                val from = maxOf(s, window.start)
                val to = minOf(e, window.end)
                if (from < to) from to to else null
            }.sortedBy { it.first }
        if (spans.isEmpty()) return RestState.AllPermitted
        val merged = mutableListOf(spans.first())
        spans.drop(1).forEach { (s, e) ->
            val (ls, le) = merged.last()
            if (s <= le) merged[merged.lastIndex] = ls to maxOf(le, e) else merged += s to e
        }
        val first = merged.first()
        if (merged.size == 1 && first.first == window.start && first.second == window.end) return RestState.AllSeparated
        return RestState.SeparatedPart(first.first, merged.last().second)
    }

    /** A hefsek can be done on the eve of [window] and has not been: the status asks for it before candle lighting. */
    private fun hefsekDue(
        timeline: Timeline,
        window: RestWindow,
        tz: TimeZone,
    ): Boolean {
        val before = window.start - 1.minutes
        if (kindAt(timeline, before) != PeriodKind.NIDDAH) return false
        val cycle = timeline.cycles.lastOrNull { it.start <= before } ?: return false
        return cycle.earliestHefsekDate <= before.toLocalDateTime(tz).date
    }

    private fun kindAt(
        timeline: Timeline,
        at: Instant,
    ): PeriodKind? = timeline.periods.lastOrNull { p -> p.start <= at && p.end.let { it == null || it > at } }?.kind

    /** Reminders for the hefsek go out on the earliest day and the two after it, then wait for the next rebuild. */
    private const val HEFSEK_DAYS = 3
}
