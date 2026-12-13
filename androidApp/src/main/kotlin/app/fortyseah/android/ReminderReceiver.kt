package app.fortyseah.android

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.fortyseah.data.BedikahSlot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

/**
 * Shows a reminder when its alarm goes off, checks a bedikah off from its Done button, and rebuilds the schedule
 * after either and whenever the phone restarts, the app is updated, or the time, time zone or language changes.
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val app = context.applicationContext as FortySeahApplication
        val done = goAsync()
        scope.launch {
            try {
                when (intent.action) {
                    ReminderScheduler.ACTION_SHOW -> {
                        ReminderScheduler.show(context, intent)
                    }

                    ReminderScheduler.ACTION_DONE -> {
                        val slot = intent.getStringExtra(ReminderScheduler.EXTRA_SLOT)?.let(BedikahSlot::of)
                        val day = intent.getStringExtra(ReminderScheduler.EXTRA_DAY)?.let(LocalDate::parse)
                        // The model is main-thread only, as in the rebuild.
                        slot?.let { withContext(Dispatchers.Main) { app.model.checkOff(it, day) } }
                        val id = intent.getIntExtra(ReminderScheduler.EXTRA_ID, 0)
                        context.getSystemService(NotificationManager::class.java).cancel(id)
                    }
                }
                ReminderScheduler.rebuild(context, app.model)
            } finally {
                done.finish()
            }
        }
    }

    private companion object {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }
}
