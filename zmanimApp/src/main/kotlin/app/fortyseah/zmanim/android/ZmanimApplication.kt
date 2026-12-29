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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.time.Instant

/** Holds the database and the screens' model for the app's whole life; the model's phone is the open activity's. */
class ZmanimApplication :
    Application(),
    AlarmApp {
    val model: LuachModel by lazy { LuachModel(Store(openDriver(this)), onSaved = ::planAhead) }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override val alarms by lazy { PhoneAlarms(this, ALERTS) }

    override fun mayShow(until: Instant): Boolean = model.mayShow(until)

    override suspend fun channelName(): String = alertChannelName()

    /** What the phone should hold now. Called on the main thread. */
    internal suspend fun notifications(): List<PhoneNotification> =
        alertNotifications(model, Locale.getDefault().language, AndroidDisplay(this).uses24HourClock)

    private var planning: Job? = null

    /** Sets his alerts again. One still at it gives way: whatever changed since would be set twice. */
    @Synchronized
    override fun planAhead(): Job {
        planning?.cancel()
        return scope.launch { alarms.replace(::notifications) }.also { planning = it }
    }
}
