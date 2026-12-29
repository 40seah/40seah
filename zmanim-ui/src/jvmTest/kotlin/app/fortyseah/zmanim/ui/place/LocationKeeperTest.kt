package app.fortyseah.zmanim.ui.place

import app.fortyseah.places.PlaceLookup
import app.fortyseah.testing.TestPlaces.boston
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.TestPlaces.london
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What any app gets from [LocationKeeper], by rules other than 40seah's; `LocationTest` has the whole of it there. */
class LocationKeeperTest {
    private val app = TestLocations()
    private val phone = app.phone
    private val rules = app.rules
    private val locations = app.keeper()

    @Test
    fun thePlaceKeptIsThereWhenTheAppOpensAgain() {
        assertTrue(locations.needed)
        locations.chooseDefaultPlace(london)
        assertEquals(Location(london, LocationSource.CHOSEN), app.keeper().location)
        locations.foundPlace(brooklyn)
        assertEquals(Location(brooklyn, LocationSource.PHONE), app.keeper().location)
        assertFalse(locations.needed)
    }

    @Test
    fun aPlaceThatCouldNotBeSavedIsNotShown() {
        locations.foundPlace(brooklyn)
        rules.onLate = { error("undone") }
        assertFailsWith<IllegalStateException> { locations.foundPlace(london) }
        phone.timeZone = london.timeZone
        locations.checkTravel()
        assertFailsWith<IllegalStateException> { locations.chooseDefaultPlace(london) }
        assertEquals(brooklyn, app.keeper().place)
        assertEquals(brooklyn, locations.place)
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
    fun onlyAMoveThePhoneFindsOnAnotherClockIsToldToHer() {
        locations.foundPlace(brooklyn)
        locations.foundPlace(boston)
        assertNull(locations.travel, "one clock")
        locations.chooseDefaultPlace(london)
        assertNull(locations.travel, "her own choice")
        phone.timeZone = london.timeZone
        locations.foundPlace(jerusalem)
        phone.timeZone = jerusalem.timeZone
        locations.foundPlace(jerusalem)
        assertEquals(Travel.Moved(jerusalem), locations.travel)
    }

    @Test
    fun theAppHearsOfEveryMoveFoundOrPickedButNotOfAFirstPlace() {
        locations.foundPlace(brooklyn)
        locations.foundPlace(brooklyn)
        assertEquals(emptyList(), rules.moves)
        locations.foundPlace(boston)
        phone.locationAllowed = false
        locations.chooseDefaultPlace(boston)
        locations.chooseDefaultPlace(london)
        assertEquals(listOf(brooklyn to boston, boston to london), rules.moves)
    }

    @Test
    fun whatShePickedAndWasAskedIsThereWhenTheAppOpensAgain() {
        assertEquals(PlaceLookup.OFFLINE, locations.placeLookup)
        assertFalse(locations.askedPhone)
        locations.placeLookup = PlaceLookup.PHONE
        locations.askedPhone = true
        assertEquals(PlaceLookup.PHONE, locations.placeLookup)
        assertEquals(PlaceLookup.PHONE, app.keeper().placeLookup)
        assertTrue(app.keeper().askedPhone)
    }

    @Test
    fun aPlacePickedStaysWhereTheAppKeepsItUntilThePhonesOwnIsPicked() {
        rules.keepsPicked = true
        locations.foundPlace(brooklyn)
        locations.chooseDefaultPlace(london)
        locations.foundPlace(boston)
        assertEquals(Location(london, LocationSource.CHOSEN), locations.location)
        // Also the very city the phone is in.
        locations.chooseDefaultPlace(boston)
        assertEquals(Location(boston, LocationSource.CHOSEN), locations.location)
        assertEquals(false, locations.followsPhone)
        locations.foundPlace(boston)
        locations.foundPlace(london)
        assertEquals(boston, locations.place)

        locations.chooseDefaultPlace(london, LocationSource.PHONE)
        assertEquals(true, locations.followsPhone)
        locations.foundPlace(brooklyn)
        assertEquals(Location(brooklyn, LocationSource.PHONE), locations.location)
        // The city he is in, picked while the times follow the phone, stays when he leaves it.
        locations.chooseDefaultPlace(brooklyn)
        locations.foundPlace(london)
        assertEquals(Location(brooklyn, LocationSource.CHOSEN), locations.location)
    }
}
