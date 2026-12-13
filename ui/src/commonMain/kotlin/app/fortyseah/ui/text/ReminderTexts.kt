package app.fortyseah.ui.text

import app.fortyseah.engine.time.Onah
import app.fortyseah.ui.model.NotificationPrefs
import app.fortyseah.ui.model.Reminder
import app.fortyseah.ui.model.ReminderText
import app.fortyseah.ui.model.RestState
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.am
import app.fortyseah.ui.res.notify_bedikah
import app.fortyseah.ui.res.notify_channel
import app.fortyseah.ui.res.notify_hefsek
import app.fortyseah.ui.res.notify_hefsek_before_candles
import app.fortyseah.ui.res.notify_mikvah
import app.fortyseah.ui.res.notify_onah_day
import app.fortyseah.ui.res.notify_onah_night
import app.fortyseah.ui.res.notify_permitted_shabbos
import app.fortyseah.ui.res.notify_permitted_yomtov
import app.fortyseah.ui.res.notify_public
import app.fortyseah.ui.res.notify_separated_part
import app.fortyseah.ui.res.notify_separated_shabbos
import app.fortyseah.ui.res.notify_separated_yomtov
import app.fortyseah.ui.res.pm
import app.fortyseah.ui.res.shabbos
import app.fortyseah.ui.res.weekday_time
import app.fortyseah.ui.res.weekdays
import app.fortyseah.ui.res.yomtov
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.getStringArray
import kotlin.time.Instant

/** A notification's two faces: [text] once the phone is unlocked, [public] on the lock screen. */
data class NotificationText(
    val text: String,
    val public: String,
)

/**
 * The words of a [Reminder] in the user's language, outside any screen (the phone posts them later), with times on
 * the phone's 12 or 24 hour clock ([uses24HourClock]). Locked, a notification says only "Reminder", or "Shabbos" or
 * "Yom Tov" for the status; with discreet wording on, the unlocked text is the user's own wording too.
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
                if (text.yomTov) Res.string.yomtov else Res.string.shabbos,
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
                getString(Res.string.notify_bedikah, text.day.toString())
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
                            getString(
                                Res.string.notify_separated_part,
                                dayAndTime(state.from, tz, uses24HourClock),
                                dayAndTime(state.to, tz, uses24HourClock),
                            )
                        }
                    }
                if (text.hefsekDue) "$status\n${getString(Res.string.notify_hefsek_before_candles)}" else status
            }
        }
    return NotificationText(words, public)
}

/** The name of the phone's notification channel: "Reminders", which says nothing about the app. */
suspend fun reminderChannelName(): String = getString(Res.string.notify_channel)

/** "4:12 PM", or "16:12" on the 24 hour clock. */
private suspend fun clockTime(
    instant: Instant,
    tz: TimeZone,
    uses24HourClock: Boolean,
): String =
    clockText(
        instant.toLocalDateTime(tz).time,
        is24Hour = uses24HourClock,
        am = getString(Res.string.am),
        pm = getString(Res.string.pm),
    )

/** "Friday 4:12 PM". */
private suspend fun dayAndTime(
    instant: Instant,
    tz: TimeZone,
    uses24HourClock: Boolean,
): String {
    val weekday = getStringArray(Res.array.weekdays)[instant.toLocalDateTime(tz).dayOfWeek.isoDayNumber - 1]
    return getString(Res.string.weekday_time, weekday, clockTime(instant, tz, uses24HourClock))
}
