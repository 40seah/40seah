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
        val west = listOf(TestPlaces.brooklyn, TestPlaces.london, TestPlaces.helsinki, buenosAires)
        for (place in west) assertEquals(Mark.MIZRACH, place.facing(byTheMap).large, place.label)
        for (place in listOf(TestPlaces.melbourne, TestPlaces.pagoPago, johannesburg)) {
            assertEquals(Mark.YERUSHALAYIM, place.facing(byTheMap).large, place.label)
        }
    }

    @Test
    fun whichMarkStartsLargeIsNotByTheLine() {
        for (place in listOf(TestPlaces.brooklyn, vancouver, TestPlaces.melbourne, johannesburg)) {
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
    fun nearlyOppositeYerushalayimTheShortestWayIsNotKnown() {
        val opposite = Place(-31.778, -144.765, "Pacific/Tahiti", label = "In the South Pacific")
        assertNull(opposite.facing(shortest).yerushalayim)
        assertNotNull(opposite.facing(byTheMap).yerushalayim)
    }

    @Test
    fun aDirectionHasTheNameOfTheNearestPoint() {
        val named = mapOf(0.0 to "NORTH", 22.0 to "NORTH", 23.0 to "NORTHEAST", 96.0 to "EAST", 338.0 to "NORTH")
        for ((degrees, name) in named) assertEquals(CompassPoint.valueOf(name), compassPoint(degrees), "$degrees")
        assertEquals(CompassPoint.NORTH, compassPoint(359.9))
    }

    private companion object {
        /** From here the shortest way sets out almost straight north. */
        val vancouver = Place(49.2827, -123.1207, "America/Vancouver", label = "Vancouver, BC")
        val buenosAires = Place(-34.6037, -58.3816, "America/Argentina/Buenos_Aires", label = "Buenos Aires")
        val johannesburg = Place(-26.2041, 28.0473, "Africa/Johannesburg", label = "Johannesburg")
    }
}
