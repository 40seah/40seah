package app.fortyseah.zmanim.android

import android.app.Application
import app.fortyseah.design.phone.AndroidDisplay
import app.fortyseah.luach.ui.LuachModel
import app.fortyseah.luach.ui.text.alertChannelName
import app.fortyseah.luach.ui.text.alertNotifications
import app.fortyseah.shell.AlarmApp
import app.fortyseah.shell.PhoneAlarms
import app.fortyseah.shell.PhoneNotification
import app.fortyseah.store.Store
import app.fortyseah.store.openDriver
import app.fortyseah.zmanim.android.widget.HomeWidgets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Locale

/** Holds the database and the screens' model for the app's whole life; the model's phone is the open activity's. */
class ZmanimApplication :
    Application(),
    AlarmApp {
    val model: LuachModel by lazy { LuachModel(Store(openDriver(this)), onSaved = ::planAhead) }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override val alarms by lazy { PhoneAlarms(this, ALERTS) }

    internal val widgets by lazy { HomeWidgets(this) }

    override suspend fun channelName(): String = alertChannelName()

    /** What the phone should hold now. Called on the main thread. */
    internal suspend fun notifications(): List<PhoneNotification> =
        alertNotifications(model, Locale.getDefault().language, AndroidDisplay(this).uses24HourClock)

    /** The last time the app planned ahead. */
    internal var planning: Job? = null
        private set

    /** Sets his alerts again, then draws his widgets. One still at it gives way: whatever changed would be done twice. */
    @Synchronized
    override fun planAhead(): Job {
        planning?.cancel()
        return scope
            .launch {
                alarms.replace(::notifications)
                widgets.redraw()
            }.also { planning = it }
    }
}
