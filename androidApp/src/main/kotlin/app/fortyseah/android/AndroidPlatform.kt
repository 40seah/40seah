package app.fortyseah.android

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.KeyguardManager
import android.app.LocaleManager
import android.content.Context
import android.content.Intent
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
import app.fortyseah.data.ExportFile
import app.fortyseah.engine.place.LocationService
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.Flag
import app.fortyseah.ui.Platform
import app.fortyseah.ui.model.BackupRecord
import app.fortyseah.ui.place.LocationFixes
import app.fortyseah.ui.text.appLanguageOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import java.io.File
import java.io.IOException

/**
 * Nothing leaves the phone unless the user picks Google lookup. Location is coarse and only while the app is open.
 */
class AndroidPlatform(
    private val activity: ComponentActivity,
    private val model: AppModel,
) : Platform {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val locations = activity.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val accessibility = activity.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
    private val app get() = activity.application as FortySeahApplication
    private val fixes = LocationFixes(scope, model::place, model::foundPlace)

    init {
        // The city list that was downloaded before it shipped in the app (ADR 0033).
        scope.launch(Dispatchers.IO) { File(activity.noBackupFilesDir, "places").deleteRecursively() }
    }

    private val permission: ActivityResultLauncher<String> =
        activity.registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                refreshLocation()
            } else if (promptMayBeOver && !offersRationale()) {
                openAppPage()
            }
        }

    /** Location was asked for before, with no rationale to offer now: a refusal may mean the prompt never showed. */
    private var promptMayBeOver = false

    /** True after one refusal; false before any, and once Android stops showing the prompt. */
    private fun offersRationale(): Boolean =
        activity.shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION)

    /** The app's page in the phone's Settings, where location can still be allowed. */
    private fun openAppPage() =
        activity.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", activity.packageName, null)),
        )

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
            if (granted) app.rebuildReminders()
        }

    override val notificationsAllowed: Boolean
        get() =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                granted(Manifest.permission.POST_NOTIFICATIONS)

    override fun requestNotifications() {
        if (notificationsAllowed == false && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override val canRequestLocation: Boolean get() = true

    override val locationAllowed: Boolean get() = hasPermission()

    override val timeZone: TimeZone get() = TimeZone.currentSystemDefault()

    override val appVersion: String
        get() =
            activity.packageManager
                .getPackageInfo(activity.packageName, 0)
                .versionName
                .orEmpty()

    override val reduceMotion: Boolean
        get() = Settings.Global.getFloat(activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

    override val uses24HourClock: Boolean get() = activity.phoneUses24HourClock()

    /** The phone's prompt; after two refusals Android shows none, and the app's page in Settings opens instead. */
    override fun requestLocation() {
        if (hasPermission()) return refreshLocation()
        promptMayBeOver = model.flag(Flag.LOCATION_ASKED) && !offersRationale()
        model.setFlag(Flag.LOCATION_ASKED, true)
        permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
    }

    override fun phoneLookup(offline: LocationService): LocationService? =
        phoneLookupName?.let { GoogleLocationService(activity, offline) }

    /** Google gives no time zone, so its lookup works only on top of the city list. */
    override val phoneLookupName: String? get() = if (Geocoder.isPresent()) "Google" else null

    /** Android 13 and later keep a language per app; earlier versions follow the phone. */
    @get:ChecksSdkIntAtLeast(api = Build.VERSION_CODES.TIRAMISU)
    override val canChooseLanguage: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    override val language: String?
        get() {
            if (!canChooseLanguage) return null
            val locales = activity.localeManager().applicationLocales
            if (locales.isEmpty) return null
            return appLanguageOf(locales[0].language)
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
            finishPick(uri, done, null) {
                activity.contentResolver.openInputStream(it)?.use { input -> input.readAtMost(ExportFile.MAX_BYTES) }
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

    // BackupManager.requestBackup is a SystemApi, so only the phone's backup screen can back up now. The first action
    // is AOSP Settings' own for that screen, which hands on to Google's; it is not in the SDK.
    override fun openBackupSettings() {
        listOf("com.android.settings.BACKUP_SETTINGS", Settings.ACTION_SETTINGS).any {
            runCatching { activity.startActivity(Intent(it)) }.isSuccess
        }
    }

    private val keyguard = activity.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager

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

    /** Updates the place if location was already allowed. */
    override fun onReturn() = refreshLocation()

    // Entries or settings may have changed: the reminders follow.
    override fun onLeave() = app.rebuildReminders()

    fun close() = scope.cancel()

    private fun hasPermission(): Boolean = granted(Manifest.permission.ACCESS_COARSE_LOCATION)

    private fun granted(permission: String): Boolean =
        activity.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission") // Checked by hasPermission() before every call.
    private fun refreshLocation() {
        if (!hasPermission()) return
        val provider = bestProvider() ?: return
        locations.getLastKnownLocation(provider)?.let(::publish)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            locations.getCurrentLocation(provider, CancellationSignal(), activity.mainExecutor) { fix ->
                fix?.let(::publish)
            }
        }
    }

    private fun publish(fix: Location) = fixes.publish(fix.latitude, fix.longitude)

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
}

/**
 * Asks the phone's own languages: Android answers by the language in use, and puts Yiddish on the 24 hour clock
 * whatever the phone shows.
 */
fun Context.phoneUses24HourClock(): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return DateFormat.is24HourFormat(this)
    val phone = Configuration(resources.configuration)
    phone.setLocales(localeManager().systemLocales)
    return DateFormat.is24HourFormat(createConfigurationContext(phone))
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun Context.localeManager(): LocaleManager = getSystemService(LocaleManager::class.java)
