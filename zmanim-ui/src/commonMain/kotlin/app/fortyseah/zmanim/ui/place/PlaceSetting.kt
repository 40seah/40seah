package app.fortyseah.zmanim.ui.place

import app.fortyseah.store.PhoneSetting

/** What finding her place keeps on this phone. A released key never changes, or what she chose is lost. */
enum class PlaceSetting(
    override val key: String,
) : PhoneSetting {
    /** The phone has been asked for location once: Android stops showing its prompt after two refusals. */
    LOCATION_ASKED("location-asked"),

    /** The time zone the phone was in when she said she is still at her place. */
    STAYED_IN_ZONE("stayed-in-zone"),

    /** The place she chose. */
    HOME_PLACE("home-place"),

    /** The place the phone last found. */
    LAST_PLACE("last-place"),

    /** Which service names places and answers searches, as a `PlaceLookup`'s key. */
    PLACE_LOOKUP("place-lookup"),
}
