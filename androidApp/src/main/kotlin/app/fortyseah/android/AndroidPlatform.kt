package app.fortyseah.android

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.KeyguardManager
import android.app.LocaleManager
import android.app.NotificationManager
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraManager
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.fortyseah.data.ExportFile
import app.fortyseah.data.readAtMost
import app.fortyseah.design.text.appLanguageOf
import app.fortyseah.places.LocationService
import app.fortyseah.store.openDriver
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.Platform
import app.fortyseah.ui.model.BackupRecord
import app.fortyseah.ui.model.Flag
import app.fortyseah.zmanim.ui.place.LocationFixes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import java.io.File
import java.io.IOException

/**
 * What the Android phone supplies to the shared screens. It sends a place only to Google, once the user picks Google
 * lookup. Location is coarse and only while the app is open.
 */
class AndroidPlatform(
    private val activity: ComponentActivity,
    private val model: AppModel,
) : Platform {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val locations = activity.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val accessibility = activity.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
    private val app get() = activity.application as FortySeahApplication
    private val fixes = LocationFixes(scope, model::ownPlace, model::foundPlace)

    init {
        // The city list that was downloaded before it shipped in the app (ADR 0033).
        scope.launch(Dispatchers.IO) { File(activity.noBackupFilesDir, "places").deleteRecursively() }
    }

    /** A [permission] the phone's prompt asks for; after two refusals Android shows none, so [settings] opens. */
    private inner class Prompt(
        private val permission: String,
        private val asked: Flag,
        private val onAllowed: () -> Unit,
        private val settings: () -> Unit,
    ) {
        val allowed: Boolean
            get() = activity.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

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
            mayBeOver = model.flag(asked) && !offersRationale()
            model.setFlag(asked, true)
            launcher.launch(permission)
        }

        /** True after one refusal; false before any, and once Android stops showing the prompt. */
        private fun offersRationale(): Boolean = activity.shouldShowRequestPermissionRationale(permission)
    }

    private val location =
        Prompt(Manifest.permission.ACCESS_COARSE_LOCATION, Flag.LOCATION_ASKED, ::refreshLocation, ::openAppPage)

    /** Null where notifications need no permission. */
    private val notifications =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Prompt(
                Manifest.permission.POST_NOTIFICATIONS,
                Flag.NOTIFICATIONS_ASKED,
                { app.planAhead() },
                ::openNotificationPage,
            )
        } else {
            null
        }

    /** The app's page in the phone's Settings: its permissions, and whether Android may pause it. */
    private val appPage =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", activity.packageName, null))

    private fun openAppPage() = activity.startActivity(appPage)

    /** Opens the first of [pages] this phone has. */
    private fun openFirst(vararg pages: Intent) {
        for (page in pages) if (runCatching { activity.startActivity(page) }.isSuccess) return
    }

    private fun openNotificationPage() =
        activity.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(
                Settings.EXTRA_APP_PACKAGE,
                activity.packageName,
            ),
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

    /** The app's notifications and its one channel are both on. */
    override val notificationsAllowed: Boolean
        get() {
            val manager = activity.getSystemService(NotificationManager::class.java)
            val channel = manager.getNotificationChannel(ReminderScheduler.CHANNEL)
            return manager.areNotificationsEnabled() && channel?.importance != NotificationManager.IMPORTANCE_NONE
        }

    /** The phone's page for them too where the permission is not what is missing. */
    override fun requestNotifications() {
        if (notifications?.allowed == false) notifications.ask() else openNotificationPage()
    }

    override val pausesWhenUnused: Boolean? get() = activity.pausesWhenUnused()

    override fun openPauseSetting() = openAppPage()

    override val hasNeverSleepingList: Boolean get() = isSamsung

    override fun openNeverSleepingList() = openFirst(neverSleepingList, appPage)

    override val canRequestLocation: Boolean get() = true

    override val locationAllowed: Boolean get() = location.allowed

    override val timeZone: TimeZone get() = TimeZoneContext.System.currentTimeZone()

    override val appVersion: String
        get() =
            activity.packageManager
                .getPackageInfo(activity.packageName, 0)
                .versionName
                .orEmpty()

    override val reduceMotion: Boolean
        get() = Settings.Global.getFloat(activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

    override val uses24HourClock: Boolean get() = activity.phoneUses24HourClock()

    override fun requestLocation() = if (location.allowed) refreshLocation() else location.ask()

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

    // Asked of the cameras themselves, as a phone may declare one that it does not have.
    override val canScan: Boolean
        get() =
            try {
                activity.getSystemService(CameraManager::class.java).cameraIdList.isNotEmpty() &&
                    !activity.getSystemService(DevicePolicyManager::class.java).getCameraDisabled(null)
            } catch (_: CameraAccessException) {
                false
            }

    @Composable
    override fun CodeCamera(
        onRead: (String) -> Unit,
        onFailed: (refused: Boolean) -> Unit,
        modifier: Modifier,
    ) = PhoneCamera(onRead, onFailed, modifier)

    override val memoryDriver = { openDriver(app, name = null) }

    override val backupName: String? get() = "Google"

    override fun setBackupOn(on: Boolean) = FortySeahBackupAgent.setOn(activity, on)

    override fun backupRecord(): BackupRecord? = FortySeahBackupAgent.record(activity)

    // BackupManager.requestBackup is a SystemApi, so only the phone's backup screen can back up now. The first action
    // is AOSP Settings' own for that screen, which hands on to Google's; it is not in the SDK.
    override fun openBackupSettings() =
        openFirst(Intent("com.android.settings.BACKUP_SETTINGS"), Intent(Settings.ACTION_SETTINGS))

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
    override fun onLeave() {
        app.planAhead()
    }

    fun close() = scope.cancel()

    @SuppressLint("MissingPermission") // Checked before every call.
    private fun refreshLocation() {
        if (!location.allowed) return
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
