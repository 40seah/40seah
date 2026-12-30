package app.fortyseah.shell

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.fortyseah.shell.PhoneAlarms.Companion.until
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Clock

/** What an app with alarms is, for [AlarmReceiver] to work with. Its model is for the main thread alone. */
interface AlarmApp {
    val alarms: PhoneAlarms

    /** Whether a notification may show now that its alarm went off. Called on the main thread. */
    fun mayShow(): Boolean = true

    /** The name of the notifications' channel in the phone's settings. */
    suspend fun channelName(): String

    /** What its notifications' button says; null where they have none. */
    suspend fun buttonLabel(): String? = null

    /** A notification's button was pressed, with its [PhoneNotification.button]. Called on the main thread. */
    fun onButton(values: Map<String, String?>) {}

    /** Sets again what the phone does while the app is closed. */
    fun planAhead(): Job
}

/**
 * Shows a notification when its alarm goes off, unless a sleeping phone held it too long, hands its button back to the
 * app, and has the app plan ahead after either and whenever its manifest lets the phone wake it.
 */
abstract class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val app = context.applicationContext as AlarmApp
        finishLater {
            when (intent.action) {
                app.alarms.style.show -> show(app, intent)
                app.alarms.style.button -> press(app, context, intent)
            }
            app.planAhead().join()
        }
    }

    private suspend fun show(
        app: AlarmApp,
        alarm: Intent,
    ) {
        val isOver = alarm.until?.let { Clock.System.now() >= it } == true
        if (!isOver && withContext(Dispatchers.Main) { app.mayShow() }) {
            app.alarms.show(alarm, app.channelName(), app.buttonLabel())
        }
    }

    private suspend fun press(
        app: AlarmApp,
        context: Context,
        alarm: Intent,
    ) {
        alarm.getBundleExtra(PhoneAlarms.EXTRA_BUTTON)?.let { values ->
            withContext(Dispatchers.Main) { app.onButton(values.keySet().associateWith(values::getString)) }
        }
        val id = alarm.getIntExtra(PhoneAlarms.EXTRA_ID, 0)
        context.getSystemService(NotificationManager::class.java).cancel(id)
    }
}

/** Does [work] off the main thread, and has the phone keep the app awake until it is done. Within `onReceive`. */
fun BroadcastReceiver.finishLater(work: suspend () -> Unit) {
    val broadcast = goAsync()
    receiving.launch {
        try {
            work()
        } finally {
            broadcast.finish()
        }
    }
}

private val receiving = CoroutineScope(SupervisorJob() + Dispatchers.Default)
