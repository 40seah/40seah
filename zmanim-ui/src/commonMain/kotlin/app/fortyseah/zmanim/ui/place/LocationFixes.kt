package app.fortyseah.zmanim.ui.place

import app.fortyseah.places.Place
import app.fortyseah.places.currentPlace
import app.fortyseah.places.stillAt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Turns the phone's location fixes into places through the city list in the app. A newer fix cancels the lookup of
 * an older one, so an older place never lands last.
 */
class LocationFixes(
    private val scope: CoroutineScope,
    private val known: () -> Place?,
    private val onPlace: (Place) -> Unit,
) {
    private var lookup: Job? = null

    fun publish(
        latitude: Double,
        longitude: Double,
    ) {
        lookup?.cancel()
        // Most opens are where the app was last opened: report that place, and leave the 11 MB city list unread.
        val last = known()
        if (last != null && stillAt(last, latitude, longitude)) return onPlace(last)
        lookup = scope.launch { onPlace(currentPlace(latitude, longitude, BundledPlaces.service())) }
    }
}
