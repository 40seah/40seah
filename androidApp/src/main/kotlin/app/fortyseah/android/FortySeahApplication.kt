package app.fortyseah.android

import android.app.Application
import app.fortyseah.data.LocalStore
import app.fortyseah.diagnostics.DebugLog
import app.fortyseah.store.openDriver
import app.fortyseah.ui.AppModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Holds the database and the screens' model for the app's whole life, so turning the phone keeps an entry that is
 * counting down. The model's platform belongs to the current activity and is swapped when the activity is recreated.
 */
class FortySeahApplication : Application() {
    val store: LocalStore by lazy { LocalStore(openDriver(this)) }

    /** The screens' model. With no screen open it has no platform, which is enough to rebuild reminders and to sync. */
    val model: AppModel by lazy { AppModel(store, onSynced = ::planAhead) }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        // Outside the backed-up files, so debug mode stays on this phone.
        DebugLog.start(noBackupFilesDir.path)
    }

    /** Sets again what the phone does while the app is closed: its reminders, and the syncs if it shares. */
    fun planAhead(): Job =
        scope.launch {
            ReminderScheduler.rebuild(this@FortySeahApplication, model)
            // Last, as it may end the job that keeps the app running. The store is main-thread only.
            withContext(Dispatchers.Main) { model.sharing?.let { SyncJob.plan(this@FortySeahApplication, it.plan()) } }
        }
}
