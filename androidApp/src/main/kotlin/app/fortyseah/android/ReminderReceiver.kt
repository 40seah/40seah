package app.fortyseah.android

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Shows a reminder when its alarm goes off, and rebuilds the schedule after it and whenever the phone restarts,
 * the app is updated, or the time, time zone or language changes.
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
                if (intent.action == ReminderScheduler.ACTION_SHOW) {
                    ReminderScheduler.show(
                        context,
                        intent.getIntExtra(ReminderScheduler.EXTRA_ID, 0),
                        intent.getStringExtra(ReminderScheduler.EXTRA_TEXT).orEmpty(),
                        intent.getStringExtra(ReminderScheduler.EXTRA_PUBLIC).orEmpty(),
                    )
                }
                ReminderScheduler.rebuild(context, app.backgroundModel())
            } finally {
                done.finish()
            }
        }
    }

    private companion object {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }
}
