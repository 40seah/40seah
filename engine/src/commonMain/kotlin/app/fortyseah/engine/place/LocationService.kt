package app.fortyseah.engine.place

import kotlinx.datetime.TimeZone

/**
 * Looks up places. The one interface every place lookup goes through, so the screens never know whether the
 * answer came from the offline city list or from Google or Apple.
 *
 * Coordinates stay the source of truth: a lookup only adds a label, a time zone and an elevation to them.
 */
interface LocationService {
    /**
     * Coordinates to a place: the same coordinates with a label, time zone and elevation, or null when this
     * service cannot name them (no city list yet, no network for an online service).
     */
    suspend fun placeAt(
        latitude: Double,
        longitude: Double,
    ): Place?

    /** A typed name or US ZIP code to places, best first, for suggestions as the user types. */
    suspend fun search(
        query: String,
        limit: Int = DEFAULT_LIMIT,
    ): List<PlaceMatch>

    /** Coordinates to an IANA time zone ID, or null when this service cannot tell. */
    suspend fun timeZoneAt(
        latitude: Double,
        longitude: Double,
    ): String?

    companion object {
        const val DEFAULT_LIMIT: Int = 10
    }
}

/** One search suggestion: the place to use and a line that tells same-named places apart. */
data class PlaceMatch(
    val place: Place,
    /** For example "New York, United States" or "ZIP 11219". Display only. */
    val detail: String?,
)

/**
 * The place for the phone's current position. Uses [service] for the label, time zone and elevation, and falls
 * back to the coordinates with the phone's own time zone, which the spec allows for current-location entries.
 * The label is then left empty, to be filled in when a lookup succeeds.
 */
suspend fun currentPlace(
    latitude: Double,
    longitude: Double,
    service: LocationService?,
): Place =
    service?.placeAt(latitude, longitude)
        ?: Place(latitude, longitude, service?.timeZoneAt(latitude, longitude) ?: phoneTimeZoneId())

/**
 * Whether a fix at [latitude], [longitude] still counts as [known], the place last named: it has a label and lies
 * within [SAME_PLACE_KM]. Then the phone keeps [known], and neither reads the city list to name the fix nor works
 * the screens out again; zmanim move by seconds over that distance.
 */
fun stillAt(
    known: Place?,
    latitude: Double,
    longitude: Double,
): Boolean = known?.label != null && distanceKm(known.latitude, known.longitude, latitude, longitude) < SAME_PLACE_KM

/** About 12 seconds of zmanim east or west, and inside the scatter of a coarse fix. */
const val SAME_PLACE_KM: Double = 3.0

/** The phone's time zone ID, or UTC if the phone reports something that is not a region zone. */
fun phoneTimeZoneId(): String {
    val id = TimeZone.currentSystemDefault().id
    return if (Place.isValidTimeZoneId(id)) id else "UTC"
}
