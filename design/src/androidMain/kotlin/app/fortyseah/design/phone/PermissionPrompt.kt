package app.fortyseah.design.phone

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts

/**
 * A [permission] the phone's prompt asks for; after two refusals Android shows none, so [settings] opens. [wasAsked] and
 * [onAsking] read and keep whether it was asked for before.
 */
class PermissionPrompt(
    private val activity: ComponentActivity,
    private val permission: String,
    private val wasAsked: () -> Boolean,
    private val onAsking: () -> Unit,
    private val onAllowed: () -> Unit,
    private val settings: () -> Unit,
) {
    val allowed: Boolean get() = activity.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    /** Asked for before, with no rationale to offer now: a refusal may mean the prompt never showed. */
    private var mayBeOver = false

    private val launcher =
        activity.registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                onAllowed()
            } else if (mayBeOver && !offersRationale()) {
                settings()
            }
        }

    fun ask() {
        mayBeOver = wasAsked() && !offersRationale()
        onAsking()
        launcher.launch(permission)
    }

    /** True after one refusal; false before any, and once Android stops showing the prompt. */
    private fun offersRationale(): Boolean = activity.shouldShowRequestPermissionRationale(permission)
}

/** The app's page in the phone's Settings: its permissions, and whether Android may pause it. */
fun Context.appPage(): Intent =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))

/** Opens the first of [pages] this phone has. */
fun Context.openFirst(vararg pages: Intent) {
    for (page in pages) if (runCatching { startActivity(page) }.isSuccess) return
}
