package app.fortyseah.ui

import app.cash.sqldelight.db.SqlDriver
import app.fortyseah.ui.model.HomeIcon
import app.fortyseah.ui.model.NotificationPrefs
import app.fortyseah.ui.model.ReminderKind
import kotlinx.datetime.TimeZone

/**
 * A phone on version 0.1.4 that may let reminders come, stop an app left unopened, keep a list as Samsung does and let an
 * app choose its language. It has a backup by a [backupName], an icon to change by a [homeIcon], a tour by a [memoryDriver].
 */
open class ReminderPhone(
    override var notificationsAllowed: Boolean? = true,
    override var pausesWhenUnused: Boolean? = true,
    override val hasNeverSleepingList: Boolean = false,
    override var canChooseLanguage: Boolean = false,
    override var memoryDriver: (() -> SqlDriver)? = null,
    override val canPickFiles: Boolean = false,
    override val backupName: String? = null,
    override var homeIcon: HomeIcon? = null,
    override val closesForIcon: Boolean = false,
) : Platform {
    override fun changeIcon(to: HomeIcon) {
        homeIcon = to
    }

    override val appVersion = "0.1.4"
    override var timeZone: TimeZone? = null
}

/** Her settings with every kind of reminder turned on. */
val everyReminderOn = NotificationPrefs(off = emptySet())

/** Her settings with every kind of reminder turned off. */
val everyReminderOff = NotificationPrefs(off = ReminderKind.entries.toSet())
