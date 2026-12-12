package app.fortyseah.tools.placelist

import app.fortyseah.engine.place.PlaceFile
import kotlin.test.Test
import kotlin.test.assertEquals

class GeoNamesTest {
    // Rows in GeoNames' own layout (shortened alternate names), as found in cities1000.txt.
    private val cities =
        listOf(
            "5110302\tBrooklyn\tBrooklyn\tBrooklyn,Bruklin,ברוקלין\t40.6501\t-73.94958\tP\tPPLA2\tUS\t\tNY\t047" +
                "\t\t\t2736074\t\t9\tAmerica/New_York\t2023-01-01",
            "281184\tJerusalem\tJerusalem\tJerusalem,Yerushalayim,ירושלים,القدس\t31.76904\t35.21633\tP\tPPLC\tIL" +
                "\t\t06\t\t\t\t801000\t\t786\tAsia/Jerusalem\t2023-01-01",
            "1\tOld Town\tOld Town\t\t10.0\t10.0\tP\tPPLH\tXX\t\t00\t\t\t\t5000\t\t-9999\tEtc/UTC\t2023-01-01",
            "2\tSea Spot\tSea Spot\t\t31.2\t35.4\tP\tPPL\tIL\t\t00\t\t\t\t1000\t\t-9999\tAsia/Jerusalem\t2023-01-01",
        )

    @Test
    fun readsCitiesWithHebrewNamesLargestFirst() {
        val records = GeoNames.cities(cities.asSequence())
        assertEquals(listOf("Brooklyn", "Jerusalem", "Sea Spot"), records.map { it.name })
        assertEquals(listOf("ברוקלין"), records[0].otherNames)
        assertEquals(9, records[0].elevationMeters)
        assertEquals("NY", records[0].admin1Code)
        assertEquals("", records[2].admin1Code)
        assertEquals(0, records[2].elevationMeters)
    }

    @Test
    fun readsZipsCountriesAndDivisions() {
        val zips = GeoNames.zips(sequenceOf("US\t11219\tBrooklyn\tNew York\tNY\tKings\t047\t\t\t40.6325\t-73.9963\t4"))
        assertEquals("11219", zips.single().code)
        assertEquals("NY", zips.single().admin1Code)
        val countries =
            GeoNames.countries(
                sequenceOf("#ISO\tISO3\tISO-Numeric\tfips\tCountry", "US\tUSA\t840\tUS\tUnited States\tWashington"),
            )
        assertEquals(mapOf("US" to "United States"), countries)
        assertEquals(
            mapOf(("US" to "NY") to "New York"),
            GeoNames.admin1(sequenceOf("US.NY\tNew York\tNew York\t5128638")),
        )
    }

    @Test
    fun theirOutputIsAReadableCityList() {
        val index =
            PlaceFile.read(
                PlaceFile.write(
                    "test",
                    GeoNames.cities(cities.asSequence()),
                    GeoNames.zips(
                        sequenceOf("US\t11219\tBrooklyn\tNew York\tNY\tKings\t047\t\t\t40.6325\t-73.9963\t4"),
                    ),
                    mapOf("US" to "United States", "IL" to "Israel"),
                    mapOf(("US" to "NY") to "New York"),
                ),
            )
        assertEquals(
            "Brooklyn, NY",
            index
                .search("ברוקלין")
                .single()
                .place.label,
        )
        assertEquals(
            "Brooklyn, NY",
            index
                .search("11219")
                .single()
                .place.label,
        )
        assertEquals(
            "Jerusalem, Israel",
            index
                .search("ירושלים")
                .single()
                .place.label,
        )
        // Only Hebrew alternate names are kept, so the list stays small.
        assertEquals(emptyList(), index.search("yerushalayim"))
    }
}
