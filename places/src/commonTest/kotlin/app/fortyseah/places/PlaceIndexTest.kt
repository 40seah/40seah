package app.fortyseah.places

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlaceIndexTest {
    private val index = SamplePlaces.index()

    private fun labels(query: String) = index.search(query).map { it.place.label }

    @Test
    fun findsByTheStartOfTheName() {
        assertEquals(listOf("Brooklyn, NY"), labels("bro"))
        assertEquals(listOf("Borough Park, NY"), labels("Borough p"))
        assertEquals(listOf("Coeur d'Alene, ID"), labels("coeur d'al"))
        assertEquals(listOf("Wilkes-Barre, PA"), labels("wilkes barre"))
        assertEquals(listOf("Antwerpen, Belgium"), labels("antw"))
        assertEquals(emptyList(), labels("xyz"))
        assertEquals(emptyList(), labels("  "))
    }

    @Test
    fun findsByAccentedAsciiAndHebrewNames() {
        assertEquals(listOf("São Paulo, Brazil"), labels("sao paulo"))
        assertEquals(listOf("São Paulo, Brazil"), labels("São"))
        assertEquals(listOf("Jerusalem"), labels("ירוש"))
        assertEquals(listOf("Bnei Brak"), labels("בני ברק"))
        assertEquals(listOf("Antwerpen, Belgium"), labels("אנטוורפן"))
    }

    @Test
    fun largerPlacesComeFirstAndTheDetailTellsThemApart() {
        val springfields = index.search("springfield")
        assertEquals(
            listOf("Missouri", "Massachusetts", "Illinois"),
            springfields.map { it.detail!!.substringBefore(",") },
        )
        assertEquals("Missouri, United States", springfields.first().detail)
        assertEquals("America/Chicago", springfields.first().place.tzId)
    }

    @Test
    fun aStateOrCountryNarrowsTheResults() {
        assertEquals(listOf("Springfield, IL"), labels("Springfield, IL"))
        assertEquals(listOf("Springfield, MA"), labels("springfield massachusetts"))
        assertEquals(listOf("Springfield, MO"), labels("springfield mo"))
        assertEquals(listOf("Jerusalem"), labels("jerusalem, isr"))
        assertEquals(emptyList(), labels("Springfield, Canada"))
    }

    @Test
    fun exactNamesComeBeforeLongerOnes() {
        val extra =
            SamplePlaces.cities +
                CityRecord(
                    "Brooklyn Park",
                    "Brooklyn Park",
                    emptyList(),
                    45.09,
                    -93.35,
                    260,
                    "America/Chicago",
                    "US",
                    "MN",
                    80_000_000,
                )
        val idx = PlaceFile.read(PlaceFile.write("t", extra, emptyList(), SamplePlaces.countries, SamplePlaces.admin1))
        assertEquals(listOf("Brooklyn, NY", "Brooklyn Park, MN"), idx.search("brooklyn").map { it.place.label })
    }

    @Test
    fun findsUsZipCodesByPrefix() {
        val match = index.search("11219").single()
        assertEquals("Brooklyn, NY", match.place.label)
        assertEquals("ZIP 11219", match.detail)
        assertEquals("America/New_York", match.place.tzId)
        assertEquals(40.6325, match.place.latitude)
        assertEquals(listOf("ZIP 11219", "ZIP 11230"), index.search("112").map { it.detail })
        assertEquals(listOf("ZIP 08701"), index.search("087").map { it.detail })
        assertEquals(emptyList(), index.search("99999"))
    }

    @Test
    fun respectsTheLimit() {
        assertEquals(2, index.search("springfield", limit = 2).size)
        assertEquals(1, index.search("112", limit = 1).size)
        assertEquals(emptyList(), index.search("springfield", limit = 0))
    }

    @Test
    fun namesCoordinatesAfterTheNearestTown() {
        val place = assertNotNull(index.placeAt(40.6350, -73.9900))
        assertEquals("Borough Park, NY", place.label)
        assertEquals(40.6350, place.latitude)
        assertEquals(-73.9900, place.longitude)
        assertEquals("America/New_York", place.tzId)
    }

    @Test
    fun leavesTheLabelOutWhenTheNearestTownIsFar() {
        val atSea = assertNotNull(index.placeAt(36.0, -60.0))
        assertNull(atSea.label)
        assertNotNull(atSea.tzId)
    }

    @Test
    fun theHeightIsThatOfTheTownThePlaceIsNamedAfter() {
        assertEquals(786, index.heightAt(31.78, 35.2))
        assertEquals(-400, index.heightAt(31.2, 35.4))
        assertEquals(0, index.heightAt(69.65, 18.96))
        // Too far from any town to be named after it.
        assertNull(index.heightAt(36.0, -60.0))
    }

    @Test
    fun timeZoneComesFromTheNearestTown() {
        assertEquals("America/New_York", index.timeZoneAt(40.7, -74.0))
        assertEquals("America/Chicago", index.timeZoneAt(39.0, -90.0))
        assertEquals("Asia/Jerusalem", index.timeZoneAt(31.8, 35.0))
        assertEquals("Europe/Oslo", index.timeZoneAt(78.0, 15.0))
        assertEquals("Australia/Melbourne", index.timeZoneAt(-38.0, 145.0))
    }

    @Test
    fun nearestWorksAcrossTheDateLine() {
        // Apia is at -171.8, Suva at 178.4: a point at 179.9 east is nearer Suva, at -175 nearer Apia.
        assertEquals("Pacific/Fiji", index.timeZoneAt(-17.0, 179.9))
        assertEquals("Pacific/Apia", index.timeZoneAt(-14.0, -175.0))
    }

    @Test
    fun nearestMatchesABruteForceSearch() {
        val random = Random(42)
        val cities = SamplePlaces.cities
        repeat(3_000) {
            val lat = random.nextDouble(-90.0, 90.0)
            val lng = random.nextDouble(-180.0, 180.0)
            val expected = cities.indices.minBy { distanceKm(lat, lng, cities[it].latitude, cities[it].longitude) }
            val got = index.nearest(lat, lng)
            val dExpected = distanceKm(lat, lng, cities[expected].latitude, cities[expected].longitude)
            val dGot = distanceKm(lat, lng, cities[got].latitude, cities[got].longitude)
            assertTrue(
                dGot <= dExpected + 0.01,
                "at $lat,$lng got ${cities[got].name}, expected ${cities[expected].name}",
            )
        }
    }

    @Test
    fun anEmptyListAnswersNothing() {
        val empty = PlaceFile.read(PlaceFile.write("empty", emptyList(), emptyList(), emptyMap(), emptyMap()))
        assertEquals(-1, empty.nearest(1.0, 2.0))
        assertNull(empty.timeZoneAt(1.0, 2.0))
        assertNull(empty.placeAt(1.0, 2.0))
        assertEquals(emptyList(), empty.search("a"))
    }

    @Test
    fun anUnknownTimeZoneIsSkipped() {
        val odd =
            SamplePlaces.cities.first().copy(
                name = "Nowhere",
                asciiName = "Nowhere",
                tzId = "Mars/Olympus_Mons",
                latitude = 0.0,
                longitude = 0.0,
            )
        val idx =
            PlaceFile.read(
                PlaceFile.write("t", listOf(odd), emptyList(), SamplePlaces.countries, SamplePlaces.admin1),
            )
        assertNull(idx.timeZoneAt(0.0, 0.0))
        assertNull(idx.placeAt(0.0, 0.0))
        assertEquals(emptyList(), idx.search("nowhere"))
    }
}
