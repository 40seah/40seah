package app.fortyseah.shell

/** Whether the phone lets an app's reminders come. Every member's default is a phone that always does. */
interface PhoneReminders {
    /** Whether the phone lets this app post notifications; null until the phone has answered. */
    val notificationsAllowed: Boolean? get() = true

    /** Asks for permission to post notifications: the phone's prompt, or its settings once it no longer prompts. */
    fun requestNotifications() {}

    /** Whether the phone lets this app set a notification for an exact moment. */
    val exactAlarmsAllowed: Boolean get() = true

    /** Opens the phone's page with the switch behind [exactAlarmsAllowed]. */
    fun openExactAlarmSetting() {}

    /** Whether the phone may stop this app, reminders and all, when it is left unopened; null where phones never do. */
    val pausesWhenUnused: Boolean? get() = null

    /** Opens the phone's page with the switch behind [pausesWhenUnused]. */
    fun openPauseSetting() {}

    /** Whether the phone has a list of its own of apps it never puts to sleep, which the app cannot read (Samsung). */
    val hasNeverSleepingList: Boolean get() = false

    /** Opens that list. */
    fun openNeverSleepingList() {}
}
