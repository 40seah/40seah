package app.fortyseah.android

import android.Manifest
import android.annotation.SuppressLint
import android.app.LocaleManager
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.LocaleList
import android.view.accessibility.AccessibilityManager
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import app.fortyseah.engine.place.ChosenLocationService
import app.fortyseah.engine.place.LocationService
import app.fortyseah.engine.place.OfflineLocationService
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.place.PlaceLookup
import app.fortyseah.engine.place.currentPlace
import app.fortyseah.location.DirectoryFileStore
import app.fortyseah.location.GoogleLocationService
import app.fortyseah.location.HttpsDownloader
import app.fortyseah.location.PlaceListRejected
import app.fortyseah.location.PlaceListStore
import app.fortyseah.location.PlaceLists
import app.fortyseah.ui.PlaceListResult
import app.fortyseah.ui.Platform
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.IOException

/**
 * Android's part of the shared screens: the accessibility timeout, the phone's position at city accuracy (coarse
 * location, only while the app is open), the offline city list and the opt-in Google lookup, and the app's
 * language. Positions are named from the offline city list when it is on the phone; nothing is sent anywhere
 * unless the user downloads the list or picks Google lookup.
 */
class AndroidPlatform(
    private val activity: ComponentActivity,
    private val onPlace: (Place) -> Unit,
) : Platform {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val locations = activity.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val accessibility = activity.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
    private val placeList =
        PlaceListStore(PlaceLists.CURRENT, DirectoryFileStore.forPlaceList(activity), HttpsDownloader())

    private val permission: ActivityResultLauncher<String> =
        activity.registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) refreshLocation()
        }

    override fun accessibilityTimeout(millis: Long): Long =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            accessibility
                .getRecommendedTimeoutMillis(
                    millis.toInt(),
                    AccessibilityManager.FLAG_CONTENT_CONTROLS or AccessibilityManager.FLAG_CONTENT_TEXT,
                ).toLong()
        } else {
            millis
        }

    private val notifications: ActivityResultLauncher<String> =
        activity.registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) (activity.application as FortySeahApplication).rebuildReminders()
        }

    override val notificationsAllowed: Boolean
        get() =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                activity.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED

    override fun requestNotifications() {
        if (!notificationsAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override val canRequestLocation: Boolean get() = true

    override fun requestLocation() {
        if (hasPermission()) refreshLocation() else permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
    }

    override suspend fun locationService(lookup: PlaceLookup): LocationService? {
        val offline = offline()
        val phone = if (lookup == PlaceLookup.PHONE && offline != null) google(offline) else null
        return if (offline == null) null else ChosenLocationService(lookup, offline, phone)
    }

    /** Google gives no time zone, so its lookup works only on top of the city list. */
    override val phoneLookupName: String? get() = if (Geocoder.isPresent()) "Google" else null

    override suspend fun hasPlaceList(): Boolean = offline() != null

    override suspend fun downloadPlaceList(): PlaceListResult =
        try {
            names = OfflineLocationService(placeList.download())
            PlaceListResult.DONE
        } catch (e: CancellationException) {
            throw e
        } catch (_: PlaceListRejected) {
            PlaceListResult.REJECTED
        } catch (_: IOException) {
            PlaceListResult.NO_CONNECTION
        } catch (_: RuntimeException) {
            PlaceListResult.FAILED
        }

    /** Android 13 and later keep a language per app; earlier versions follow the phone. */
    override val canChooseLanguage: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    override val language: String?
        get() {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
            val locales = activity.getSystemService(LocaleManager::class.java).applicationLocales
            if (locales.isEmpty) return null
            return when (locales[0].language) {
                "iw", "he" -> "he"
                "ji", "yi" -> "yi"
                else -> "en"
            }
        }

    override fun chooseLanguage(tag: String?) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val manager = activity.getSystemService(LocaleManager::class.java)
        manager.applicationLocales =
            if (tag == null) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
    }

    /** Called when the app comes to the front: updates the place if location was already allowed. */
    fun onStart() {
        if (hasPermission()) refreshLocation()
    }

    fun close() = scope.cancel()

    private fun hasPermission(): Boolean =
        activity.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission") // Checked by hasPermission() before every call.
    private fun refreshLocation() {
        if (!hasPermission()) return
        val provider = bestProvider() ?: return
        locations.getLastKnownLocation(provider)?.let { publish(it) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            locations.getCurrentLocation(provider, CancellationSignal(), activity.mainExecutor) { fix ->
                fix?.let { publish(it) }
            }
        }
    }

    /** City accuracy is enough: zmanim move about a minute for every 15 to 20 km east or west. */
    private fun bestProvider(): String? {
        val preferred =
            buildList {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
                add(LocationManager.NETWORK_PROVIDER)
                add(LocationManager.GPS_PROVIDER)
                add(LocationManager.PASSIVE_PROVIDER)
            }
        val enabled = locations.getProviders(true)
        return preferred.firstOrNull { it in enabled }
    }

    private fun publish(fix: Location) {
        scope.launch {
            onPlace(currentPlace(fix.latitude, fix.longitude, offline()))
        }
    }

    /** The offline city list, if it is on the phone. This never downloads anything itself. */
    private suspend fun offline(): LocationService? =
        names ?: placeList.load()?.let { OfflineLocationService(it) }?.also { names = it }

    private fun google(offline: LocationService): LocationService? =
        if (Geocoder.isPresent()) GoogleLocationService(activity, offline) else null

    private companion object {
        /** The city list, loaded once per process: it is about 11 MB to read and check. */
        @Volatile
        var names: LocationService? = null
    }
}
