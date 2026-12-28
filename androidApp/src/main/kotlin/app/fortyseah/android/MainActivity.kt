package app.fortyseah.android

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import app.fortyseah.shell.AppActivity
import app.fortyseah.ui.App
import app.fortyseah.ui.NoPlatform
import app.fortyseah.ui.model.Flag
import app.fortyseah.ui.rememberFlag
import kotlinx.coroutines.CoroutineScope

class MainActivity : AppActivity<AndroidPlatform>() {
    override val model get() = (application as FortySeahApplication).model

    override fun givePhone(scope: CoroutineScope) = AndroidPlatform(this, model, scope).also { model.platform = it }

    override fun takeBack(phone: AndroidPlatform) {
        if (model.platform === phone) model.platform = NoPlatform
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        secure(model.flag(Flag.APP_LOCK))
        // No password manager is offered the export passphrase, nor anything else typed here (ADR 0058).
        window.decorView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
    }

    @Composable
    override fun Screens() {
        val lockOn = model.rememberFlag(Flag.APP_LOCK)
        LaunchedEffect(lockOn) { secure(lockOn) }
        App(model)
    }

    /** With app lock on, the app is blank in the list of recent apps and in screenshots. */
    private fun secure(on: Boolean) {
        if (on) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}

/** Brings the app to the front as its icon does, with whatever was open over it, such as a file picker. */
internal fun Context.toFront(): Intent =
    Intent.makeMainActivity(ComponentName(this, MainActivity::class.java)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
