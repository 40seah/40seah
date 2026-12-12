package app.fortyseah.android

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.view.accessibility.AccessibilityManager
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import app.fortyseah.engine.place.LocationService
import app.fortyseah.engine.place.OfflineLocationService
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.place.currentPlace
import app.fortyseah.location.DirectoryFileStore
import app.fortyseah.location.HttpsDownloader
import app.fortyseah.location.PlaceListStore
import app.fortyseah.location.PlaceLists
import app.fortyseah.ui.Platform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Android's part of the shared screens: the accessibility timeout, and the phone's position at city accuracy
 * (coarse location, only while the app is open). Positions are named from the offline city list when it is on
 * the phone; nothing is sent anywhere.
 */
class AndroidPlatform(
    private val activity: ComponentActivity,
    private val onPlace: (Place) -> Unit,
) : Platform {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val locations = activity.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val accessibility = activity.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
    private var names: LocationService? = null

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

    override val canRequestLocation: Boolean get() = true

    override fun requestLocation() {
        if (hasPermission()) refreshLocation() else permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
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
            val service = names ?: loadNames()
            onPlace(currentPlace(fix.latitude, fix.longitude, service))
        }
    }

    /** The offline city list, if setup has downloaded it. This never downloads anything itself. */
    private suspend fun loadNames(): LocationService? {
        val store = PlaceListStore(PlaceLists.CURRENT, DirectoryFileStore.forPlaceList(activity), HttpsDownloader())
        return store.load()?.let { OfflineLocationService(it) }.also { names = it }
    }
}
