package app.fortyseah.ui.place

import app.fortyseah.engine.place.LocationService
import app.fortyseah.engine.place.OfflineLocationService
import app.fortyseah.engine.place.PlaceFile
import app.fortyseah.engine.place.PlaceIndex
import app.fortyseah.zmanim.ui.res.Res
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** The city list that ships in the app (ADR 0033), read once per process and by one caller at a time. */
object BundledPlaces {
    private val lock = Mutex()
    private var loaded: PlaceIndex? = null

    suspend fun index(): PlaceIndex =
        lock.withLock {
            // Kept from inside the load, so a caller cancelled meanwhile does not throw it away.
            loaded ?: withContext(Dispatchers.Default) {
                PlaceFile.read(Res.readBytes("files/places.bin")).also { loaded = it }
            }
        }

    suspend fun service(): LocationService = OfflineLocationService(index())
}
