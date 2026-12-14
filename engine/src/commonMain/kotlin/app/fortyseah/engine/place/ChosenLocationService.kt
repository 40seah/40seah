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
        const val SETTING_KEY: String = "place-lookup"

        fun of(key: String?): PlaceLookup = entries.firstOrNull { it.key == key } ?: OFFLINE
    }
}

/**
 * Names and searches through [choice], but time zones always come from the offline list (Google's and Apple's
 * geocoders give none), which also answers when the phone's service cannot.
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
