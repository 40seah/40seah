package app.fortyseah.zmanim.ui.place

import app.fortyseah.places.currentPlace
import app.fortyseah.places.stillAt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext

/** What every phone that finds her for [locations] does alike. Its fixes become places through the app's city list. */
abstract class FindingLocator(
    private val scope: CoroutineScope,
    private val locations: LocationKeeper,
) : PhoneLocator {
    override val canRequestLocation: Boolean get() = true

    // Read anew each time, so a zone changed while the app runs is seen.
    override val timeZone: TimeZone get() = TimeZoneContext.System.currentTimeZone()

    final override fun requestLocation() = if (locationAllowed) find() else ask()

    /** Updates the place if location was already allowed. An app calls it when it comes to the front. */
    fun refresh() {
        if (locationAllowed) find()
    }

    /** Has the phone look for her now, and [publish] what it finds. Only called while location is allowed. */
    protected abstract fun find()

    /** Asks for the permission: the phone's prompt, or its settings once it no longer prompts. */
    protected abstract fun ask()

    private var lookup: Job? = null

    /** The phone found her here. A newer fix cancels the lookup of an older one, so an older place never lands last. */
    fun publish(
        latitude: Double,
        longitude: Double,
    ) {
        lookup?.cancel()
        // Most opens are where the app was last opened: report that place, and leave the 11 MB city list unread.
        val last = locations.place
        if (last != null && stillAt(last, latitude, longitude)) return locations.foundPlace(last)
        lookup = scope.launch { locations.foundPlace(currentPlace(latitude, longitude, BundledPlaces.service())) }
    }
}
