package app.fortyseah.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import app.fortyseah.ui.App
import app.fortyseah.ui.AppModel

class MainActivity : ComponentActivity() {
    private lateinit var model: AppModel
    private lateinit var platform: AndroidPlatform

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val app = application as FortySeahApplication
        model = app.model { AppModel(app.store, it) }
        platform = AndroidPlatform(this) { model.currentPlace = it }
        app.platform = platform

        // Back closes what is open over the tabs, one at a time: an entry (without saving, like its Cancel
        // button), a setting card, another city on the Zmanim tab, or a first-run step.
        val back =
            object : OnBackPressedCallback(false) {
                override fun handleOnBackPressed() = model.back()
            }
        onBackPressedDispatcher.addCallback(this, back)

        setContent {
            val overlay = model.hasOverlay
            LaunchedEffect(overlay) { back.isEnabled = overlay }
            App(model, platform)
        }
    }

    override fun onStart() {
        super.onStart()
        platform.onStart()
    }

    /**
     * The app went to the background or the phone locked: an entry still counting down saves now, and the
     * reminder schedule is rebuilt.
     */
    override fun onStop() {
        model.leaveApp()
        // Entries or settings may have changed: the reminders follow.
        (application as FortySeahApplication).rebuildReminders()
        super.onStop()
    }

    override fun onDestroy() {
        val app = application as FortySeahApplication
        if (app.platform === platform) app.platform = null
        platform.close()
        super.onDestroy()
    }
}
