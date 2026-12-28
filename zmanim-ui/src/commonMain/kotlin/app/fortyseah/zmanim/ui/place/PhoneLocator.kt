package app.fortyseah.zmanim.ui.place

import app.fortyseah.places.LocationService
import kotlinx.datetime.TimeZone

/** What a phone does for finding her place; every member's default is a phone that does nothing. */
interface PhoneLocator {
    /** Whether [requestLocation] can do anything on this phone. */
    val canRequestLocation: Boolean get() = false

    /** Whether the phone lets the app read its location now. */
    val locationAllowed: Boolean get() = false

    /** Asks for the current location, with the phone's permission prompt if needed. The answer comes later. */
    fun requestLocation() {}

    /** The app came to the front, before its model catches up: the phone refreshes what it supplies. */
    fun onReturn() {}

    /** The time zone the phone's own clock is on now; null where it is not asked about. */
    val timeZone: TimeZone? get() = null

    /** The phone's own place lookup, which needs [offline] for time zones; null where there is none. */
    fun phoneLookup(offline: LocationService): LocationService? = null

    /** The phone's own place lookup, "Google" or "Apple", or null where there is none. A name, not translated. */
    val phoneLookupName: String? get() = null
}

/** Whether the phone could find her and is not [allowed] to; a screen that read that already passes it. */
fun PhoneLocator.locationOff(allowed: Boolean = locationAllowed): Boolean = canRequestLocation && !allowed
