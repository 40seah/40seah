package app.fortyseah.ui.model

import app.fortyseah.data.BedikahSlot
import app.fortyseah.engine.Engine
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.NextEntry
import app.fortyseah.engine.rules.PeriodKind
import app.fortyseah.engine.rules.Timeline
import app.fortyseah.engine.rules.hefsekDeadline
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
 * [key] and [leadKey] name it in the stored settings. A bedikah's lead is before sunset; the others go at clock
 * times.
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

    /** Separated for part of it: during each of [spans], in order, with permitted time between them. */
    data class SeparatedPart(
        val spans: List<OpenEndRange<Instant>>,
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

/**
 * One scheduled notification. [ends] is when what it is about is over: until then, once sent, Today's notifications
 * card shows it again. [exact] asks the phone not to move it (the hefsek deadline).
 */
data class Reminder(
    val kind: ReminderKind,
    val at: Instant,
    val text: ReminderText,
    val ends: Instant,
    val exact: Boolean = false,
) {
    /** Stable for the same reminder from one rebuild to the next, so a rebuild replaces rather than adds. */
    val key: String get() = "${kind.name}-${at.epochSeconds}"

    /** The bedikah this reminds of, which its Done button checks off; null for the other kinds. */
    val bedikahSlot: BedikahSlot? get() = (text as? ReminderText.Bedikah)?.slot
}

/**
 * The reminders from now on: [ahead] for the phone to send, in order; [shown] already due and still about something
 * to come or under way, latest first, for Today's notifications card.
 */
data class ReminderSchedule(
    val ahead: List<Reminder>,
    val shown: List<Reminder>,
)

/** The per-phone notification settings: never backed up or synced. */
data class NotificationPrefs(
    /** The kinds turned off; every kind starts on. */
    val off: Set<ReminderKind> = emptySet(),
    /** How long before, for each kind that has a lead time. */
    val leads: Map<ReminderKind, Duration> = DEFAULT_LEADS,
    /** The clock time of the day's first bedikah. The second ([SUNSET_SLOT]) goes before sunset. */
    val bedikahTime: LocalTime = LocalTime(9, 0),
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
     * When bedikah [number] (from 1) on [date] is due: the second before that day's [sunset] by the bedikah lead,
     * the first at [bedikahTime].
     */
    fun bedikahAt(
        date: LocalDate,
        number: Int,
        sunset: Instant,
        tz: TimeZone,
    ): Instant =
        if (number == SUNSET_SLOT) {
            sunset - lead(ReminderKind.BEDIKAH)
        } else {
            LocalDateTime(date, bedikahTime).toInstant(tz)
        }

    companion object {
        val DEFAULT_LEADS: Map<ReminderKind, Duration> =
            ReminderKind.entries.associateWith { it.defaultLead }
    }
}

/**
 * Nothing goes inside a Shabbos or Yom Tov window, when the phone is not checked; one status notification goes
 * before each instead.
 */
object Reminders {
    const val DAYS: Int = 8

    /** iPhones keep at most 64 pending notifications; the same rolling limit is used on both phones. */
    const val MAX_REMINDERS: Int = 48

    /**
     * [checkedOff] holds the day's bedikos already checked off or asked about, which need no reminder. A hefsek or
     * mikvah once recorded, and a bedikah once checked off, drop out of both lists.
     */
    fun schedule(
        entries: List<Entry>,
        settings: HalachicSettings,
        prefs: NotificationPrefs,
        place: Place,
        now: Instant,
        days: Int = DAYS,
        clock: HalachicClock = HalachicClock(settings.time),
        checkedOff: Set<Pair<LocalDate, BedikahSlot>> = emptySet(),
    ): ReminderSchedule {
        val tz = place.timeZone
        val today = now.toLocalDateTime(tz).date
        val last = today.plusDays(days)
        val until = last.atStartOfDayIn(tz)
        val yesterday = today.plusDays(-1)
        // From yesterday, so a reminder that fell inside one that just ended is not shown as sent.
        val windows = clock.restWindows(yesterday, last, place)
        // From the eve of a Shabbos or Yom Tov under way, for its status.
        val from = windows.firstOrNull()?.let { minOf(it.start.toLocalDateTime(tz).date, yesterday) } ?: yesterday
        val timeline = Engine.computeTimeline(entries, settings, place, from, last, clock)
        val status = Engine.status(entries, settings, place, now, clock)
        val out = mutableListOf<Reminder>()

        /** A reminder of [kind], its lead time before [at], about something over at [ends]. */
        fun before(
            kind: ReminderKind,
            at: Instant,
            text: ReminderText,
            ends: Instant = at,
            exact: Boolean = false,
        ) = Reminder(kind, at - prefs.lead(kind), text, ends, exact)

        /** The sunset that ends the Hebrew day [at] falls in. */
        fun sunsetAfter(at: Instant): Instant =
            generateSequence(at.toLocalDateTime(tz).date) { it.plusDays(1) }
                .map { clock.boundaries(it, place).sunset }
                .first { it > at }

        val next = status.next
        if (prefs.on(ReminderKind.HEFSEK) && next is NextEntry.Hefsek) {
            val first = next.nextDate
            for (date in first..first.plusDays(HEFSEK_DAYS - 1)) {
                val deadline = clock.hefsekDeadline(date, place)
                out += before(ReminderKind.HEFSEK, deadline, ReminderText.Hefsek(deadline), exact = true)
            }
        }

        // Not while a shailah of these seven days waits: mikvah night holds only if the answer is OK.
        if (prefs.on(ReminderKind.MIKVAH) && next is NextEntry.Mikvah &&
            status.cycle?.pendingShailahIds.isNullOrEmpty()
        ) {
            // Mikvah night lasts until dawn.
            val night = next.night.toLocalDateTime(tz).date
            val dawn = clock.boundaries(night.plusDays(1), place).dawn
            out += before(ReminderKind.MIKVAH, next.night, ReminderText.Mikvah(next.night), ends = dawn)
        }

        if (prefs.on(ReminderKind.ONAH) && !status.vestosPaused) {
            timeline.onahs
                .filter { it.end > now && kindAt(timeline, it.start) == PeriodKind.PERMITTED }
                .forEach {
                    out += before(ReminderKind.ONAH, it.start, ReminderText.OnahStart(it.slot.onah, it.start), it.end)
                }
        }

        if (prefs.on(ReminderKind.BEDIKAH)) {
            timeline.cycles.forEach { cycle ->
                cycle.sevenDays.forEachIndexed { index, date ->
                    // Not once a sighting or the mikvah has ended the seven days.
                    if (sevenDaysOn(date, timeline.cycles, tz) != cycle) return@forEachIndexed
                    val sunset = clock.boundaries(date, place).sunset
                    DAY_SLOTS.forEach { slot ->
                        val at = prefs.bedikahAt(date, slot.number, sunset, tz)
                        if ((date to slot) !in checkedOff) {
                            val before = sunset.takeIf { slot.number == SUNSET_SLOT }
                            val text = ReminderText.Bedikah(slot, index + 1, before)
                            out += Reminder(ReminderKind.BEDIKAH, at, text, ends = sunset)
                        }
                    }
                }
            }
            // The bedikah after an onah that calls for one, as the onah ends, for the rest of that day.
            timeline.onahs
                .filter { it.bedikah != null && it.bedikahAt == null }
                .filter { kindAt(timeline, it.end) == PeriodKind.PERMITTED }
                .forEach {
                    val text = ReminderText.Bedikah(BedikahSlot.AfterOnah)
                    out += Reminder(ReminderKind.BEDIKAH, it.end, text, ends = sunsetAfter(it.end))
                }
        }

        if (prefs.on(ReminderKind.REST_STATUS)) {
            windows.filter { it.end > now }.forEach { window ->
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
                        ends = window.end,
                    )
            }
        }

        // None goes inside a window, so none is shown again from one.
        val sent = out.filter { r -> windows.none { r.at in it } }.distinctBy { it.key }.sortedBy { it.at }
        return ReminderSchedule(
            ahead = sent.filter { it.at > now && it.at < until }.take(MAX_REMINDERS),
            shown = sent.filter { it.at <= now && it.ends > now }.asReversed(),
        )
    }

    /** Separated (any period but permitted, an onah, or a shailah) for none, all or part of [window]. */
    fun restState(
        timeline: Timeline,
        window: RestWindow,
    ): RestState {
        // The part of [window] from [start] to [end], or to its close when [end] is open; null when none of it.
        fun inWindow(
            start: Instant,
            end: Instant?,
        ) = maxOf(start, window.start)..<minOf(end ?: window.end, window.end)

        val spans =
            (
                timeline.periods.filter { it.kind != PeriodKind.PERMITTED }.map { inWindow(it.start, it.end) } +
                    timeline.onahs.map { inWindow(it.start, it.heldUntil) } +
                    timeline.pendingShailahs.map { inWindow(it.at, it.until) }
            ).filterNot { it.isEmpty() }
                .joinTouching({ it.start }, { it.endExclusive }) { span, end -> span.start..<end }
        if (spans.isEmpty()) return RestState.AllPermitted
        return if (spans.singleOrNull() == window.span) RestState.AllSeparated else RestState.SeparatedPart(spans)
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
