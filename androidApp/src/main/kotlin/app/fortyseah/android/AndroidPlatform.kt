package app.fortyseah.android

import android.Manifest
import android.app.NotificationManager
import android.app.admin.DevicePolicyManager
import android.content.Intent
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraManager
import android.os.Build
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.fortyseah.design.phone.AndroidDisplay
import app.fortyseah.design.phone.AndroidLanguage
import app.fortyseah.design.phone.PermissionPrompt
import app.fortyseah.design.phone.PhoneDisplay
import app.fortyseah.design.phone.PhoneLanguage
import app.fortyseah.design.phone.appPage
import app.fortyseah.store.openDriver
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.PhoneFiles
import app.fortyseah.ui.PhoneLock
import app.fortyseah.ui.Platform
import app.fortyseah.ui.model.BackupRecord
import app.fortyseah.ui.model.Flag
import app.fortyseah.zmanim.ui.place.AndroidLocator
import app.fortyseah.zmanim.ui.place.PhoneLocator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.File

/** What the Android phone supplies to the shared screens, while [activity] is open. */
class AndroidPlatform private constructor(
    private val activity: ComponentActivity,
    private val model: AppModel,
    private val scope: CoroutineScope,
    private val locator: AndroidLocator = AndroidLocator(activity, model.locations, scope),
) : Platform,
    PhoneLocator by locator,
    PhoneDisplay by AndroidDisplay(activity),
    PhoneLanguage by AndroidLanguage(activity),
    PhoneFiles by AndroidFiles(activity, scope),
    PhoneLock by AndroidLock(activity) {
    constructor(
        activity: ComponentActivity,
        model: AppModel,
    ) : this(activity, model, CoroutineScope(SupervisorJob() + Dispatchers.Main))

    private val app get() = activity.application as FortySeahApplication

    init {
        // The city list that was downloaded before it shipped in the app (ADR 0033).
        scope.launch(Dispatchers.IO) { File(activity.noBackupFilesDir, "places").deleteRecursively() }
    }

    /** Null where notifications need no permission. */
    private val notifications =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            PermissionPrompt(
                activity,
                Manifest.permission.POST_NOTIFICATIONS,
                wasAsked = { model.flag(Flag.NOTIFICATIONS_ASKED) },
                onAsking = { model.setFlag(Flag.NOTIFICATIONS_ASKED, true) },
                onAllowed = { app.planAhead() },
                settings = ::openNotificationPage,
            )
        } else {
            null
        }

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

    override fun openPauseSetting() = activity.startActivity(activity.appPage())

    override val hasNeverSleepingList: Boolean get() = isSamsung

    override fun openNeverSleepingList() = openFirst(neverSleepingList, activity.appPage())

    override val appVersion: String
        get() =
            activity.packageManager
                .getPackageInfo(activity.packageName, 0)
                .versionName
                .orEmpty()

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

    override fun onReturn() = locator.refresh()

    // Entries or settings may have changed: the reminders follow.
    override fun onLeave() {
        app.planAhead()
    }

    fun close() = scope.cancel()
}
