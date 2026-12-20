package app.fortyseah.ui.text

import app.fortyseah.data.BedikahSlot
import app.fortyseah.design.res.am
import app.fortyseah.design.res.pm
import app.fortyseah.design.res.weekdays
import app.fortyseah.engine.time.Onah
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.model.NotificationPrefs
import app.fortyseah.ui.model.Reminder
import app.fortyseah.ui.model.ReminderKind
import app.fortyseah.ui.model.ReminderText
import app.fortyseah.ui.model.RestState
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.notify_bedikah
import app.fortyseah.ui.res.notify_bedikah_after_onah
import app.fortyseah.ui.res.notify_bedikah_sunset
import app.fortyseah.ui.res.notify_channel
import app.fortyseah.ui.res.notify_done
import app.fortyseah.ui.res.notify_hefsek
import app.fortyseah.ui.res.notify_hefsek_before_candles
import app.fortyseah.ui.res.notify_mikvah
import app.fortyseah.ui.res.notify_onah_day
import app.fortyseah.ui.res.notify_onah_night
import app.fortyseah.ui.res.notify_permitted_shabbos
import app.fortyseah.ui.res.notify_permitted_yomtov
import app.fortyseah.ui.res.notify_prepare_mikvah
import app.fortyseah.ui.res.notify_public
import app.fortyseah.ui.res.notify_separated_part
import app.fortyseah.ui.res.notify_separated_shabbos
import app.fortyseah.ui.res.notify_separated_yomtov
import app.fortyseah.ui.res.weekday_time
import app.fortyseah.ui.res.yomtov
import app.fortyseah.zmanim.ui.res.shabbos
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.getStringArray
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** A notification's two faces: [text] once the phone is unlocked, [public] on the lock screen. */
data class NotificationText(
    val text: String,
    val public: String,
) {
    /** The first line, the notification's title. */
    val title: String get() = text.substringBefore('\n')

    /** The rest, on one line under the title. */
    val body: String get() = text.substringAfter('\n', "").replace('\n', ' ')
}

/**
 * Locked, a notification says only "Reminder", "Shabbos" or "Yom Tov"; with Hide notification details on, the
 * unlocked text is the user's own words too, or "Reminder" when they wrote none.
 */
suspend fun reminderText(
    reminder: Reminder,
    prefs: NotificationPrefs,
    tz: TimeZone,
    uses24HourClock: Boolean,
): NotificationText {
    val text = reminder.text
    val neutral = getString(Res.string.notify_public)
    val public =
        if (text is ReminderText.RestStatus) {
            getString(
                if (text.yomTov) Res.string.yomtov else ZmanimRes.string.shabbos,
            )
        } else {
            neutral
        }
    if (prefs.discreet) return NotificationText(prefs.discreetText.ifBlank { neutral }, public)
    val words =
        when (text) {
            is ReminderText.Hefsek -> {
                getString(Res.string.notify_hefsek, clockTime(text.deadline, tz, uses24HourClock))
            }

            is ReminderText.OnahStart -> {
                getString(
                    if (text.onah == Onah.NIGHT) Res.string.notify_onah_night else Res.string.notify_onah_day,
                    clockTime(text.start, tz, uses24HourClock),
                )
            }

            is ReminderText.Bedikah -> {
                val day = text.day?.toString()
                when {
                    day == null -> {
                        getString(Res.string.notify_bedikah_after_onah)
                    }

                    text.sunset != null -> {
                        getString(
                            Res.string.notify_bedikah_sunset,
                            day,
                            clockTime(text.sunset, tz, uses24HourClock),
                        )
                    }

                    else -> {
                        getString(Res.string.notify_bedikah, day)
                    }
                }
            }

            is ReminderText.Mikvah -> {
                getString(Res.string.notify_mikvah, clockTime(text.night, tz, uses24HourClock))
            }

            is ReminderText.RestStatus -> {
                val status =
                    when (val state = text.state) {
                        RestState.AllPermitted -> {
                            val yomTov = Res.string.notify_permitted_yomtov
                            getString(if (text.yomTov) yomTov else Res.string.notify_permitted_shabbos)
                        }

                        RestState.AllSeparated -> {
                            val yomTov = Res.string.notify_separated_yomtov
                            getString(if (text.yomTov) yomTov else Res.string.notify_separated_shabbos)
                        }

                        is RestState.SeparatedPart -> {
                            state.spans
                                .map {
                                    getString(
                                        Res.string.notify_separated_part,
                                        dayAndTime(it.start, tz, uses24HourClock),
                                        dayAndTime(it.endExclusive, tz, uses24HourClock),
                                    )
                                }.joinToString("\n")
                        }
                    }
                listOfNotNull(
                    status,
                    if (text.hefsekDue) getString(Res.string.notify_hefsek_before_candles) else null,
                    text.mikvahNight?.let {
                        getString(
                            Res.string.notify_prepare_mikvah,
                            dayAndTime(it, tz, uses24HourClock),
                        )
                    },
                ).joinToString("\n")
            }
        }
    return NotificationText(words, public)
}

/** A reminder in words for the phone's scheduler; [done] is what its Done button hands to [checkOffReminder]. */
data class ScheduledReminder(
    val reminder: Reminder,
    val text: NotificationText,
    val done: Map<String, String>?,
)

/** The rolling schedule in the user's language. Main thread only: the model's zmanim cache is not thread-safe. */
suspend fun scheduledReminders(
    model: AppModel,
    uses24HourClock: Boolean,
): List<ScheduledReminder> {
    val prefs = model.notificationPrefs()
    val tz = model.reminderZone()
    return model.reminders().ahead.map { reminder ->
        val done =
            reminder.bedikahSlot?.let {
                mapOf(
                    DONE_SLOT to it.key,
                    DONE_DAY to
                        reminder.at
                            .toLocalDateTime(tz)
                            .date
                            .toString(),
                )
            }
        ScheduledReminder(reminder, reminderText(reminder, prefs, tz, uses24HourClock), done)
    }
}

/** A notification on Today's card, and the weekday and time it goes or went, such as "Friday 3:11 PM". */
data class CardNotification(
    val text: NotificationText,
    val time: String,
)

/**
 * Today's notifications card: the next notification to come, and those already due that still matter, latest first.
 * [allOff] when every kind is turned off in Settings.
 */
data class RecentNotifications(
    val next: CardNotification?,
    val earlier: List<CardNotification>,
    val allOff: Boolean,
)

/**
 * Today's notifications card, in full words even with Hide notification details on, as only the open app shows
 * them. Main thread only, as [scheduledReminders].
 */
suspend fun recentNotifications(
    model: AppModel,
    uses24HourClock: Boolean,
): RecentNotifications {
    val schedule = model.reminders()
    val settings = model.notificationPrefs()
    val prefs = settings.copy(discreet = false)
    val tz = model.reminderZone()

    suspend fun onCard(reminder: Reminder) =
        CardNotification(
            reminderText(reminder, prefs, tz, uses24HourClock),
            dayAndTime(reminder.at, tz, uses24HourClock),
        )
    return RecentNotifications(
        schedule.ahead.firstOrNull()?.let { onCard(it) },
        schedule.earlier.map { onCard(it) },
        allOff = ReminderKind.entries.none(settings::on),
    )
}

/** The place's time zone, or the phone's with no place yet. */
private fun AppModel.reminderZone(): TimeZone = place()?.timeZone ?: TimeZone.currentSystemDefault()

/** Done on a bedikah reminder: checks off the bedikah its [done] names, as the phone kept it. */
fun AppModel.checkOffReminder(done: Map<*, *>) {
    val slot = (done[DONE_SLOT] as? String)?.let(BedikahSlot::of) ?: return
    checkOff(slot, (done[DONE_DAY] as? String)?.let(LocalDate::parse))
}

private const val DONE_SLOT = "slot"
private const val DONE_DAY = "day"

/** The name of the phone's notification channel: "Reminders", which says nothing about the app. */
suspend fun reminderChannelName(): String = getString(Res.string.notify_channel)

suspend fun reminderDoneLabel(): String = getString(Res.string.notify_done)

/** "4:12 PM", or "16:12" on the 24 hour clock. */
private suspend fun clockTime(
    instant: Instant,
    tz: TimeZone,
    uses24HourClock: Boolean,
): String =
    clockText(
        instant.toLocalDateTime(tz).time,
        is24Hour = uses24HourClock,
        am = getString(DesignRes.string.am),
        pm = getString(DesignRes.string.pm),
    )

/** "Friday 4:12 PM". */
private suspend fun dayAndTime(
    instant: Instant,
    tz: TimeZone,
    uses24HourClock: Boolean,
): String {
    val weekday = getStringArray(DesignRes.array.weekdays)[instant.toLocalDateTime(tz).dayOfWeek.isoDayNumber - 1]
    return getString(Res.string.weekday_time, weekday, clockTime(instant, tz, uses24HourClock))
}
