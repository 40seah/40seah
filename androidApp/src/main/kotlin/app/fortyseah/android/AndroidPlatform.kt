package app.fortyseah.android

import android.Manifest
import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.app.LocaleManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import android.os.LocaleList
import android.provider.Settings
import android.text.format.DateFormat
import android.view.accessibility.AccessibilityManager
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.annotation.RequiresApi
import app.fortyseah.engine.place.ChosenLocationService
import app.fortyseah.engine.place.LocationService
import app.fortyseah.engine.place.OfflineLocationService
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.place.PlaceLookup
import app.fortyseah.engine.place.currentPlace
import app.fortyseah.engine.place.stillAt
import app.fortyseah.location.DirectoryFileStore
import app.fortyseah.location.DownloadRefused
import app.fortyseah.location.GoogleLocationService
import app.fortyseah.location.HttpsDownloader
import app.fortyseah.location.PlaceListRejected
import app.fortyseah.location.PlaceListStore
import app.fortyseah.location.PlaceLists
import app.fortyseah.location.readAtMost
import app.fortyseah.ui.PlaceListResult
import app.fortyseah.ui.Platform
import app.fortyseah.ui.model.BackupRecord
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.security.MessageDigest

/**
 * Android's part of the shared screens: the accessibility timeout, the phone's position at city accuracy (coarse
 * location, only while the app is open), the offline city list and the opt-in Google lookup, and the app's
 * language. Positions are named from the offline city list when it is on the phone; nothing is sent anywhere
 * unless the user downloads the list or picks Google lookup.
 */
class AndroidPlatform(
    private val activity: ComponentActivity,
    /** The place the phone was last at, if any. */
    private val known: () -> Place?,
    private val onPlace: (Place) -> Unit,
) : Platform {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val locations = activity.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val accessibility = activity.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
    private val placeList =
        PlaceListStore(PlaceLists.CURRENT, DirectoryFileStore.forPlaceList(activity), HttpsDownloader()) {
            MessageDigest.getInstance("SHA-256").digest(it)
        }

    private val permission: ActivityResultLauncher<String> =
        activity.registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) refreshLocation()
        }

    override fun accessibilityTimeout(millis: Long): Long =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            accessibility
                .getRecommendedTimeoutMillis(
                    millis.toInt(),
                    AccessibilityManager.FLAG_CONTENT_CONTROLS or AccessibilityManager.FLAG_CONTENT_TEXT,
                ).toLong()
        } else {
            millis
        }

    private val notifications: ActivityResultLauncher<String> =
        activity.registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) (activity.application as FortySeahApplication).rebuildReminders()
        }

    override val notificationsAllowed: Boolean
        get() =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                granted(Manifest.permission.POST_NOTIFICATIONS)

    override fun requestNotifications() {
        if (!notificationsAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override val canRequestLocation: Boolean get() = true

    override val appVersion: String
        get() =
            activity.packageManager
                .getPackageInfo(activity.packageName, 0)
                .versionName
                .orEmpty()

    override val reduceMotion: Boolean
        get() = Settings.Global.getFloat(activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

    override val uses24HourClock: Boolean get() = activity.phoneUses24HourClock()

    override fun requestLocation() {
        if (hasPermission()) refreshLocation() else permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
    }

    override suspend fun locationService(lookup: PlaceLookup): LocationService? {
        val offline = offline()
        val phone = if (lookup == PlaceLookup.PHONE && offline != null) google(offline) else null
        return if (offline == null) null else ChosenLocationService(lookup, offline, phone)
    }

    /** Google gives no time zone, so its lookup works only on top of the city list. */
    override val phoneLookupName: String? get() = if (Geocoder.isPresent()) "Google" else null

    override suspend fun hasPlaceList(): Boolean = offline() != null

    override suspend fun downloadPlaceList(): PlaceListResult =
        try {
            names = OfflineLocationService(placeList.download())
            PlaceListResult.DONE
        } catch (e: CancellationException) {
            throw e
        } catch (_: PlaceListRejected) {
            PlaceListResult.REJECTED
        } catch (_: DownloadRefused) {
            PlaceListResult.FAILED
        } catch (_: IOException) {
            PlaceListResult.NO_CONNECTION
        } catch (_: RuntimeException) {
            PlaceListResult.FAILED
        }

    /** Android 13 and later keep a language per app; earlier versions follow the phone. */
    @get:ChecksSdkIntAtLeast(api = Build.VERSION_CODES.TIRAMISU)
    override val canChooseLanguage: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    override val language: String?
        get() {
            if (!canChooseLanguage) return null
            val locales = activity.localeManager().applicationLocales
            if (locales.isEmpty) return null
            return when (locales[0].language) {
                "iw", "he" -> "he"
                "ji", "yi" -> "yi"
                else -> "en"
            }
        }

    override fun chooseLanguage(tag: String?) {
        if (!canChooseLanguage) return
        activity.localeManager().applicationLocales =
            if (tag == null) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
    }

    override val canPickFiles: Boolean get() = true

    private var saving: Pair<ByteArray, (Boolean) -> Unit>? = null
    private var opening: ((ByteArray?) -> Unit)? = null

    // The phone's own file picker: the app never sees any folder but the one file the user picks.
    private val create: ActivityResultLauncher<String> =
        activity.registerForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
            val (bytes, done) = saving ?: return@registerForActivityResult
            saving = null
            finishPick(uri, done, false) {
                activity.contentResolver.openOutputStream(it, "wt")?.use { out -> out.write(bytes) } != null
            }
        }

    private val open: ActivityResultLauncher<Array<String>> =
        activity.registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            val done = opening ?: return@registerForActivityResult
            opening = null
            // An export is far smaller than the limit; anything bigger is not one.
            finishPick(uri, done, null) {
                activity.contentResolver.openInputStream(it)?.use { input -> input.readAtMost(MAX_IMPORT) }
            }
        }

    /**
     * Ends a file pick: [fallback] when nothing was picked or the file could not be read or written, otherwise what
     * [io] gives, worked out off the main thread.
     */
    private fun <T> finishPick(
        uri: Uri?,
        done: (T) -> Unit,
        fallback: T,
        io: (Uri) -> T,
    ) {
        if (uri == null) return done(fallback)
        scope.launch {
            val result =
                withContext(Dispatchers.IO) {
                    try {
                        io(uri)
                    } catch (_: IOException) {
                        fallback
                    } catch (_: SecurityException) {
                        fallback
                    }
                }
            done(result)
        }
    }

    override fun saveFile(
        name: String,
        bytes: ByteArray,
        onDone: (Boolean) -> Unit,
    ) {
        saving = bytes to onDone
        create.launch(name)
    }

    override fun openFile(onOpened: (ByteArray?) -> Unit) {
        opening = onOpened
        open.launch(arrayOf("*/*"))
    }

    override val backupName: String? get() = "Google"

    override fun setBackupOn(on: Boolean) = FortySeahBackupAgent.setOn(activity, on)

    override fun backupRecord(): BackupRecord? = FortySeahBackupAgent.record(activity)

    private val keyguard = activity.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager

    override val canLock: Boolean get() = keyguard.isDeviceSecure

    private var confirmResult: ((Boolean) -> Unit)? = null

    // Up to Android 9 the screen lock's own page; from Android 10 the fingerprint or face prompt with the screen lock.
    private val confirm: ActivityResultLauncher<android.content.Intent> =
        activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result: ActivityResult ->
            confirmResult?.invoke(result.resultCode == android.app.Activity.RESULT_OK)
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

    /** Called when the app comes to the front: updates the place if location was already allowed. */
    fun onStart() = refreshLocation()

    fun close() = scope.cancel()

    private fun hasPermission(): Boolean = granted(Manifest.permission.ACCESS_COARSE_LOCATION)

    private fun granted(permission: String): Boolean =
        activity.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission") // Checked by hasPermission() before every call.
    private fun refreshLocation() {
        if (!hasPermission()) return
        val provider = bestProvider() ?: return
        locations.getLastKnownLocation(provider)?.let { publish(it) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            locations.getCurrentLocation(provider, CancellationSignal(), activity.mainExecutor) { fix ->
                fix?.let { publish(it) }
            }
        }
    }

    /** City accuracy is enough: zmanim move about a minute for every 15 to 20 km east or west. */
    private fun bestProvider(): String? {
        val preferred =
            buildList {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
                add(LocationManager.NETWORK_PROVIDER)
                add(LocationManager.GPS_PROVIDER)
                add(LocationManager.PASSIVE_PROVIDER)
            }
        val enabled = locations.getProviders(true)
        return preferred.firstOrNull { it in enabled }
    }

    private fun publish(fix: Location) {
        // Most opens are where the app was last opened: keep that place, and leave the 11 MB city list unread.
        if (stillAt(known(), fix.latitude, fix.longitude)) return
        scope.launch {
            onPlace(currentPlace(fix.latitude, fix.longitude, offline()))
        }
    }

    /** The offline city list, if it is on the phone. This never downloads anything itself. */
    private suspend fun offline(): LocationService? =
        names ?: placeList.load()?.let { OfflineLocationService(it) }?.also { names = it }

    private fun google(offline: LocationService): LocationService? =
        phoneLookupName?.let { GoogleLocationService(activity, offline) }

    private companion object {
        const val MAX_IMPORT = 50L * 1024 * 1024

        /** The city list, loaded once per process: it is about 11 MB to read and check. */
        @Volatile
        var names: LocationService? = null
    }
}

/**
 * Whether the phone itself shows the 24 hour clock. Where the user has not picked a clock, Android answers by the
 * language in use, and a language picked for this app alone must not decide it: Android has Yiddish on the 24 hour
 * clock, whatever the phone shows. So the phone's own languages are asked.
 */
fun Context.phoneUses24HourClock(): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return DateFormat.is24HourFormat(this)
    val phone = Configuration(resources.configuration)
    phone.setLocales(localeManager().systemLocales)
    return DateFormat.is24HourFormat(createConfigurationContext(phone))
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun Context.localeManager(): LocaleManager = getSystemService(LocaleManager::class.java)
