package app.fortyseah.android

import android.app.Notification
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import app.fortyseah.ui.App
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.Card
import app.fortyseah.ui.CardKind
import app.fortyseah.ui.Flag
import app.fortyseah.ui.NoPlatform
import app.fortyseah.ui.rememberFlag

class MainActivity : ComponentActivity() {
    private val app get() = application as FortySeahApplication
    private lateinit var model: AppModel
    private lateinit var platform: AndroidPlatform

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        model = app.model
        platform = AndroidPlatform(this, model)
        if (savedInstanceState == null) follow(intent)

        secure(model.flag(Flag.APP_LOCK))
        // No password manager is offered the export passphrase, nor anything else typed here (ADR 0058).
        window.decorView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS

        setContent {
            val lockOn = model.rememberFlag(Flag.APP_LOCK)
            LaunchedEffect(lockOn) { secure(lockOn) }
            App(model)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        follow(intent)
    }

    /** The phone's own notification settings for the app link to the app's. */
    private fun follow(intent: Intent) {
        if (intent.hasCategory(Notification.INTENT_CATEGORY_NOTIFICATION_PREFERENCES)) {
            model.open(Card(CardKind.NOTIFICATIONS))
        }
    }

    override fun onStart() {
        super.onStart()
        // Here, not once: the phone may show the app twice, as from its settings.
        model.platform = platform
        model.returnToApp()
    }

    /** With app lock on, the app is blank in the list of recent apps and in screenshots. */
    private fun secure(on: Boolean) {
        if (on) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    /**
     * The app went to the background or the phone locked: an entry still counting down saves now, and the
     * reminder schedule is rebuilt.
     */
    override fun onStop() {
        // Another of these may have come to the front already.
        if (model.platform === platform) model.leaveApp()
        super.onStop()
    }

    override fun onDestroy() {
        if (model.platform === platform) model.platform = NoPlatform
        platform.close()
        super.onDestroy()
    }
}
