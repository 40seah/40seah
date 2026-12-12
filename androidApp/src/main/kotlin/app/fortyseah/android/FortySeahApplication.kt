package app.fortyseah.android

import android.app.Application
import app.fortyseah.data.LocalStore
import app.fortyseah.data.openDriver
import app.fortyseah.engine.place.LocationService
import app.fortyseah.engine.place.PlaceLookup
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.PlaceListResult
import app.fortyseah.ui.Platform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Holds the database and the screens' model for the app's whole life, so turning the phone keeps an entry that is
 * counting down. The platform belongs to the current activity and is swapped when the activity is recreated.
 */
class FortySeahApplication : Application() {
    val store: LocalStore by lazy { LocalStore(openDriver(this)) }

    /** The current activity's platform; the model reaches it through [CurrentPlatform]. */
    var platform: Platform? = null

    private var model: AppModel? = null

    fun model(create: (Platform) -> AppModel): AppModel = model ?: create(CurrentPlatform()).also { model = it }

    /** The model when no screen is open, for rebuilding reminders in the background. */
    fun backgroundModel(): AppModel = model { AppModel(store, it) }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Rebuilds the reminder schedule without waiting for it. */
    fun rebuildReminders() {
        scope.launch { ReminderScheduler.rebuild(this@FortySeahApplication, backgroundModel()) }
    }

    private inner class CurrentPlatform : Platform {
        override fun accessibilityTimeout(millis: Long): Long = platform?.accessibilityTimeout(millis) ?: millis

        override fun requestLocation() {
            platform?.requestLocation()
        }

        override val canRequestLocation: Boolean get() = platform?.canRequestLocation ?: false

        override suspend fun locationService(lookup: PlaceLookup): LocationService? = platform?.locationService(lookup)

        override val phoneLookupName: String? get() = platform?.phoneLookupName

        override suspend fun hasPlaceList(): Boolean = platform?.hasPlaceList() ?: false

        override suspend fun downloadPlaceList(): PlaceListResult =
            platform?.downloadPlaceList() ?: PlaceListResult.FAILED

        override val canChooseLanguage: Boolean get() = platform?.canChooseLanguage ?: false

        override val language: String? get() = platform?.language

        override fun chooseLanguage(tag: String?) {
            platform?.chooseLanguage(tag)
        }

        override val notificationsAllowed: Boolean get() = platform?.notificationsAllowed ?: true

        override fun requestNotifications() {
            platform?.requestNotifications()
        }
    }
}
