package app.fortyseah.android

import app.fortyseah.shell.AlarmReceiver
import app.fortyseah.shell.AlarmStyle

/** The reminders, and when the phone restarts, the app is updated, or the time, time zone or language changes. */
class ReminderReceiver : AlarmReceiver()

/** The reminders' alarms and notifications: a locked phone says only "Reminder", "Shabbos" or "Yom Tov". */
internal val REMINDERS =
    AlarmStyle(
        receiver = ReminderReceiver::class.java,
        show = "app.fortyseah.action.SHOW_REMINDER",
        renew = "app.fortyseah.action.REBUILD_REMINDERS",
        button = "app.fortyseah.action.BEDIKAH_DONE",
        channel = "reminders",
        icon = R.drawable.ic_stat_reminder,
        color = R.color.notification,
        isPrivate = true,
        open = { it.toFront() },
    )
