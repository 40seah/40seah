package app.fortyseah.engine.place

import kotlin.test.Test
import kotlin.test.assertEquals

class ChosenLocationServiceTest {
    private val offline = OfflineLocationService(SamplePlaces.index())

    /** Stands in for Google or Apple: names everything "Phone" and knows no time zone. */
    private class FakePhone(
        val online: Boolean,
    ) : LocationService {
        override suspend fun placeAt(
            latitude: Double,
            longitude: Double,
        ): Place? = if (online) Place(latitude, longitude, "UTC", label = "Phone") else null

        override suspend fun search(
            query: String,
            limit: Int,
        ): List<PlaceMatch> =
            if (online) listOf(PlaceMatch(Place(1.0, 2.0, "UTC", label = "Phone"), null)) else emptyList()

        override suspend fun timeZoneAt(
            latitude: Double,
            longitude: Double,
        ): String? = null
    }

    @Test
    fun offlineIsTheDefault() {
        assertEquals(PlaceLookup.OFFLINE, PlaceLookup.of(null))
        assertEquals(PlaceLookup.OFFLINE, PlaceLookup.of("something else"))
        assertEquals(PlaceLookup.PHONE, PlaceLookup.of("phone"))
        val service = ChosenLocationService(PlaceLookup.OFFLINE, offline, FakePhone(online = true))
        assertEquals("Brooklyn, NY", runNow { service.search("brooklyn") }.single().place.label)
    }

    @Test
    fun thePhonesServiceAnswersWhenChosenAndTheListOtherwise() {
        val online = ChosenLocationService(PlaceLookup.PHONE, offline, FakePhone(online = true))
        assertEquals("Phone", runNow { online.search("brooklyn") }.single().place.label)
        assertEquals("Phone", runNow { online.placeAt(40.65, -73.95) }?.label)

        val noNetwork = ChosenLocationService(PlaceLookup.PHONE, offline, FakePhone(online = false))
        assertEquals("Brooklyn, NY", runNow { noNetwork.search("brooklyn") }.single().place.label)
        assertEquals("Brooklyn, NY", runNow { noNetwork.placeAt(40.65, -73.95) }?.label)
    }

    @Test
    fun timeZonesAlwaysComeFromTheList() {
        val service = ChosenLocationService(PlaceLookup.PHONE, offline, FakePhone(online = true))
        assertEquals("America/New_York", runNow { service.timeZoneAt(40.65, -73.95) })
    }

    @Test
    fun currentPlaceFallsBackToThePhonesTimeZone() {
        val place = runNow { currentPlace(40.65, -73.95, null) }
        assertEquals(phoneTimeZoneId(), place.tzId)
        assertEquals(null, place.label)
        assertEquals(40.65, place.latitude)
        val named = runNow { currentPlace(40.65, -73.95, offline) }
        assertEquals("Brooklyn, NY", named.label)
    }
}
