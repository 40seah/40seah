package app.fortyseah.zmanim.android

import android.appwidget.AppWidgetManager
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.core.app.ShareCompat
import app.fortyseah.design.phone.AndroidDisplay
import app.fortyseah.design.phone.AndroidLanguage
import app.fortyseah.design.phone.PhoneDisplay
import app.fortyseah.design.phone.PhoneLanguage
import app.fortyseah.luach.ui.LuachModel
import app.fortyseah.luach.ui.LuachPhone
import app.fortyseah.shell.AndroidApp
import app.fortyseah.shell.AndroidReminders
import app.fortyseah.shell.PhoneApp
import app.fortyseah.shell.PhoneReminders
import app.fortyseah.zmanim.android.widget.HomeWidgets
import app.fortyseah.zmanim.ui.place.AndroidLocator
import app.fortyseah.zmanim.ui.place.PhoneLocator
import kotlinx.coroutines.CoroutineScope

/** What the Android phone supplies to the shared screens, while [activity] is open. */
class AndroidPhone(
    activity: ComponentActivity,
    model: LuachModel,
    scope: CoroutineScope,
) : LuachPhone,
    PhoneLocator by AndroidLocator(activity, model.locations, scope),
    PhoneDisplay by AndroidDisplay(activity),
    PhoneLanguage by AndroidLanguage(activity),
    PhoneApp by AndroidApp(activity),
    PhoneReminders by AndroidReminders(
        activity,
        wasAsked = { model.notificationsAsked },
        onAsking = { model.notificationsAsked = true },
    ) {
    override val share: (String) -> Unit = { text ->
        ShareCompat
            .IntentBuilder(activity)
            .setType("text/plain")
            .setText(text)
            .startChooser()
    }

    override val compass by lazy { AndroidCompass.of(activity) }

    override val widgetPictures by lazy {
        // A phone without a home screen has no manager.
        val listed =
            activity
                .getSystemService(AppWidgetManager::class.java)
                ?.getInstalledProvidersForPackage(activity.packageName, null)
                .orEmpty()
                .associateBy { it.provider.className }
        HomeWidgets.WIDGETS.mapNotNull { listed[it.javaClass.name]?.previewImage }.map { id ->
            @Composable { painterResource(id) }
        }
    }
}
