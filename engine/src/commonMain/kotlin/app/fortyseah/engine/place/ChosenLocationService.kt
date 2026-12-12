package app.fortyseah.engine.place

/** Which service names places and answers searches. A per-phone setting; never synced. */
enum class PlaceLookup(
    val key: String,
) {
    /** The offline city list. The default: nothing leaves the phone. */
    OFFLINE("offline"),

    /** The phone's own service, Google on Android or Apple on iPhone, which sends the query to them. Opt-in. */
    PHONE("phone"),
    ;

    companion object {
        /** The settings key for this choice. */
        const val SETTING_KEY: String = "place-lookup"

        fun of(key: String?): PlaceLookup = entries.firstOrNull { it.key == key } ?: OFFLINE
    }
}

/**
 * The location service the app uses: names and searches through the user's [choice], time zones always from
 * the offline list (Google's and Apple's geocoders give no time zone). When the phone's service has no answer,
 * for example with no network, the offline list answers instead.
 */
class ChosenLocationService(
    private val choice: PlaceLookup,
    private val offline: LocationService?,
    private val phone: LocationService?,
) : LocationService {
    private val first: LocationService? get() = if (choice == PlaceLookup.PHONE && phone != null) phone else offline
    private val second: LocationService? get() = if (first === phone) offline else null

    override suspend fun placeAt(
        latitude: Double,
        longitude: Double,
    ): Place? = first?.placeAt(latitude, longitude) ?: second?.placeAt(latitude, longitude)

    override suspend fun search(
        query: String,
        limit: Int,
    ): List<PlaceMatch> =
        first?.search(query, limit)?.takeIf { it.isNotEmpty() } ?: second?.search(query, limit).orEmpty()

    override suspend fun timeZoneAt(
        latitude: Double,
        longitude: Double,
    ): String? = offline?.timeZoneAt(latitude, longitude) ?: phone?.timeZoneAt(latitude, longitude)
}
