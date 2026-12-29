package app.fortyseah.ui.model

import app.fortyseah.data.BedikahSlot
import app.fortyseah.data.slot
import app.fortyseah.engine.facts.Occasion
import app.fortyseah.engine.facts.RestState
import app.fortyseah.engine.facts.Snapshot
import app.fortyseah.engine.rules.BedikahTime
import app.fortyseah.shell.DAYS_SET_AHEAD
import app.fortyseah.shell.res.how_long_before
import app.fortyseah.ui.CardKind
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.notif_bedikah_lead
import app.fortyseah.ui.res.notif_hefsek
import app.fortyseah.ui.res.notif_mikvah
import app.fortyseah.ui.res.notif_mikvah_lead
import app.fortyseah.ui.res.notif_onah
import app.fortyseah.ui.res.settings_notifications
import app.fortyseah.ui.res.shabbos_lead
import app.fortyseah.ui.res.shabbos_status
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.instantIn
import app.fortyseah.zmanim.plusDays
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import org.jetbrains.compose.resources.StringResource
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import app.fortyseah.shell.res.Res as ShellRes

/**
 * [key] and [leadKey] name it in the stored settings. A bedikah's lead is before sunset; the others go at clock
 * times. [card] has its switch.
 */
enum class ReminderKind(
    val key: String,
    val leadKey: String,
    val defaultLead: Duration,
    val title: StringResource,
    val leadTitle: StringResource,
    val startsOn: Boolean = true,
    val card: CardKind = CardKind.NOTIFICATIONS,
) {
    HEFSEK("hefsek", "hefsek-lead", 1.hours, Res.string.notif_hefsek, ShellRes.string.how_long_before),

    /** An onah's start, and the bedikah it calls for as it ends. */
    ONAH("onah", "onah-lead", 1.hours, Res.string.notif_onah, ShellRes.string.how_long_before),

    /** The bedikos of the seven days, on the Bedikos page (ADR 0103). */
    BEDIKAH(
        "seven-days-bedikos",
        "bedikah-lead",
        30.minutes,
        Res.string.settings_notifications,
        Res.string.notif_bedikah_lead,
        startsOn = false,
        card = CardKind.BEDIKOS,
    ),

    /** "Afternoon of day 7": this long before nightfall. */
    MIKVAH("mikvah", "mikvah-lead", 3.hours, Res.string.notif_mikvah, Res.string.notif_mikvah_lead),

    /** The one status notification before Shabbos or Yom Tov. */
    REST_STATUS(
        "rest-status",
        "rest-lead",
        1.hours,
        Res.string.shabbos_status,
        Res.string.shabbos_lead,
        card = CardKind.SHABBOS,
    ),
    ;

    companion object {
        /** The kinds off until turned on. */
        val START_OFF: Set<ReminderKind> = entries.filterNot { it.startsOn }.toSet()
    }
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
     * one after an onah, or [inOnah], has no day.
     */
    data class Bedikah(
        val slot: BedikahSlot,
        val day: Int? = null,
        val sunset: Instant? = null,
        val inOnah: Boolean = false,
    ) : ReminderText

    data class Mikvah(
        val night: Instant,
    ) : ReminderText

    data class RestStatus(
        val yomTov: Boolean,
        val state: RestState,
        /** A hefsek is due before candle lighting. */
        val hefsekDue: Boolean,
        /** When she can go to the mikvah, that night or once it ends: she prepares before candle lighting. */
        val mikvahNight: Instant? = null,
        /** On [mikvahNight] itself instead. */
        val preparesThatNight: Boolean = false,
        /** An onah in it that asks only for a bedikah. */
        val bedikahIn: OpenEndRange<Instant>? = null,
    ) : ReminderText
}

/**
 * One scheduled notification. [ends] is when what it is about is over: until then, once due, Today's notifications
 * card shows it again. [exact] asks the phone not to move it (the hefsek deadline).
 */
data class Reminder(
    val kind: ReminderKind,
    val at: Instant,
    val text: ReminderText,
    val ends: Instant,
    val exact: Boolean = false,
    /** For a bedikah of the seven days, the day it is for, as the engine files it; its Done button checks it off. */
    val bedikahDay: LocalDate? = null,
) {
    /** Stable for the same reminder from one rebuild to the next, so a rebuild replaces rather than adds. */
    val key: String get() = listOfNotNull(kind.name, bedikahSlot?.key, at.epochSeconds).joinToString("-")

    /** The bedikah this reminds of, which its Done button checks off; null for the other kinds. */
    val bedikahSlot: BedikahSlot? get() = (text as? ReminderText.Bedikah)?.slot
}

/**
 * The reminders from now on: [ahead] for the phone to send, in order; [earlier] already due and still about
 * something to come or under way, latest first, for Today's notifications card.
 */
data class ReminderSchedule(
    val ahead: List<Reminder>,
    val earlier: List<Reminder>,
)

/**
 * Why a phone may stop the reminders while the app goes unopened, and [after] how many days since it was last opened
 * each asks her to open it, before that happens or as it does.
 */
enum class BackupReminders(
    val after: List<Int>,
) {
    /**
     * Samsung puts an app to sleep after 16 days, unless she put it on the list of those that never sleep. Twice, as a
     * phone that is off misses one, with a day between, so that a Shabbos does not make them one.
     */
    SAMSUNG(listOf(13, 15)),

    /** Android pauses an unused app after about 90 days, unless she turned that off for it. */
    PAUSED(listOf(60, 75)),

    /** An iPhone has only the reminders set when the app was last open ([ReminderSpan.IPHONE]). */
    IPHONE(List(6) { 56 + 30 * it }),
}

/** How many [days] ahead a phone is given its reminders, and at most how many of them, the soonest first. */
enum class ReminderSpan(
    val days: Int,
    val max: Int,
) {
    /** Android wakes the app each day to roll them forward, and holds them all. */
    ANDROID(DAYS_SET_AHEAD, Int.MAX_VALUE),

    /** An iPhone wakes the app for nothing. It keeps 64 set ahead, its [BackupReminders] among them. */
    IPHONE(60, 64 - BackupReminders.IPHONE.after.size),
}

/** The per-phone notification settings: never backed up or synced. */
data class NotificationPrefs(
    val off: Set<ReminderKind> = ReminderKind.START_OFF,
    /** How long before, for each kind that has a lead time. */
    val leads: Map<ReminderKind, Duration> = DEFAULT_LEADS,
    /** The clock time of the day's morning bedikah. The other ([BedikahTime.BEFORE_SUNSET]) goes before sunset. */
    val bedikahTime: LocalTime = LocalTime(9, 0),
    /** Neutral wording on the unlocked phone too, with the user's own text. */
    val discreet: Boolean = false,
    val discreetText: String = "",
) {
    /** Every kind is turned off: no reminder comes at all. */
    val allOff: Boolean get() = ReminderKind.entries.none(::on)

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
     * When the bedikah at [time] on [date] is due: the one before sunset by the bedikah lead before that day's
     * [sunset], the morning one at [bedikahTime], but not before [start], when one counts for the day.
     */
    fun bedikahAt(
        date: LocalDate,
        time: BedikahTime,
        sunset: Instant,
        start: Instant,
        tz: TimeZone,
    ): Instant =
        if (time ==
            BedikahTime.BEFORE_SUNSET
        ) {
            sunset - lead(ReminderKind.BEDIKAH)
        } else {
            morningBedikahAt(date, start, tz)
        }

    /** Her [bedikahTime] on [date], but not before [start]. */
    fun morningBedikahAt(
        date: LocalDate,
        start: Instant,
        tz: TimeZone,
    ): Instant = maxOf(LocalDateTime(date, bedikahTime).instantIn(tz), start)

    companion object {
        val DEFAULT_LEADS: Map<ReminderKind, Duration> =
            ReminderKind.entries.associateWith { it.defaultLead }
    }
}

/**
 * The engine's occasions as notifications, by her settings. None goes inside a Shabbos or Yom Tov, when the phone is
 * not checked; one status notification goes before each instead.
 */
object Reminders {
    /**
     * The reminders of [snapshot] over [span], by [prefs]. [checkedOff] holds the day's bedikos already checked off or
     * asked about, which need no reminder. On a phone that is not [hers] no bedikah is reminded of: it is hers to do.
     */
    fun schedule(
        snapshot: Snapshot,
        prefs: NotificationPrefs,
        span: ReminderSpan,
        checkedOff: Set<Pair<LocalDate, BedikahSlot>> = emptySet(),
        hers: Boolean = true,
    ): ReminderSchedule {
        val now = snapshot.now
        val tz = snapshot.place.timeZone
        val until = snapshot.date.plusDays(span.days).atStartOfDayIn(tz)
        val occasions = snapshot.occasions(span.days)
        val windows = occasions.filterIsInstance<Occasion.Rest>()

        /** A reminder of [kind], its lead time before [at], about something over at [ends]. */
        fun before(
            kind: ReminderKind,
            at: Instant,
            text: ReminderText,
            ends: Instant,
            exact: Boolean = false,
        ) = Reminder(kind, at - prefs.lead(kind), text, ends, exact)

        val out =
            occasions
                .flatMap { o ->
                    when (o) {
                        is Occasion.Hefsek -> {
                            listOf(before(ReminderKind.HEFSEK, o.at, ReminderText.Hefsek(o.at), o.ends, exact = true))
                        }

                        is Occasion.Mikvah -> {
                            listOf(before(ReminderKind.MIKVAH, o.at, ReminderText.Mikvah(o.at), o.ends))
                        }

                        is Occasion.OnahStart -> {
                            listOf(before(ReminderKind.ONAH, o.at, ReminderText.OnahStart(o.onah, o.at), o.ends))
                        }

                        is Occasion.BedikahDay -> {
                            o.times.filter { (o.date to it.slot) !in checkedOff }.map { time ->
                                val sunset = o.at.takeIf { time == BedikahTime.BEFORE_SUNSET }
                                val at = prefs.bedikahAt(o.date, time, o.at, o.from, tz)
                                Reminder(
                                    ReminderKind.BEDIKAH,
                                    at,
                                    ReminderText.Bedikah(time.slot, o.day, sunset),
                                    o.ends,
                                    bedikahDay = o.date,
                                )
                            }
                        }

                        is Occasion.BedikahAfterOnah -> {
                            // Her morning time, unless it is after candle lighting, when no reminder comes.
                            val morning = o.bestOn?.let { prefs.morningBedikahAt(it, o.at, tz) }
                            listOf(
                                Reminder(
                                    ReminderKind.ONAH,
                                    morning?.takeIf { at -> windows.none { at in it } } ?: o.at,
                                    ReminderText.Bedikah(BedikahSlot.AfterOnah, inOnah = o.inOnah),
                                    o.ends,
                                ),
                            )
                        }

                        is Occasion.Rest -> {
                            val text =
                                ReminderText.RestStatus(
                                    o.yomTov,
                                    o.state,
                                    o.hefsekDue,
                                    o.mikvahNight,
                                    o.preparesThatNight,
                                    o.bedikahIn,
                                )
                            listOf(before(ReminderKind.REST_STATUS, o.at, text, o.ends)).filter { o.ends > now }
                        }
                    }
                }.filter { prefs.on(it.kind) && (hers || it.bedikahSlot == null) }

        // None goes inside a window, so none is listed as earlier from one.
        val listed = out.filter { r -> windows.none { r.at in it } }.distinctBy { it.key }.sortedBy { it.at }
        return ReminderSchedule(
            ahead = listed.filter { it.at > now && it.at < until }.take(span.max),
            earlier = listed.filter { it.at <= now && it.ends > now }.asReversed(),
        )
    }

    /**
     * When to ask her to open the app: 11:00 on each day of [which] since she last [opened] it, or on the weekday
     * before a Shabbos or Yom Tov, without those past by [now]. None with every kind off. Both times are the phone's.
     */
    fun backups(
        snapshot: Snapshot,
        prefs: NotificationPrefs,
        opened: LocalDate,
        now: LocalDateTime,
        which: Set<BackupReminders>,
    ): List<LocalDateTime> =
        if (prefs.allOff) {
            emptyList()
        } else {
            which
                .flatMap { it.after }
                .map { LocalDateTime(snapshot.weekdayBy(opened.plusDays(it)), BACKUP_TIME) }
                .filter { it > now }
                .distinct()
                .sorted()
        }

    /** Late enough to be up, and before candle lighting on any day of the year. */
    private val BACKUP_TIME = LocalTime(11, 0)
}
