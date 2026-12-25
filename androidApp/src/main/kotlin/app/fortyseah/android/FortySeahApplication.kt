package app.fortyseah.android

import android.app.Application
import app.fortyseah.data.LocalStore
import app.fortyseah.data.openDriver
import app.fortyseah.diagnostics.DebugLog
import app.fortyseah.ui.AppModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Holds the database and the screens' model for the app's whole life, so turning the phone keeps an entry that is
 * counting down. The model's platform belongs to the current activity and is swapped when the activity is recreated.
 */
class FortySeahApplication : Application() {
    val store: LocalStore by lazy { LocalStore(openDriver(this)) }

    /** The screens' model. With no screen open it has no platform, which is enough to rebuild reminders. */
    val model: AppModel by lazy { AppModel(store, onSynced = ::rebuildReminders) }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        // Outside the backed-up files, so debug mode stays on this phone.
        DebugLog.start(noBackupFilesDir.path)
    }

    /** Rebuilds the reminder schedule without waiting for it. */
    fun rebuildReminders() {
        scope.launch { ReminderScheduler.rebuild(this@FortySeahApplication, model) }
    }
}
