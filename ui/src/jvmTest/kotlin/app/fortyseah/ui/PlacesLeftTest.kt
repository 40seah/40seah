package app.fortyseah.ui

import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.PlaceLeft
import app.fortyseah.testing.Couple
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.TestPlaces.london
import app.fortyseah.testing.TestPlaces.losAngeles
import app.fortyseah.testing.TestPlaces.miami
import app.fortyseah.testing.add
import app.fortyseah.testing.at
import app.fortyseah.testing.freshStore
import app.fortyseah.testing.sampleSighting
import app.fortyseah.ui.model.PhoneValue
import app.fortyseah.zmanim.Onah
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/** What the app remembers of a trip, for the onah she travels in (synthetic histories). */
class PlacesLeftTest {
    /** Day 30 of the sample, an onah for every minhag, as she lands in Jerusalem. */
    private val day30 = LocalDate(2026, 12, 28)
    private val clock = TestClock(jerusalem.at("2026-12-28T10:00"))
    private val store = freshStore(clock).also { it.add(sampleSighting()) }

    private fun AppModel.dayOnah() = checkNotNull(calendar.day(day30)).onahs.single { it.onah == Onah.DAY }

    @Test
    fun theOnahSheFliesInLastsUntilItEndsWhereSheLeftAlsoOnceTheAppOpensAgain() {
        val model = AppModel(store, clock = clock).pastFirstRun()
        val until = model.dayOnah().end
        model.locations.foundPlace(jerusalem)
        assertEquals(listOf(PlaceLeft(brooklyn, clock.now())), model.calendar.placesLeft())
        for (app in listOf(model, AppModel(store, clock = clock))) {
            assertEquals(jerusalem, app.calendar.place())
            assertEquals(until, app.dayOnah().end)
            assertEquals(brooklyn, app.dayOnah().endsBy)
        }
    }

    @Test
    fun onlyAPlaceOnAnotherClockIsKeptAndGoneByALaterTrip() {
        val model = AppModel(store, clock = clock).pastFirstRun()
        model.locations.chooseDefaultPlace(miami)
        assertEquals(emptyList(), model.calendar.placesLeft())
        val first = PlaceLeft(miami, clock.now())
        model.locations.chooseDefaultPlace(london)
        clock.advance(3.hours)
        val stop = PlaceLeft(london, clock.now())
        model.locations.foundPlace(jerusalem)
        assertEquals(listOf(first, stop), model.calendar.placesLeft())
        clock.advance(10.days)
        val home = PlaceLeft(jerusalem, clock.now())
        model.locations.foundPlace(brooklyn)
        assertEquals(listOf(home), model.calendar.placesLeft())
    }

    @Test
    fun aCityPickedByMistakeLeavesNothingBehind() {
        val model = AppModel(store, clock = clock).pastFirstRun()
        val until = model.dayOnah().end
        model.locations.chooseDefaultPlace(losAngeles)
        clock.advance(5.minutes)
        model.locations.chooseDefaultPlace(brooklyn)
        assertEquals(until, model.dayOnah().end)
        assertNull(model.dayOnah().endsBy)
    }

    @Test
    fun whereSheIsInTheFirstRunIsNoTrip() {
        val model = AppModel(freshStore(clock), clock = clock)
        model.locations.foundPlace(brooklyn)
        model.locations.chooseDefaultPlace(jerusalem)
        assertEquals(emptyList(), model.calendar.placesLeft())
    }

    @Test
    fun hisPhoneKnowsOfHerTripByHerEntriesAndNotByHisOwn() {
        val couple = Couple(clock)
        val landed = clock.now()
        couple.hers.add(sampleSighting())
        couple.hers.entries.add(EntryType.BEDIKAH, landed, jerusalem)
        clock.advance(1.hours)
        val his = appOn(couple.hisPhone, clock)
        his.locations.chooseDefaultPlace(losAngeles)
        runBlocking { couple.pair(his.shares) }
        assertEquals(listOf(PlaceLeft(brooklyn, landed)), his.calendar.placesLeft())
        his.locations.chooseDefaultPlace(london)
        assertEquals(listOf(PlaceLeft(brooklyn, landed)), his.calendar.placesLeft())
        assertEquals(brooklyn, his.dayOnah().endsBy)
        assertNull(couple.his.settings[PhoneValue.PLACES_LEFT], "his own moves are not kept")
    }
}
