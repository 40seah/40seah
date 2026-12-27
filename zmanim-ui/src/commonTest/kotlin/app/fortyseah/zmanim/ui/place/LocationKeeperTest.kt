package app.fortyseah.zmanim.ui.place

import app.fortyseah.places.Place
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.boston
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.london
import app.fortyseah.testing.freshStore
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What any app gets from [LocationKeeper], by rules other than 40seah's; `LocationTest` has the whole of it there. */
class LocationKeeperTest {
    private val phone =
        object : PhoneLocator {
            override var locationAllowed = true
            override var timeZone: TimeZone? = brooklyn.timeZone
        }

    private val rules =
        object : LocationRules {
            override var mayAsk = true
            override var tellsOfMoves = true
            var cautionsAt: Place? = null
            val late = mutableListOf<Place>()

            override fun cautions(
                from: Place,
                to: Place,
            ) = to == cautionsAt

            override fun arrivedLate(place: Place) {
                late += place
            }
        }

    private val clock = TestClock()
    private val store = freshStore(clock)

    private fun keeper() = LocationKeeper(store, store.settings, clock, rules) { phone }

    private val locations = keeper()

    @Test
    fun thePlaceKeptIsThereWhenTheAppOpensAgain() {
        assertTrue(locations.needed)
        locations.chooseDefaultPlace(london)
        assertEquals(Location(london, LocationSource.CHOSEN), keeper().location)
        locations.foundPlace(brooklyn)
        assertEquals(Location(brooklyn, LocationSource.PHONE), keeper().location)
        assertFalse(locations.needed)
    }

    @Test
    fun thePhonesPlaceIsNotEnoughOnceLocationIsOff() {
        locations.foundPlace(brooklyn)
        phone.locationAllowed = false
        locations.onReturn()
        assertTrue(locations.needed)
        locations.chooseDefaultPlace(brooklyn)
        assertFalse(locations.needed)
    }

    @Test
    fun theAppSaysWhenSheMayBeAskedAndTold() {
        locations.foundPlace(brooklyn)
        phone.timeZone = london.timeZone
        rules.mayAsk = false
        locations.checkTravel()
        assertNull(locations.travel)
        rules.mayAsk = true
        locations.checkTravel()
        assertEquals(Travel.Ask(london.timeZone, brooklyn), locations.travel)

        rules.tellsOfMoves = false
        locations.foundPlace(london)
        assertNull(locations.travel)
        assertEquals(listOf(brooklyn, london), rules.late)
    }

    @Test
    fun aMoveOnTheSameClockIsToldOnlyWithACaution() {
        locations.foundPlace(brooklyn)
        locations.foundPlace(boston)
        assertNull(locations.travel)
        rules.cautionsAt = brooklyn
        locations.foundPlace(brooklyn)
        assertEquals(Travel.Moved(brooklyn, cautioned = true), locations.travel)
    }
}
