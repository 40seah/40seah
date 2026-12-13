package app.fortyseah.ui.model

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
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** The kinds of reminder, each with its own switch and lead time on the Notifications card. */
enum class ReminderKind {
    HEFSEK,
    ONAH,
    BEDIKAH,
    MIKVAH,

    /** The one status notification before Shabbos or Yom Tov. */
    REST_STATUS,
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

    /** A bedikah on [day] of the seven days. */
    data class Bedikah(
        val day: Int,
    ) : ReminderText

    data class Mikvah(
        val night: Instant,
    ) : ReminderText

    data class RestStatus(
        val yomTov: Boolean,
        val state: RestState,
        /** A hefsek is due before candle lighting. */
        val hefsekDue: Boolean,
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
}

/** The per-phone notification settings: never backed up or synced. */
data class NotificationPrefs(
    val hefsek: Boolean = true,
    val hefsekLead: Duration = 1.hours,
    val onah: Boolean = true,
    val onahLead: Duration = 1.hours,
    val bedikos: Boolean = true,
    /** Clock times of the bedikos, morning and afternoon; as many are used as the custom's bedikos a day. */
    val bedikahTimes: List<LocalTime> = DEFAULT_BEDIKAH_TIMES,
    val mikvah: Boolean = true,
    /** "Afternoon of day 7": this long before nightfall. */
    val mikvahLead: Duration = 3.hours,
    val restStatus: Boolean = true,
    val restLead: Duration = 1.hours,
    /** Neutral wording on the unlocked phone too, with the user's own text. */
    val discreet: Boolean = false,
    val discreetText: String = "",
) {
    fun enabled(kind: ReminderKind): Boolean =
        when (kind) {
            ReminderKind.HEFSEK -> hefsek
            ReminderKind.ONAH -> onah
            ReminderKind.BEDIKAH -> bedikos
            ReminderKind.MIKVAH -> mikvah
            ReminderKind.REST_STATUS -> restStatus
        }

    companion object {
        val DEFAULT_BEDIKAH_TIMES: List<LocalTime> =
            listOf(LocalTime(9, 0), LocalTime(16, 0), LocalTime(12, 30), LocalTime(19, 0))

        /** Lead times offered on the cards. */
        val LEAD_CHOICES: List<Duration> = listOf(15.minutes, 30.minutes, 1.hours, 2.hours, 3.hours)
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

    fun schedule(
        entries: List<Entry>,
        settings: HalachicSettings,
        prefs: NotificationPrefs,
        place: Place,
        now: Instant,
        days: Int = DAYS,
        clock: HalachicClock = HalachicClock(settings.time),
    ): List<Reminder> {
        val tz = place.timeZone
        val today = now.toLocalDateTime(tz).date
        val last = today.plusDays(days)
        val until = last.atStartOfDayIn(tz)
        val timeline = Engine.computeTimeline(entries, settings, place, today.plusDays(-1), last, clock)
        val windows = clock.restWindows(today, last, place)
        val status = Engine.status(entries, settings, place, now, clock)
        val out = mutableListOf<Reminder>()

        val next = status.next
        if (prefs.hefsek && next is NextEntry.Hefsek) {
            var date = maxOf(next.earliestDate, today)
            repeat(HEFSEK_DAYS) {
                val deadline = Engine.hefsekDeadline(settings, place, date, clock)
                out += Reminder(ReminderKind.HEFSEK, deadline - prefs.hefsekLead, ReminderText.Hefsek(deadline), true)
                date = date.plusDays(1)
            }
        }

        if (prefs.mikvah && next is NextEntry.Mikvah) {
            out += Reminder(ReminderKind.MIKVAH, next.night - prefs.mikvahLead, ReminderText.Mikvah(next.night))
        }

        if (prefs.onah && !status.vestosPaused) {
            timeline.onahs
                .filter { it.start > now && kindAt(timeline, it.start) == PeriodKind.PERMITTED }
                .forEach {
                    out +=
                        Reminder(
                            ReminderKind.ONAH,
                            it.start - prefs.onahLead,
                            ReminderText.OnahStart(it.slot.onah, it.start),
                        )
                }
        }

        val perDay = settings.separation.bedikosPerDay
        if (prefs.bedikos && perDay > 0) {
            timeline.cycles.forEach { cycle ->
                val hefsekAt = cycle.hefsekAt ?: return@forEach
                val end = cycle.mikvahNight ?: return@forEach
                cycle.sevenDays.forEachIndexed { index, date ->
                    prefs.bedikahTimes.take(perDay).forEach { time ->
                        val at = LocalDateTime(date, time).toInstant(tz)
                        if (at > hefsekAt && at < end && !cycle.endedBySighting) {
                            out += Reminder(ReminderKind.BEDIKAH, at, ReminderText.Bedikah(index + 1))
                        }
                    }
                }
            }
        }

        if (prefs.restStatus) {
            windows.filter { it.start > now }.forEach { window ->
                out +=
                    Reminder(
                        ReminderKind.REST_STATUS,
                        window.start - prefs.restLead,
                        ReminderText.RestStatus(
                            yomTov = window.days.any { it.yomTov != null },
                            state = restState(timeline, window),
                            hefsekDue = hefsekDue(timeline, window, tz),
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

    /** Separated (any period but permitted, or an onah) for none, all or part of [window]. */
    fun restState(
        timeline: Timeline,
        window: RestWindow,
    ): RestState {
        val spans =
            (
                timeline.periods
                    .filter { it.kind != PeriodKind.PERMITTED }
                    .map { it.start to (it.end ?: window.end) } +
                    timeline.onahs.map { it.start to it.end }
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
