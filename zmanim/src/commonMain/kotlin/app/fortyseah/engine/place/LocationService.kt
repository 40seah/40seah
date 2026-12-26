package app.fortyseah.engine.place

import kotlinx.datetime.TimeZoneContext

/** Every place lookup goes through this, offline or Google or Apple. Coordinates stay the source of truth. */
interface LocationService {
    /**
     * Coordinates to a place: the same coordinates with a label and time zone, or null when this
     * service cannot name them (far from any listed town, or no network for an online service).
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

/** Falls back to the bare coordinates and the phone's time zone, which the spec allows; the label fills in later. */
suspend fun currentPlace(
    latitude: Double,
    longitude: Double,
    service: LocationService,
): Place =
    service.placeAt(latitude, longitude)
        ?: Place(latitude, longitude, service.timeZoneAt(latitude, longitude) ?: phoneTimeZoneId())

/**
 * Within [SAME_PLACE_KM] of a labelled [known] place, keep it rather than look the fix up again: zmanim move by
 * seconds over that distance.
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
    val id = TimeZoneContext.System.currentTimeZoneId()
    return if (Place.isValidTimeZoneId(id)) id else "UTC"
}
