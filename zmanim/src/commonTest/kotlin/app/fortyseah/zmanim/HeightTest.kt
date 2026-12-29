package app.fortyseah.zmanim

import app.fortyseah.places.Place
import app.fortyseah.testing.TestPlaces
import app.fortyseah.testing.everyShita
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/** Netz and shkiah as seen from a height, beside the level ones that all else is counted from (ADR 0156). */
class HeightTest {
    private val days = listOf(3 to 21, 6 to 21, 9 to 21, 12 to 11).map { (month, day) -> LocalDate(2027, month, day) }

    private fun clockAt(
        place: Place,
        meters: Int,
    ) = HalachicClock(seenFrom = PlaceHeight(place, meters))

    private val level = HalachicClock()
    private val yerushalayim = clockAt(TestPlaces.jerusalem, 786)

    /** [date] in Yerushalayim at sea level, and as it is seen there. */
    private fun levelAndSeen(date: LocalDate) =
        level.sunDay(date, TestPlaces.jerusalem) to yerushalayim.sunDay(date, TestPlaces.jerusalem)

    @Test
    fun inYerushalayimNetzIsEarlierAndShkiahLater() {
        val asHelpSays = 4.minutes..5.minutes
        for (date in days) {
            val (flat, high) = levelAndSeen(date).run { first.times to second.times }
            assertTrue(flat.sunrise!! - high.seenSunrise!! in asHelpSays, "netz of $date")
            assertTrue(high.seenSunset!! - flat.sunset!! in asHelpSays, "shkiah of $date")
            assertEquals(high.seenSunrise?.roundedLater(), Zman.SUNRISE.on(high))
            assertEquals(high.seenSunset?.roundedEarlier(), Zman.SUNSET.on(high))
        }
    }

    @Test
    fun nothingElseMoves() {
        for (date in days) {
            val (flat, high) = levelAndSeen(date)
            assertEquals(flat, high.copy(times = high.times.copy(sunriseFromHeight = null, sunsetFromHeight = null)))
            assertEquals(
                level.luach(date, TestPlaces.jerusalem, everyShita),
                yerushalayim.luach(date, TestPlaces.jerusalem, everyShita),
            )
            assertEquals(
                level.boundaries(date, TestPlaces.jerusalem),
                yerushalayim.boundaries(date, TestPlaces.jerusalem),
            )
        }
    }

    @Test
    fun anotherPlaceAndOneAbroadAndOneBelowTheSeaStayAtSeaLevel() {
        for (date in days) {
            for ((clock, place) in listOf(
                yerushalayim to TestPlaces.tzfat,
                clockAt(TestPlaces.brooklyn, 1600) to TestPlaces.brooklyn,
                clockAt(TestPlaces.tiberias, -209) to TestPlaces.tiberias,
            )) {
                assertEquals(level.sunDay(date, place), clock.sunDay(date, place), "${place.label}")
                assertNull(clock.heightOf(place))
            }
        }
        assertEquals(786, yerushalayim.heightOf(TestPlaces.jerusalem))
    }

    @Test
    fun whatIsToldAsShkiahFollowsIt() {
        val date = LocalDate(2027, 8, 11)
        val (flat, high) = levelAndSeen(date).run { first.times to second.times }
        assertEquals(high.seenSunset?.roundedLater(), ChanukahLighting.SUNSET.on(high))
        assertEquals(
            (high.seenSunset!! + CHAZON_ISH_MINUTES.minutes).roundedLater(),
            ChanukahLighting.TWENTY_MINUTES_AFTER_SUNSET.on(high),
        )
        assertEquals(ChanukahLighting.NIGHTFALL.on(flat), ChanukahLighting.NIGHTFALL.on(high))
        // The night before Tisha B'Av.
        val fast = yerushalayim.fastOn(LocalDate(2027, 8, 12), TestPlaces.jerusalem, FIRST_DAWN)
        assertEquals(Zman.SUNSET.on(high), fast?.from)
    }

    @Test
    fun shkiahFromTheHighestTownIsBeforeEveryTzeis() {
        // Mount Meron's top, above any town in Eretz Yisrael.
        val high = clockAt(TestPlaces.tzfat, 1208)
        for (date in days) {
            val shkiah = high.sunDay(date, TestPlaces.tzfat).times.seenSunset!!
            for (shita in TZEIS_SHITOS.all) {
                val tzeis = KosherZmanim().momentOf(shita, date, TestPlaces.tzfat) ?: continue
                assertTrue(shkiah < tzeis, "${shita.key} on $date")
            }
        }
    }
}
