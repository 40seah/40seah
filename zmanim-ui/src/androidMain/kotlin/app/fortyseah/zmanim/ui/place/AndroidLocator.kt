package app.fortyseah.zmanim.ui.place

import android.Manifest
import android.annotation.SuppressLint
import android.location.Geocoder
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.activity.ComponentActivity
import app.fortyseah.design.phone.PermissionPrompt
import app.fortyseah.design.phone.appPage
import app.fortyseah.places.LocationService
import kotlinx.coroutines.CoroutineScope
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import android.location.Location as Fix

/**
 * Finds the phone for [locations], coarsely and only while [activity] is open. It sends a place only to Google, once the
 * user picks Google lookup.
 */
class AndroidLocator(
    private val activity: ComponentActivity,
    private val locations: LocationKeeper,
    scope: CoroutineScope,
) : PhoneLocator {
    private val manager = activity.getSystemService(LocationManager::class.java)
    private val fixes = LocationFixes(scope, locations::place, locations::foundPlace)

    private val prompt =
        PermissionPrompt(
            activity,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            wasAsked = { locations.askedPhone },
            onAsking = { locations.askedPhone = true },
            onAllowed = ::refresh,
            settings = { activity.startActivity(activity.appPage()) },
        )

    override val canRequestLocation: Boolean get() = true

    override val locationAllowed: Boolean get() = prompt.allowed

    override fun requestLocation() = if (prompt.allowed) refresh() else prompt.ask()

    override val timeZone: TimeZone get() = TimeZoneContext.System.currentTimeZone()

    override fun phoneLookup(offline: LocationService): LocationService? =
        phoneLookupName?.let { GoogleLocationService(activity, offline) }

    /** Google gives no time zone, so its lookup works only on top of the city list. */
    override val phoneLookupName: String? get() = if (Geocoder.isPresent()) "Google" else null

    /** Updates the place if location was already allowed. */
    @SuppressLint("MissingPermission") // Checked before every call.
    fun refresh() {
        if (!prompt.allowed) return
        val provider = bestProvider() ?: return
        manager.getLastKnownLocation(provider)?.let(::publish)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            manager.getCurrentLocation(provider, CancellationSignal(), activity.mainExecutor) { fix ->
                fix?.let(::publish)
            }
        }
    }

    private fun publish(fix: Fix) = fixes.publish(fix.latitude, fix.longitude)

    /** City accuracy is enough: zmanim move about a minute for every 15 to 20 km east or west. */
    private fun bestProvider(): String? {
        val preferred =
            buildList {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
                add(LocationManager.NETWORK_PROVIDER)
                add(LocationManager.GPS_PROVIDER)
                add(LocationManager.PASSIVE_PROVIDER)
            }
        val enabled = manager.getProviders(true)
        return preferred.firstOrNull { it in enabled }
    }
}
