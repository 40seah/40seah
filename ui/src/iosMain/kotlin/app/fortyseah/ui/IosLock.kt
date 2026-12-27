package app.fortyseah.ui

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import platform.LocalAuthentication.LAContext
import platform.LocalAuthentication.LAPolicyDeviceOwnerAuthentication

/** Face ID, Touch ID or the phone's passcode. */
@OptIn(ExperimentalForeignApi::class)
internal class IosLock(
    private val scope: CoroutineScope,
) : PhoneLock {
    override val canLock: Boolean get() = LAContext().canEvaluatePolicy(LAPolicyDeviceOwnerAuthentication, null)

    override fun authenticate(onResult: (Boolean) -> Unit) {
        // The prompt shows only the app's name on the home screen: nothing says what the app is for.
        val name = infoString("CFBundleDisplayName").ifEmpty { infoString("CFBundleName") }
        LAContext().evaluatePolicy(LAPolicyDeviceOwnerAuthentication, name) { ok, _ ->
            scope.launch { onResult(ok) }
        }
    }
}
