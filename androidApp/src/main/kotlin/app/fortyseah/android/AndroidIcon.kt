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
        activity.turnOn(to)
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

/** Turns [icon] on, and then the rest off, so the phone never finds the app without one. */
internal fun Context.turnOn(icon: HomeIcon) =
    (listOf(icon) + (HomeIcon.entries - icon)).forEach {
        packageManager.setComponentEnabledSetting(
            alias(it),
            if (it == icon) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            },
            PackageManager.DONT_KILL_APP,
        )
    }

private fun Context.alias(icon: HomeIcon) = ComponentName(this, "app.fortyseah.android.${icon.onAndroid}")

/** This icon on a reminder: its own drawing, which Android colors, with less of a launcher icon's empty room around it. */
internal val HomeIcon.onReminders: Int
    get() =
        when (this) {
            HomeIcon.RING -> R.drawable.ic_stat_ring
            HomeIcon.CALENDAR -> R.drawable.ic_stat_calendar
            HomeIcon.NOTEBOOK -> R.drawable.ic_stat_notebook
            HomeIcon.PAGE -> R.drawable.ic_stat_page
            HomeIcon.CHECK -> R.drawable.ic_stat_check
            HomeIcon.DISC -> R.drawable.ic_stat_disc
            HomeIcon.LETTERS -> R.drawable.ic_stat_letters
        }
