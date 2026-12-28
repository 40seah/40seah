package app.fortyseah.zmanim.android

import androidx.activity.ComponentActivity
import app.fortyseah.design.phone.AndroidDisplay
import app.fortyseah.design.phone.AndroidLanguage
import app.fortyseah.design.phone.PhoneDisplay
import app.fortyseah.design.phone.PhoneLanguage
import app.fortyseah.luach.ui.LuachModel
import app.fortyseah.luach.ui.LuachPhone
import app.fortyseah.shell.AndroidApp
import app.fortyseah.shell.PhoneApp
import app.fortyseah.zmanim.ui.place.AndroidLocator
import app.fortyseah.zmanim.ui.place.PhoneLocator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

/** What the Android phone supplies to the shared screens, while [activity] is open. */
class AndroidPhone private constructor(
    activity: ComponentActivity,
    model: LuachModel,
    private val scope: CoroutineScope,
    private val locator: AndroidLocator = AndroidLocator(activity, model.locations, scope),
) : LuachPhone,
    PhoneLocator by locator,
    PhoneDisplay by AndroidDisplay(activity),
    PhoneLanguage by AndroidLanguage(activity),
    PhoneApp by AndroidApp(activity) {
    constructor(
        activity: ComponentActivity,
        model: LuachModel,
    ) : this(activity, model, CoroutineScope(SupervisorJob() + Dispatchers.Main))

    override fun onReturn() = locator.refresh()

    fun close() = scope.cancel()
}
