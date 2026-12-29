package app.fortyseah.android

import android.app.Application
import app.fortyseah.data.LocalStore
import app.fortyseah.design.phone.AndroidDisplay
import app.fortyseah.diagnostics.DebugLog
import app.fortyseah.shell.AlarmApp
import app.fortyseah.shell.PhoneAlarms
import app.fortyseah.shell.isSamsung
import app.fortyseah.shell.pausesWhenUnused
import app.fortyseah.store.openDriver
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.model.ReminderSpan
import app.fortyseah.ui.text.backupReminders
import app.fortyseah.ui.text.checkOffReminder
import app.fortyseah.ui.text.reminderChannelName
import app.fortyseah.ui.text.reminderDoneLabel
import app.fortyseah.ui.text.scheduledReminders
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Instant

/**
 * Holds the database and the screens' model for the app's whole life, so turning the phone keeps an entry that is
 * counting down. The model's platform belongs to the current activity and is swapped when the activity is recreated.
 */
class FortySeahApplication :
    Application(),
    AlarmApp {
    val store: LocalStore by lazy { LocalStore(openDriver(this)) }

    /** The screens' model. With no screen open it has no platform, which is enough to rebuild reminders and to sync. */
    val model: AppModel by lazy { AppModel(store, onSynced = ::planAhead) }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        // Outside the backed-up files, so debug mode stays on this phone.
        DebugLog.start(noBackupFilesDir.path)
    }

    override val alarms by lazy { PhoneAlarms(this, REMINDERS) }

    override fun mayShow(until: Instant): Boolean = model.reminders.mayRemind(until)

    override suspend fun channelName(): String = reminderChannelName()

    override suspend fun buttonLabel(): String = reminderDoneLabel()

    /** Done on a bedikah reminder, which checks it off without opening the app. */
    override fun onButton(values: Map<String, String?>) = model.checkOffReminder(values)

    /** Sets again what the phone does while the app is closed: its reminders, and the syncs if it shares. */
    override fun planAhead(): Job =
        scope.launch {
            alarms.replace {
                val uses24HourClock = AndroidDisplay(this@FortySeahApplication).uses24HourClock
                scheduledReminders(model, uses24HourClock, ReminderSpan.ANDROID).map { it.notification } +
                    backupReminders(model, model.reminders.backupsNeeded(pausesWhenUnused(), isSamsung))
                        .map { it.notification }
            }
            // Last, as it may end the job that keeps the app running. The store is main-thread only.
            withContext(Dispatchers.Main) { model.sharing?.let { SyncJob.plan(this@FortySeahApplication, it.plan()) } }
        }
}
