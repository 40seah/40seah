package app.fortyseah.zmanim

import app.fortyseah.places.Place
import app.fortyseah.testing.TestPlaces
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Which way the zmanim app's compass shows, from where. */
class FacingTest {
    private val byTheMap = FacingChoice()
    private val shortest = FacingChoice(line = Line.SHORTEST)

    private fun Place.yerushalayim(choice: FacingChoice) = assertNotNull(facing(choice).yerushalayim, label)

    @Test
    fun eachLineHasItsOwnDirection() {
        // Yeshurun 3, p. 598, works out 54° 4' from New York by the shortest way.
        for ((place, map, globe) in listOf(
            Triple(TestPlaces.brooklyn, 96.0, 54.0),
            Triple(TestPlaces.london, 127.0, 114.0),
            Triple(TestPlaces.losAngeles, 91.0, 24.0),
            Triple(TestPlaces.melbourne, 304.0, 287.0),
        )) {
            assertEquals(map, place.yerushalayim(byTheMap), 1.0, "${place.label} by the map")
            assertEquals(globe, place.yerushalayim(shortest), 1.0, "${place.label} by the shortest way")
        }
    }

    @Test
    fun mizrachStartsLargeOnlyWestOfEretzYisroel() {
        val west = listOf(TestPlaces.brooklyn, TestPlaces.london, TestPlaces.helsinki, TestPlaces.buenosAires)
        for (place in west + luanda) assertEquals(Mark.MIZRACH, place.facing(byTheMap).large, place.label)
        // From Windhoek Yerushalayim is almost straight north, and from Luanda, 27 degrees, no longer.
        for (place in listOf(TestPlaces.melbourne, TestPlaces.pagoPago, TestPlaces.johannesburg, windhoek)) {
            assertEquals(Mark.YERUSHALAYIM, place.facing(byTheMap).large, place.label)
        }
    }

    @Test
    fun whichMarkStartsLargeIsNotByTheLine() {
        for (place in TestPlaces.run { listOf(brooklyn, vancouver, melbourne, johannesburg) }) {
            assertEquals(place.facing(byTheMap).large, place.facing(shortest).large, place.label)
        }
    }

    @Test
    fun heCanPickTheLargeMark() {
        for (mark in Mark.entries) assertEquals(mark, TestPlaces.brooklyn.facing(byTheMap.copy(large = mark)).large)
    }

    @Test
    fun inEretzYisroelThereIsOnlyYerushalayim() {
        val facing = TestPlaces.tiberias.facing(byTheMap.copy(large = Mark.MIZRACH))
        assertEquals(Whereabouts.ERETZ_YISROEL, facing.whereabouts)
        assertEquals(Mark.YERUSHALAYIM, facing.large)
        assertEquals(CompassPoint.SOUTH, compassPoint(assertNotNull(facing.yerushalayim)))
    }

    @Test
    fun inYerushalayimNoDirectionIsGiven() {
        val facing = TestPlaces.jerusalem.facing(byTheMap)
        assertEquals(Whereabouts.YERUSHALAYIM, facing.whereabouts)
        assertNull(facing.yerushalayim)
    }

    @Test
    fun inTheCityListYerushalayimIsTheCityAndNotTheTownsAroundIt() {
        val city =
            mapOf("Gilo" to (31.7300 to 35.1906), "Neve Yaakov" to (31.8405 to 35.2430)) +
                mapOf("Ramot" to (31.8167 to 35.2000), "Kiryat Menachem" to (31.7580 to 35.1650))
        val towns =
            mapOf("Ma'ale Adummim" to (31.7774 to 35.2987), "Mevasseret Tzion" to (31.8019 to 35.1507)) +
                mapOf("Adam" to (31.8333 to 35.2667), "Beis Lechem" to (31.7049 to 35.2038))

        fun Pair<Double, Double>.facing() = Place(first, second, "Asia/Jerusalem").facing(byTheMap)
        for ((name, at) in city) assertEquals(Whereabouts.YERUSHALAYIM, at.facing().whereabouts, name)
        for ((name, at) in towns) assertEquals(Whereabouts.ERETZ_YISROEL, at.facing().whereabouts, name)
        val fromTheEast = assertNotNull(towns.getValue("Ma'ale Adummim").facing().yerushalayim)
        assertEquals(CompassPoint.WEST, compassPoint(fromTheEast))
    }

    @Test
    fun nearlyOppositeYerushalayimTheShortestWayIsNotKnown() {
        assertNull(TestPlaces.oppositeYerushalayim.facing(shortest).yerushalayim)
        assertNotNull(TestPlaces.oppositeYerushalayim.facing(byTheMap).yerushalayim)
    }

    @Test
    fun aDirectionHasTheNameOfTheNearestPoint() {
        val named = mapOf(0.0 to "NORTH", 22.0 to "NORTH", 23.0 to "NORTHEAST", 96.0 to "EAST", 338.0 to "NORTH")
        for ((degrees, name) in named) assertEquals(CompassPoint.valueOf(name), compassPoint(degrees), "$degrees")
        assertEquals(CompassPoint.NORTH, compassPoint(359.9))
        assertEquals(CompassPoint.WEST, compassPoint(-90.0))
    }

    private companion object {
        val luanda = Place(-8.8390, 13.2894, "Africa/Luanda", label = "Luanda")
        val windhoek = Place(-22.5609, 17.0658, "Africa/Windhoek", label = "Windhoek")
    }
}
