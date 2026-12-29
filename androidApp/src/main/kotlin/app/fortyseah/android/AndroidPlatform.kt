package app.fortyseah.android

import android.app.admin.DevicePolicyManager
import android.content.Intent
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.fortyseah.design.phone.AndroidDisplay
import app.fortyseah.design.phone.AndroidLanguage
import app.fortyseah.design.phone.PhoneDisplay
import app.fortyseah.design.phone.PhoneLanguage
import app.fortyseah.design.phone.openFirst
import app.fortyseah.shell.AndroidApp
import app.fortyseah.shell.AndroidReminders
import app.fortyseah.shell.PhoneApp
import app.fortyseah.shell.PhoneReminders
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
import kotlinx.coroutines.launch
import java.io.File

/** What the Android phone supplies to the shared screens, while [activity] is open. */
class AndroidPlatform(
    private val activity: ComponentActivity,
    private val model: AppModel,
    scope: CoroutineScope,
) : Platform,
    PhoneLocator by AndroidLocator(activity, model.locations, scope),
    PhoneDisplay by AndroidDisplay(activity),
    PhoneLanguage by AndroidLanguage(activity),
    PhoneFiles by AndroidFiles(activity, scope),
    PhoneLock by AndroidLock(activity),
    PhoneApp by AndroidApp(activity),
    PhoneReminders by AndroidReminders(
        activity,
        REMINDERS.channel,
        wasAsked = { model.flag(Flag.NOTIFICATIONS_ASKED) },
        onAsking = { model.setFlag(Flag.NOTIFICATIONS_ASKED, true) },
        onAllowed = { (activity.application as FortySeahApplication).planAhead() },
    ) {
    private val app get() = activity.application as FortySeahApplication

    init {
        // The city list that was downloaded before it shipped in the app (ADR 0033).
        scope.launch(Dispatchers.IO) { File(activity.noBackupFilesDir, "places").deleteRecursively() }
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
        activity.openFirst(Intent("com.android.settings.BACKUP_SETTINGS"), Intent(Settings.ACTION_SETTINGS))

    // Entries or settings may have changed: the reminders follow.
    override fun onLeave() {
        app.planAhead()
    }
}
