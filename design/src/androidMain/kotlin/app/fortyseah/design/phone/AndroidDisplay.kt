package app.fortyseah.design.phone

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import android.view.accessibility.AccessibilityManager

/** What Android says of how its screens look. [context] need not be a screen's, so a notification can ask too. */
class AndroidDisplay(
    private val context: Context,
) : PhoneDisplay {
    override val reduceMotion: Boolean
        get() = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

    /**
     * Asks the phone's own languages: Android answers by the language in use, and puts Yiddish on the 24 hour clock
     * whatever the phone shows.
     */
    override val uses24HourClock: Boolean
        get() {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return DateFormat.is24HourFormat(context)
            val phone = Configuration(context.resources.configuration)
            phone.setLocales(context.localeManager().systemLocales)
            return DateFormat.is24HourFormat(context.createConfigurationContext(phone))
        }

    override fun accessibilityTimeout(millis: Long): Long =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            context
                .getSystemService(AccessibilityManager::class.java)
                .getRecommendedTimeoutMillis(
                    millis.toInt(),
                    AccessibilityManager.FLAG_CONTENT_CONTROLS or AccessibilityManager.FLAG_CONTENT_TEXT,
                ).toLong()
        } else {
            millis
        }
}
