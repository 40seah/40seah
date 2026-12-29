package app.fortyseah.shell

import android.content.Context
import android.content.Intent
import android.os.Build

// What a phone may do to an app left unopened, asked both by the app on screen and by the alarms behind it.

/** Whether Android may pause this app when it goes unused, which stops its alarms; null before Android 12. */
fun Context.pausesWhenUnused(): Boolean? =
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) null else !packageManager.isAutoRevokeWhitelisted

/** Samsung also puts apps to sleep on its own, but for those on a list no app can read. */
val isSamsung: Boolean get() = Build.MANUFACTURER.equals("samsung", ignoreCase = true)

/** Samsung's list of apps that never sleep: an action of its own, which its own pages name but the SDK does not. */
internal val neverSleepingList: Intent get() =
    Intent("com.samsung.android.sm.ACTION_OPEN_CHECKABLE_LISTACTIVITY")
        .setPackage("com.samsung.android.lool")
        .putExtra("activity_type", 2)
