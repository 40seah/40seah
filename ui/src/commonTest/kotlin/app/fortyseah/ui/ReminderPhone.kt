package app.fortyseah.ui

import app.fortyseah.ui.model.NotificationPrefs
import app.fortyseah.ui.model.ReminderKind
import kotlinx.datetime.TimeZone

/** A phone on version 0.1.4 that may let reminders come, stop an app left unopened, and keep a list as Samsung does. */
open class ReminderPhone(
    override var notificationsAllowed: Boolean? = true,
    override var pausesWhenUnused: Boolean? = true,
    override val hasNeverSleepingList: Boolean = false,
) : Platform {
    override val appVersion = "0.1.4"
    override var timeZone: TimeZone? = null
}

/** Her settings with every kind of reminder turned off. */
val everyReminderOff = NotificationPrefs(off = ReminderKind.entries.toSet())
