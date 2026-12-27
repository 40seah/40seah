package app.fortyseah.android

import android.app.Activity
import android.app.KeyguardManager
import android.content.Intent
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import app.fortyseah.ui.PhoneLock

/** Android's fingerprint, face or screen lock. */
class AndroidLock(
    private val activity: ComponentActivity,
) : PhoneLock {
    private val keyguard = activity.getSystemService(KeyguardManager::class.java)

    override val canLock: Boolean get() = keyguard.isDeviceSecure

    private var confirmResult: ((Boolean) -> Unit)? = null

    // Up to Android 9 the screen lock's own page; from Android 10 the fingerprint or face prompt with the screen lock.
    private val confirm: ActivityResultLauncher<Intent> =
        activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result: ActivityResult ->
            confirmResult?.invoke(result.resultCode == Activity.RESULT_OK)
            confirmResult = null
        }

    override fun authenticate(onResult: (Boolean) -> Unit) {
        if (!keyguard.isDeviceSecure) {
            onResult(false)
            return
        }
        // The prompt shows only the app's launcher name: nothing says what the app is for.
        val title = activity.getString(R.string.app_name)
        // Android 8 and 9: the screen lock's own page.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            @Suppress("DEPRECATION")
            val intent = keyguard.createConfirmDeviceCredentialIntent(title, null)
            if (intent == null) {
                onResult(true)
                return
            }
            confirmResult = onResult
            confirm.launch(intent)
            return
        }
        val builder = BiometricPrompt.Builder(activity).setTitle(title)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL,
            )
        } else {
            @Suppress("DEPRECATION")
            builder.setDeviceCredentialAllowed(true)
        }
        builder.build().authenticate(
            CancellationSignal(),
            activity.mainExecutor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) = onResult(true)

                override fun onAuthenticationError(
                    errorCode: Int,
                    errString: CharSequence?,
                ) = onResult(false)
            },
        )
    }
}
