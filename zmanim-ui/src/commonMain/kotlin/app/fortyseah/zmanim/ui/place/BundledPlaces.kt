package app.fortyseah.zmanim.ui.place

import app.fortyseah.places.LocationService
import app.fortyseah.places.OfflineLocationService
import app.fortyseah.places.PlaceFile
import app.fortyseah.zmanim.ui.res.Res
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** The city list that ships in the app (ADR 0033), read once per process and by one caller at a time. */
object BundledPlaces {
    private val lock = Mutex()
    private var loaded: LocationService? = null

    suspend fun service(): LocationService =
        lock.withLock {
            // Kept from inside the load, so a caller cancelled meanwhile does not throw it away.
            loaded ?: withContext(Dispatchers.Default) {
                OfflineLocationService(PlaceFile.read(Res.readBytes("files/places.bin"))).also { loaded = it }
            }
        }
}
