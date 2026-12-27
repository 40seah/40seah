package app.fortyseah.zmanim.ui.place

import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Reads the city list that ships in the app, so a list built with older search keys or zones fails here. */
class BundledPlacesTest {
    @Test
    fun jerusalemIsOnIsraelsClockAndCommonSpellingsAreFound() =
        runBlocking {
            val places = BundledPlaces.service()
            // Ramot and Gilo, which GeoNames once put in the West Bank's zone (ADR 0033).
            for ((lat, lng) in listOf(31.815 to 35.195, 31.735 to 35.185)) {
                assertEquals("Asia/Jerusalem", places.timeZoneAt(lat, lng))
            }
            for (query in listOf("Beitar Illit", "Maale Adumim", "Boro Park", "Yerushalayim")) {
                assertTrue(places.search(query).isNotEmpty(), query)
            }
        }
}
