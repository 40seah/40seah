package app.fortyseah.engine.place

/** Place lookup from the offline city list: instant, works with no network, and sends nothing to anyone. */
class OfflineLocationService(
    private val index: PlaceIndex,
) : LocationService {
    override suspend fun placeAt(
        latitude: Double,
        longitude: Double,
    ): Place? = index.placeAt(latitude, longitude)

    override suspend fun search(
        query: String,
        limit: Int,
    ): List<PlaceMatch> = index.search(query, limit)

    override suspend fun timeZoneAt(
        latitude: Double,
        longitude: Double,
    ): String? = index.timeZoneAt(latitude, longitude)
}
