package app.fortyseah.android

import android.app.Application
import app.fortyseah.data.LocalStore
import app.fortyseah.data.openDriver
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.Platform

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

    private inner class CurrentPlatform : Platform {
        override fun accessibilityTimeout(millis: Long): Long = platform?.accessibilityTimeout(millis) ?: millis

        override fun requestLocation() {
            platform?.requestLocation()
        }

        override val canRequestLocation: Boolean get() = platform?.canRequestLocation ?: false
    }
}
