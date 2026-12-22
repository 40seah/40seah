package app.fortyseah.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import app.fortyseah.data.SettingScope
import app.fortyseah.data.SettingsRepository
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.freshStore
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.change_location
import app.fortyseah.ui.res.location_allow
import app.fortyseah.ui.res.location_last_known
import app.fortyseah.ui.res.location_recommended
import app.fortyseah.ui.res.type_sighting
import app.fortyseah.ui.res.where_title
import app.fortyseah.ui.settings.WhereChoices
import app.fortyseah.zmanim.ui.res.place_use_current
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** The one stored location and where it came from (synthetic history). */
class LocationTest {
    private val clock = TestClock()
    private val store = freshStore(clock)
    private val platform =
        object : Platform {
            override val canRequestLocation = true
            override var locationAllowed = false
        }

    private fun model() = AppModel(store, platform, clock)

    /** A phone from before one location: it kept both a home and the last place found. */
    private fun oldPhone(): AppModel {
        store.settings.putPlace(LocationSource.CHOSEN.key, jerusalem)
        store.settings.putPlace(LocationSource.PHONE.key, brooklyn)
        return model().pastFirstRun()
    }

    @Test
    fun aCityShePickedReplacesThePhonesAndTheOtherWayRound() {
        val model = model()
        model.foundPlace(brooklyn)
        model.chooseDefaultPlace(jerusalem)
        assertEquals(Location(jerusalem, LocationSource.CHOSEN), model.location)
        assertEquals(Location(jerusalem, LocationSource.CHOSEN), model().location)
        model.foundPlace(brooklyn)
        assertEquals(Location(brooklyn, LocationSource.PHONE), model().location)
    }

    @Test
    fun aStoredHomeBecomesTheDefaultLocationWhenLocationIsOff() {
        val model = oldPhone()
        model.returnToApp()
        assertEquals(Location(jerusalem, LocationSource.CHOSEN), model.location)
        assertFalse(model.placeNeeded)
        assertNull(store.settings.place(LocationSource.PHONE.key))
    }

    @Test
    fun thePhonesPlaceStaysWhenLocationIsOn() {
        val model = oldPhone()
        platform.locationAllowed = true
        model.returnToApp()
        assertEquals(Location(brooklyn, LocationSource.PHONE), model.location)
        assertNull(store.settings.place(LocationSource.CHOSEN.key))
    }

    @Test
    fun turningLocationOffAsksWhereSheIs() {
        val model = locationTurnedOff()
        assertTrue(model.placeNeeded)
        assertEquals(brooklyn, model.place())
        model.chooseDefaultPlace(jerusalem)
        assertFalse(model.placeNeeded)
    }

    @Test
    fun aFixAfterLocationIsAllowedAgainStopsAsking() {
        val model = locationTurnedOff()
        model.foundPlace(brooklyn)
        assertFalse(model.placeNeeded)
    }

    @Test
    fun aRestoredPhoneAsksWhereSheIs() {
        val model = restoredPhone()
        assertNull(model.place())
        assertTrue(model.placeNeeded)
    }

    @Test
    fun usingTheCurrentLocationWhileThePhoneFindsItLeavesItThePhones() {
        val model = model().pastFirstRun()
        model.foundPlace(brooklyn)
        platform.locationAllowed = true
        model.open(Card(CardKind.WHERE))
        drawingApp(model) { tap(string(ZmanimRes.string.place_use_current)) }
        assertEquals(Location(brooklyn, LocationSource.PHONE), model.location)
    }

    /** A phone restored from a backup: her entries are there, and no location. */
    private fun restoredPhone(): AppModel {
        store.entries.add(EntryType.SIGHTING, clock.now(), brooklyn)
        return model()
    }

    /** Location was on and found Brooklyn, and is off now. */
    private fun locationTurnedOff(): AppModel =
        model().pastFirstRun().apply {
            foundPlace(brooklyn)
            returnToApp()
        }

    @Test
    fun aPhoneWithNoPlaceOpensOnWhereAreYou() {
        drawingApp(restoredPhone()) {
            assertTrue(string(Res.string.where_title) in texts())
            assertFalse(string(Res.string.type_sighting) in texts(), "Today's button is not drawn")
            assertTrue(pressBack(), "Back is the phone's, not a way into the app")
        }
    }

    @Test
    fun allowingLocationPicksTheCityWithNoSecondTap() {
        val model = restoredPhone()
        drawingApp(model) {
            tap(string(Res.string.location_allow))
            platform.locationAllowed = true
            model.foundPlace(jerusalem)
            render()
            assertFalse(string(Res.string.where_title) in texts())
        }
        assertEquals(Location(jerusalem, LocationSource.PHONE), model.location)
    }

    /** What "Where are you?" picks when she taps "Allow location" and the phone then finds Jerusalem. */
    private fun pickedOnceAllowed(takesPhonesPlace: Boolean): List<Place> {
        val model = model().pastFirstRun()
        // The store is shared: without this, a place found by an earlier call would be no news in this one.
        model.chooseDefaultPlace(brooklyn)
        val picked = mutableListOf<Place>()
        val content = @Composable { Column { WhereChoices(model, platform, takesPhonesPlace) { picked += it } } }
        whileComposed(content = content) { scene ->
            val time = scene.settle(0)
            val allow = scene.placedNodes().last { string(Res.string.location_allow) in textsOf(it) }
            scene.settle(scene.tapOn(allow, time)).also {
                platform.locationAllowed = true
                model.foundPlace(jerusalem)
                scene.settle(it)
            }
        }
        return picked
    }

    @Test
    fun allowingLocationPicksThePhonesPlaceUnlessItIsForAnEarlierDay() {
        assertEquals(listOf(jerusalem), pickedOnceAllowed(takesPhonesPlace = true))
        platform.locationAllowed = false
        assertEquals(emptyList(), pickedOnceAllowed(takesPhonesPlace = false))
    }

    @Test
    fun withLocationOnTheNoteIsGone() {
        val model = model().pastFirstRun()
        model.open(Card(CardKind.WHERE))
        drawingApp(model) { assertTrue(string(Res.string.location_recommended) in texts()) }
        platform.locationAllowed = true
        drawingApp(model) {
            assertFalse(string(Res.string.location_recommended) in texts())
            assertFalse(string(Res.string.location_allow) in texts())
        }
    }

    @Test
    fun allowingLocationInThePhonesSettingsTakesTheNoteAwayOnTheWayBack() {
        val model = model().pastFirstRun()
        model.open(Card(CardKind.WHERE))
        drawingApp(model) {
            model.leaveApp()
            render()
            platform.locationAllowed = true
            model.returnToApp()
            render()
            assertFalse(string(Res.string.location_recommended) in texts())
        }
    }

    @Test
    fun anotherCityOnZmanimNeverAsksForLocation() {
        val model = model().pastFirstRun()
        model.open(Card(CardKind.ZMANIM_CITY))
        drawingApp(model) {
            assertFalse(string(Res.string.location_recommended) in texts())
            assertFalse(string(Res.string.location_allow) in texts())
        }
    }

    @Test
    fun theLastKnownLocationIsTheFirstChoiceOnceLocationIsOff() {
        val model = locationTurnedOff()
        drawingApp(model) {
            assertTrue(string(Res.string.location_last_known) in texts())
            tap(checkNotNull(brooklyn.label))
            assertFalse(string(Res.string.where_title) in texts())
        }
        assertEquals(Location(brooklyn, LocationSource.CHOSEN), model.location)
    }

    @Test
    fun pickingThePhonesPlaceOnceLocationIsAllowedAgainKeepsItThePhones() {
        val model = locationTurnedOff()
        platform.locationAllowed = true
        model.chooseDefaultPlace(brooklyn)
        assertEquals(Location(brooklyn, LocationSource.PHONE), model.location)
        assertFalse(model.placeNeeded)
    }

    @Test
    fun theLinkToChangeLocationShowsOnlyWithLocationOff() {
        val model = model().pastFirstRun()
        clock.time = Instant.parse("2026-12-06T13:00:00Z")
        store.add(sampleSeparation())
        platform.locationAllowed = true
        drawingApp(model) { assertFalse(string(Res.string.change_location) in texts()) }
        platform.locationAllowed = false
        drawingApp(model) {
            tap(string(Res.string.change_location))
            assertTrue(string(Res.string.where_title) in texts())
        }
    }

    @Test
    fun aDayWithNoCityOnItsLinesHasNoLinkToChangeLocation() {
        drawingApp(model().pastFirstRun()) { assertFalse(string(Res.string.change_location) in texts()) }
    }

    @Test
    fun havingAskedForLocationStaysOnThisPhone() {
        assertEquals(SettingScope.DEVICE, SettingsRepository.scopeOf(Flag.LOCATION_ASKED.key))
    }

    @Test
    fun theFirstRunIsNotInterruptedToAskWhereSheIs() {
        assertFalse(model().placeNeeded)
    }
}
