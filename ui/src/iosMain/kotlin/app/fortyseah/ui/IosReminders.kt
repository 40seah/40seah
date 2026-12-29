package app.fortyseah.ui

import app.fortyseah.design.phone.IosDisplay
import app.fortyseah.shell.IosNotifications
import app.fortyseah.ui.model.BackupReminders
import app.fortyseah.ui.model.ReminderSpan
import app.fortyseah.ui.text.backupReminders
import app.fortyseah.ui.text.checkOffReminder
import app.fortyseah.ui.text.reminderDoneLabel
import app.fortyseah.ui.text.scheduledReminders

/** The reminders on an iPhone, set ahead each time the app leaves the screen or has synced (ADR 0040). */
internal object IosReminders {
    private lateinit var model: AppModel

    val notifications =
        IosNotifications(
            buttonId = "done",
            category = { (if (it.button == null) "reminder:" else "bedikah:") + it.text.public },
            onAllowed = { model.platformChanged() },
            // Done on a bedikah reminder checks it off without opening the app.
            onButton = {
                model.checkOffReminder(it)
                model.sync.syncInBackground().finishedInBackground()
                planAhead().join()
            },
            onSettings = { model.pages.open(CardKind.NOTIFICATIONS) },
        )

    fun start(model: AppModel) {
        this.model = model
        notifications.start()
    }

    /** Replaces every scheduled notification with the current schedule; [planAhead] calls it. */
    suspend fun rebuild() =
        notifications.replace(now = model::now, buttonLabel = reminderDoneLabel()) {
            // The backups go by the phone's own clock, so in another time zone too none comes on Shabbos.
            scheduledReminders(model, IosDisplay.uses24HourClock, ReminderSpan.IPHONE).map { it.notification } +
                backupReminders(model, setOf(BackupReminders.IPHONE)).map { it.notification }
        }
}
