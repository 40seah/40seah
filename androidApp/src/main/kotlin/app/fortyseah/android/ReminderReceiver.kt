package app.fortyseah.android

import app.fortyseah.shell.AlarmReceiver
import app.fortyseah.shell.AlarmStyle
import app.fortyseah.shell.toFront

/** What Android wakes for a reminder, and for what the manifest lists. */
class ReminderReceiver : AlarmReceiver()

/** The reminders' alarms and notifications: a locked phone says only "Reminder", "Shabbos" or "Yom Tov". */
internal val REMINDERS =
    AlarmStyle(
        receiver = ReminderReceiver::class.java,
        show = "app.fortyseah.action.SHOW_REMINDER",
        renew = "app.fortyseah.action.REBUILD_REMINDERS",
        button = "app.fortyseah.action.BEDIKAH_DONE",
        channel = "reminders",
        icon = { it.homeIcon.onReminders },
        color = R.color.notification,
        isPrivate = true,
        leavesWhenOver = false,
        open = { it.toFront(FortySeahActivity::class.java) },
    )
