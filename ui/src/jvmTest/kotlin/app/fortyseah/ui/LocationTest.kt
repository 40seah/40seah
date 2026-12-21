package app.fortyseah.ui

import app.fortyseah.engine.rules.EntryType
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.freshStore
import app.fortyseah.zmanim.ui.res.Res
import app.fortyseah.zmanim.ui.res.place_use_current
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The one stored location and where it came from (synthetic history). */
class LocationTest {
    private val clock = TestClock()
    private val store = freshStore(clock)
    private val platform =
        object : Platform {
            override var locationAllowed = false
        }

    private fun model() = AppModel(store, platform, clock)

    /** A phone from before one location: it kept both a home and the last place found. */
    private fun oldPhone(): AppModel {
        store.settings.putPlace(AppModel.DEFAULT_PLACE_KEY, jerusalem)
        store.settings.putPlace(AppModel.LAST_KNOWN_PLACE_KEY, brooklyn)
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
        assertNull(store.settings.place(AppModel.LAST_KNOWN_PLACE_KEY))
    }

    @Test
    fun thePhonesPlaceStaysWhenLocationIsOn() {
        val model = oldPhone()
        platform.locationAllowed = true
        model.returnToApp()
        assertEquals(Location(brooklyn, LocationSource.PHONE), model.location)
        assertNull(store.settings.place(AppModel.DEFAULT_PLACE_KEY))
    }

    @Test
    fun turningLocationOffAsksWhereSheIs() {
        val model = model().pastFirstRun()
        model.foundPlace(brooklyn)
        model.returnToApp()
        assertTrue(model.placeNeeded)
        assertEquals(brooklyn, model.place())
        model.chooseDefaultPlace(jerusalem)
        assertFalse(model.placeNeeded)
    }

    @Test
    fun aFixAfterLocationIsAllowedAgainStopsAsking() {
        val model = model().pastFirstRun()
        model.foundPlace(brooklyn)
        model.returnToApp()
        model.foundPlace(brooklyn)
        assertFalse(model.placeNeeded)
    }

    @Test
    fun aRestoredPhoneAsksWhereSheIs() {
        store.entries.add(EntryType.SIGHTING, clock.now(), brooklyn)
        val model = model()
        assertNull(model.place())
        assertTrue(model.placeNeeded)
    }

    @Test
    fun usingTheCurrentLocationWhileThePhoneFindsItLeavesItThePhones() {
        val model = model().pastFirstRun()
        model.foundPlace(brooklyn)
        platform.locationAllowed = true
        model.open(Card(CardKind.HOME))
        drawingApp(model) { tap(runBlocking { getString(Res.string.place_use_current) }) }
        assertEquals(Location(brooklyn, LocationSource.PHONE), model.location)
    }

    @Test
    fun theFirstRunIsNotInterruptedToAskWhereSheIs() {
        assertFalse(model().placeNeeded)
    }
}
