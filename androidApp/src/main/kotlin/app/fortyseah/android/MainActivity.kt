package app.fortyseah.android

import android.content.ComponentName
import android.content.Context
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
import app.fortyseah.ui.NoPlatform
import app.fortyseah.ui.model.Flag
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
        model.platform = platform

        secure(model.flag(Flag.APP_LOCK))
        // No password manager is offered the export passphrase, nor anything else typed here (ADR 0058).
        window.decorView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS

        setContent {
            val lockOn = model.rememberFlag(Flag.APP_LOCK)
            LaunchedEffect(lockOn) { secure(lockOn) }
            App(model)
        }
    }

    override fun onStart() {
        super.onStart()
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
        model.leaveApp()
        super.onStop()
    }

    override fun onDestroy() {
        if (model.platform === platform) model.platform = NoPlatform
        platform.close()
        super.onDestroy()
    }
}

/** Brings the app to the front as its icon does, with whatever was open over it, such as a file picker. */
internal fun Context.toFront(): Intent =
    Intent.makeMainActivity(ComponentName(this, MainActivity::class.java)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
