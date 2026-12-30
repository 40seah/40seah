package app.fortyseah.android

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import app.fortyseah.ui.PhoneIcon
import app.fortyseah.ui.model.HomeIcon

/** The app's icon on Android: each is an alias of the one activity in the manifest, and the one that is on shows. */
class AndroidIcon(
    private val activity: Activity,
) : PhoneIcon {
    override val homeIcon: HomeIcon get() = activity.homeIcon

    override val closesForIcon: Boolean get() = true

    override fun changeIcon(to: HomeIcon) {
        // The new one first, so the phone never finds the app without an icon.
        (listOf(to) + (HomeIcon.entries - to)).forEach { icon ->
            activity.packageManager.setComponentEnabledSetting(
                activity.alias(icon),
                if (icon == to) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                } else {
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                },
                PackageManager.DONT_KILL_APP,
            )
        }
        // Android closes an app opened from an icon that is gone, sooner or later: at once, it is as she was told.
        activity.finishAndRemoveTask()
    }
}

/** The icon the app has now: the manifest's until another is turned on. */
internal val Context.homeIcon: HomeIcon
    get() =
        HomeIcon.entries.firstOrNull {
            packageManager.getComponentEnabledSetting(alias(it)) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } ?: HomeIcon.RING

private fun Context.alias(icon: HomeIcon) =
    // The ring has the name of the icon before there was a choice, so an update leaves it in its place at home.
    ComponentName(this, "app.fortyseah.android." + if (icon == HomeIcon.RING) "MainActivity" else icon.phoneName)

/** This icon on a reminder, which Android draws in one color. */
internal val HomeIcon.onReminders: Int
    get() =
        when (this) {
            HomeIcon.RING -> R.drawable.ic_stat_ring
            HomeIcon.CALENDAR -> R.drawable.ic_stat_calendar
            HomeIcon.NOTEBOOK -> R.drawable.ic_stat_notebook
            HomeIcon.PAGE -> R.drawable.ic_stat_page
            HomeIcon.CHECK -> R.drawable.ic_stat_check
            HomeIcon.DISC -> R.drawable.ic_stat_disc
            HomeIcon.LETTERS -> R.drawable.ic_stat_reminder
        }
