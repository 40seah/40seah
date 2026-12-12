package app.fortyseah.location

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import app.fortyseah.engine.place.LocationService
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.place.PlaceMatch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Opt-in place lookup through Android's Geocoder, which sends the typed text or the coordinates to Google.
 * Used only when the user picks "Use Google" on the place lookup card. Google gives no time zone, so the time
 * zone and elevation come from [offline], the city list; a result with no time zone there is left out.
 */
class GoogleLocationService(
    context: Context,
    private val offline: LocationService,
) : LocationService {
    private val geocoder = Geocoder(context.applicationContext, Locale.getDefault())

    override suspend fun placeAt(
        latitude: Double,
        longitude: Double,
    ): Place? {
        val address = addresses { max -> fromLocation(latitude, longitude, max) }.firstOrNull() ?: return null
        val base = offline.placeAt(latitude, longitude) ?: return null
        return base.copy(label = labelOf(address) ?: base.label)
    }

    override suspend fun search(
        query: String,
        limit: Int,
    ): List<PlaceMatch> {
        if (query.isBlank() || limit <= 0) return emptyList()
        return addresses { max -> fromName(query.trim(), max) }
            .take(limit)
            .mapNotNull { address ->
                if (!address.hasLatitude() || !address.hasLongitude()) return@mapNotNull null
                val base = offline.placeAt(address.latitude, address.longitude) ?: return@mapNotNull null
                PlaceMatch(base.copy(label = labelOf(address) ?: base.label), detailOf(address))
            }
    }

    override suspend fun timeZoneAt(
        latitude: Double,
        longitude: Double,
    ): String? = offline.timeZoneAt(latitude, longitude)

    private suspend fun addresses(lookup: suspend (Int) -> List<Address>): List<Address> =
        if (Geocoder.isPresent()) lookup(MAX_RESULTS) else emptyList()

    // The blocking calls are deprecated from Android 13, where the listener versions are used instead.
    @Suppress("DEPRECATION")
    private suspend fun fromName(
        name: String,
        max: Int,
    ): List<Address> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { continuation ->
                geocoder.getFromLocationName(name, max, listener { continuation.resume(it) })
            }
        } else {
            blocking { geocoder.getFromLocationName(name, max) }
        }

    @Suppress("DEPRECATION")
    private suspend fun fromLocation(
        latitude: Double,
        longitude: Double,
        max: Int,
    ): List<Address> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { continuation ->
                geocoder.getFromLocation(latitude, longitude, max, listener { continuation.resume(it) })
            }
        } else {
            blocking { geocoder.getFromLocation(latitude, longitude, max) }
        }

    private fun listener(done: (List<Address>) -> Unit) =
        object : Geocoder.GeocodeListener {
            override fun onGeocode(addresses: MutableList<Address>) = done(addresses)

            override fun onError(errorMessage: String?) = done(emptyList())
        }

    /** Android before 13 only has a blocking call, which also fails with no network. */
    private suspend fun blocking(call: () -> List<Address>?): List<Address> =
        withContext(Dispatchers.IO) {
            try {
                call().orEmpty()
            } catch (_: IOException) {
                emptyList()
            } catch (_: IllegalArgumentException) {
                emptyList()
            }
        }

    private fun labelOf(address: Address): String? {
        val name = address.locality ?: address.subAdminArea ?: address.featureName ?: return null
        val northAmerica = address.countryCode == "US" || address.countryCode == "CA"
        val region = if (northAmerica) address.adminArea else address.countryName
        return listOfNotNull(name, region).joinToString(", ")
    }

    private fun detailOf(address: Address): String? =
        listOfNotNull(address.adminArea, address.countryName).joinToString(", ").ifEmpty { null }

    private companion object {
        const val MAX_RESULTS = 10
    }
}
