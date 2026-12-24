package app.fortyseah.android

import android.content.Context
import android.content.Intent
import android.os.Build
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.Flag
import app.fortyseah.ui.model.BackupReminders

// What a phone may do to an app left unopened, asked both by the app on screen and by the reminders behind it.

/** Whether Android may pause this app when it goes unused, which stops its alarms; null before Android 12. */
fun Context.pausesWhenUnused(): Boolean? =
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) null else !packageManager.isAutoRevokeWhitelisted

/** Samsung also puts apps to sleep on its own, but for those on a list no app can read. */
val isSamsung: Boolean get() = Build.MANUFACTURER.equals("samsung", ignoreCase = true)

/** Samsung's list of apps that never sleep: an action of its own, which its own pages name but the SDK does not. */
val neverSleepingList: Intent get() =
    Intent("com.samsung.android.sm.ACTION_OPEN_CHECKABLE_LISTACTIVITY")
        .setPackage("com.samsung.android.lool")
        .putExtra("activity_type", 2)

/** Why this phone may stop the reminders. */
fun Context.backupsNeeded(model: AppModel): Set<BackupReminders> =
    setOfNotNull(
        BackupReminders.SAMSUNG.takeIf { isSamsung && !model.flag(Flag.NEVER_SLEEPING) },
        BackupReminders.PAUSED.takeIf { pausesWhenUnused() == true },
    )
