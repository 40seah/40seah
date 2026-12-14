package app.fortyseah.engine.place

import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine

/** A small city list in the real file format, for the place tests. Coordinates and names as in GeoNames. */
object SamplePlaces {
    private fun city(
        name: String,
        lat: Double,
        lng: Double,
        tz: String,
        country: String,
        admin1: String,
        population: Long,
        elevation: Int = 0,
        ascii: String = name,
        other: List<String> = emptyList(),
    ) = CityRecord(name, ascii, other, lat, lng, elevation, tz, country, admin1, population)

    val cities =
        listOf(
            city("Brooklyn", 40.6501, -73.94958, "America/New_York", "US", "NY", 2_736_074, 9),
            city("Borough Park", 40.63399, -73.99681, "America/New_York", "US", "NY", 154_210, 20),
            city("Lakewood", 40.09789, -74.21764, "America/New_York", "US", "NJ", 135_158, 20),
            city("Monsey", 41.11121, -74.06848, "America/New_York", "US", "NY", 26_525, 150),
            city("Springfield", 39.80172, -89.64371, "America/Chicago", "US", "IL", 114_394, 180),
            city("Springfield", 42.10148, -72.58981, "America/New_York", "US", "MA", 153_606, 21),
            city("Springfield", 37.21533, -93.29824, "America/Chicago", "US", "MO", 169_176, 396),
            city("Toronto", 43.70011, -79.4163, "America/Toronto", "CA", "08", 2_600_000, 175),
            city(
                "Jerusalem",
                31.76904,
                35.21633,
                "Asia/Jerusalem",
                "IL",
                "06",
                801_000,
                786,
                other = listOf("ירושלים"),
            ),
            city(
                "Bnei Brak",
                32.08074,
                34.8338,
                "Asia/Jerusalem",
                "IL",
                "05",
                204_639,
                34,
                other = listOf("בְּנֵי בְּרַק"),
            ),
            city(
                "Antwerpen",
                51.21989,
                4.40346,
                "Europe/Brussels",
                "BE",
                "VLG",
                459_805,
                10,
                other = listOf("אנטוורפן"),
            ),
            city(
                "São Paulo",
                -23.5475,
                -46.63611,
                "America/Sao_Paulo",
                "BR",
                "27",
                10_021_295,
                769,
                ascii = "Sao Paulo",
            ),
            city("Melbourne", -37.814, 144.96332, "Australia/Melbourne", "AU", "07", 4_917_750, 31),
            city("Coeur d'Alene", 47.67768, -116.78047, "America/Los_Angeles", "US", "ID", 54_628, 664),
            city("Wilkes-Barre", 41.24591, -75.88131, "America/New_York", "US", "PA", 40_569, 177),
            city("Tromsø", 69.6489, 18.95508, "Europe/Oslo", "NO", "54", 52_436, 0, ascii = "Tromso"),
            city("Apia", -13.83333, -171.76666, "Pacific/Apia", "WS", "11", 40_407, 2),
            city("Suva", -18.14161, 178.44149, "Pacific/Fiji", "FJ", "01", 77_366, 0),
            city("Dead Sea Town", 31.2, 35.4, "Asia/Jerusalem", "IL", "", 1_000, -400),
        )

    val zips =
        listOf(
            ZipRecord("11219", "Brooklyn", "US", "NY", 40.6325, -73.9963),
            ZipRecord("11230", "Brooklyn", "US", "NY", 40.6222, -73.9652),
            ZipRecord("08701", "Lakewood", "US", "NJ", 40.0821, -74.2097),
            ZipRecord("10952", "Monsey", "US", "NY", 41.1112, -74.0685),
        )

    val countries =
        mapOf(
            "US" to "United States",
            "CA" to "Canada",
            "IL" to "Israel",
            "BE" to "Belgium",
            "BR" to "Brazil",
            "AU" to "Australia",
            "NO" to "Norway",
            "WS" to "Samoa",
            "FJ" to "Fiji",
        )

    val admin1 =
        mapOf(
            ("US" to "NY") to "New York",
            ("US" to "NJ") to "New Jersey",
            ("US" to "IL") to "Illinois",
            ("US" to "MA") to "Massachusetts",
            ("US" to "MO") to "Missouri",
            ("US" to "ID") to "Idaho",
            ("US" to "PA") to "Pennsylvania",
            ("CA" to "08") to "Ontario",
            ("IL" to "06") to "Jerusalem District",
            ("IL" to "05") to "Tel Aviv",
        )

    fun bytes(): ByteArray = PlaceFile.write("Sample from GeoNames, CC BY 4.0", cities, zips, countries, admin1)

    fun index(): PlaceIndex = PlaceFile.read(bytes())
}

/** Runs a suspend function that never really suspends, as every lookup in these tests does. */
fun <T> runNow(block: suspend () -> T): T {
    var result: Result<T>? = null
    block.startCoroutine(Continuation(EmptyCoroutineContext) { result = it })
    return result!!.getOrThrow()
}
