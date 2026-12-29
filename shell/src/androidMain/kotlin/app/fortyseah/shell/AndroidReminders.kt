package app.fortyseah.shell

import android.Manifest
import android.app.NotificationManager
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.ComponentActivity
import app.fortyseah.design.phone.PermissionPrompt
import app.fortyseah.design.phone.appPage
import app.fortyseah.design.phone.openFirst

/** What Android has to allow for an [AlarmApp]. [wasAsked] and [onAsking] read and keep whether it asked before. */
class AndroidReminders(
    private val activity: ComponentActivity,
    wasAsked: () -> Boolean,
    onAsking: () -> Unit,
) : PhoneReminders {
    private val app get() = activity.application as AlarmApp

    /** Null where notifications need no permission. */
    private val prompt =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            PermissionPrompt(
                activity,
                Manifest.permission.POST_NOTIFICATIONS,
                wasAsked,
                onAsking,
                onAllowed = { app.planAhead() },
                settings = ::openNotificationPage,
            )
        } else {
            null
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
            val importance = manager.getNotificationChannel(app.alarms.style.channel)?.importance
            return manager.areNotificationsEnabled() && importance != NotificationManager.IMPORTANCE_NONE
        }

    /** The phone's page for them too where the permission is not what is missing. */
    override fun requestNotifications() {
        if (prompt?.allowed == false) prompt.ask() else openNotificationPage()
    }

    override val pausesWhenUnused: Boolean? get() = activity.pausesWhenUnused()

    override fun openPauseSetting() = activity.startActivity(activity.appPage())

    override val hasNeverSleepingList: Boolean get() = isSamsung

    override fun openNeverSleepingList() = activity.openFirst(neverSleepingList, activity.appPage())
}
