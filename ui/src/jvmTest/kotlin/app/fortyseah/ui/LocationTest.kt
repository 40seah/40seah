package app.fortyseah.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Density
import app.fortyseah.data.BedikahSlot
import app.fortyseah.design.parts.plainTerms
import app.fortyseah.design.res.ok
import app.fortyseah.engine.facts.Action
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.places.Place
import app.fortyseah.screenkit.AppScene
import app.fortyseah.screenkit.LARGEST_FONT
import app.fortyseah.screenkit.SETTLING_FRAMES
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.advance
import app.fortyseah.screenkit.composed
import app.fortyseah.screenkit.descriptionsOf
import app.fortyseah.screenkit.nodesDrawn
import app.fortyseah.screenkit.scrollToFoot
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.shows
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.tapOn
import app.fortyseah.screenkit.tapText
import app.fortyseah.screenkit.textsDrawn
import app.fortyseah.screenkit.topmost
import app.fortyseah.screenkit.whileComposed
import app.fortyseah.testing.History
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.helsinki
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.TestPlaces.london
import app.fortyseah.testing.TestPlaces.losAngeles
import app.fortyseah.testing.TestPlaces.miami
import app.fortyseah.testing.add
import app.fortyseah.testing.freshStore
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.testing.sampleSighting
import app.fortyseah.ui.calendar.DayCardContent
import app.fortyseah.ui.entry.ShailahListScreen
import app.fortyseah.ui.model.Flag
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.saved_title
import app.fortyseah.ui.res.status_caution_seven_days_end_sooner_here
import app.fortyseah.ui.res.type_sighting
import app.fortyseah.ui.settings.RecentlyDeleted
import app.fortyseah.ui.settings.WhereChoices
import app.fortyseah.ui.text.statusText
import app.fortyseah.ui.today.BedikahWeekScreen
import app.fortyseah.ui.today.TravelCaution
import app.fortyseah.zmanim.ui.place.Location
import app.fortyseah.zmanim.ui.place.LocationSource
import app.fortyseah.zmanim.ui.place.PlaceSetting
import app.fortyseah.zmanim.ui.place.Travel
import app.fortyseah.zmanim.ui.place.TravelDialog
import app.fortyseah.zmanim.ui.place.placeLabel
import app.fortyseah.zmanim.ui.res.change_location
import app.fortyseah.zmanim.ui.res.location_allow
import app.fortyseah.zmanim.ui.res.location_default
import app.fortyseah.zmanim.ui.res.location_last_known
import app.fortyseah.zmanim.ui.res.location_recent
import app.fortyseah.zmanim.ui.res.location_recommended
import app.fortyseah.zmanim.ui.res.moved_plain
import app.fortyseah.zmanim.ui.res.moved_title
import app.fortyseah.zmanim.ui.res.place_current
import app.fortyseah.zmanim.ui.res.place_search_hint
import app.fortyseah.zmanim.ui.res.place_use_current
import app.fortyseah.zmanim.ui.res.travel_still
import app.fortyseah.zmanim.ui.res.travel_title
import app.fortyseah.zmanim.ui.res.travel_update
import app.fortyseah.zmanim.ui.res.where_title
import app.fortyseah.zmanim.ui.res.zmanim_options
import app.fortyseah.zmanim.ui.res.zmanim_other_city
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** The one stored location and where it came from (synthetic history). */
@OptIn(ExperimentalCoroutinesApi::class)
class LocationTest : ScreenshotTests() {
    private val clock = TestClock()

    // General Sephardi, one of those who leave seven days that end sooner after travel to her rav.
    private val store = freshStore(clock).also { it.settings.saveHalachic(Presets.of(PresetId.SHULCHAN_ARUCH)) }
    private val platform = LocationPhone()

    private fun model() = AppModel(store, platform, clock)

    /** A phone from before one location: it kept both a home and the last place found. */
    private fun oldPhone(): AppModel {
        store.settings.putPlace(LocationSource.CHOSEN.setting, jerusalem)
        store.settings.putPlace(LocationSource.PHONE.setting, brooklyn)
        return model().pastFirstRun()
    }

    @Test
    fun aCityShePickedReplacesThePhonesAndTheOtherWayRound() {
        val model = model()
        model.locations.foundPlace(brooklyn)
        model.locations.chooseDefaultPlace(jerusalem)
        assertEquals(Location(jerusalem, LocationSource.CHOSEN), model.locations.location)
        assertEquals(Location(jerusalem, LocationSource.CHOSEN), model().locations.location)
        model.locations.foundPlace(brooklyn)
        assertEquals(Location(brooklyn, LocationSource.PHONE), model().locations.location)
    }

    @Test
    fun aStoredHomeBecomesTheDefaultLocationWhenLocationIsOff() {
        val model = oldPhone()
        model.returnToApp()
        assertEquals(Location(jerusalem, LocationSource.CHOSEN), model.locations.location)
        assertFalse(model.placeNeeded)
        assertNull(store.settings.place(LocationSource.PHONE.setting))
    }

    @Test
    fun thePhonesPlaceStaysWhenLocationIsOn() {
        val model = oldPhone()
        platform.locationAllowed = true
        model.returnToApp()
        assertEquals(Location(brooklyn, LocationSource.PHONE), model.locations.location)
        assertNull(store.settings.place(LocationSource.CHOSEN.setting))
    }

    @Test
    fun turningLocationOffAsksWhereSheIs() {
        val model = locationTurnedOff()
        assertTrue(model.placeNeeded)
        assertEquals(brooklyn, model.calendar.place())
        model.locations.chooseDefaultPlace(jerusalem)
        assertFalse(model.placeNeeded)
    }

    @Test
    fun aFixAfterLocationIsAllowedAgainStopsAsking() {
        val model = locationTurnedOff()
        model.locations.foundPlace(brooklyn)
        assertFalse(model.placeNeeded)
    }

    @Test
    fun aRestoredPhoneAsksWhereSheIs() {
        val model = restoredPhone()
        assertNull(model.calendar.place())
        assertTrue(model.placeNeeded)
    }

    @Test
    fun usingTheCurrentLocationWhileThePhoneFindsItLeavesItThePhones() {
        val model = model().pastFirstRun()
        model.locations.foundPlace(brooklyn)
        platform.locationAllowed = true
        model.pages.open(CardKind.WHERE)
        drawingApp(model) { tap(string(ZmanimRes.string.place_use_current)) }
        assertEquals(Location(brooklyn, LocationSource.PHONE), model.locations.location)
    }

    /** A phone restored from a backup: her entries are there, and no location. */
    private fun restoredPhone(): AppModel {
        store.entries.add(EntryType.SIGHTING, clock.now(), brooklyn)
        return model()
    }

    /** Location was on and found Brooklyn, and is off now. */
    private fun locationTurnedOff(): AppModel =
        model().pastFirstRun().apply {
            locations.foundPlace(brooklyn)
            returnToApp()
        }

    @Test
    fun aPhoneWithNoPlaceOpensOnWhereAreYou() {
        drawingApp(restoredPhone()) {
            assertTrue(string(ZmanimRes.string.where_title) in texts())
            assertFalse(string(Res.string.type_sighting) in texts(), "Today's button is not drawn")
            assertTrue(pressBack(), "Back is the phone's, not a way into the app")
        }
    }

    @Test
    fun allowingLocationPicksTheCityWithNoSecondTap() {
        val model = restoredPhone()
        drawingApp(model) {
            tap(string(ZmanimRes.string.location_allow))
            platform.locationAllowed = true
            model.locations.foundPlace(jerusalem)
            render()
            assertFalse(string(ZmanimRes.string.where_title) in texts())
        }
        assertEquals(Location(jerusalem, LocationSource.PHONE), model.locations.location)
    }

    /** What "Where are you?" picks when she taps "Allow location" and the phone then finds Jerusalem. */
    private fun pickedOnceAllowed(takesPhonesPlace: Boolean): List<Place> {
        val model = model().pastFirstRun()
        // The store is shared: without this, a place found by an earlier call would be no news in this one.
        model.locations.chooseDefaultPlace(brooklyn)
        val picked = mutableListOf<Place>()
        val content = @Composable { Column { WhereChoices(model, takesPhonesPlace) { picked += it } } }
        whileComposed(content = content) { scene ->
            val time = scene.settle(0)
            val allow = scene.topmost(string(ZmanimRes.string.location_allow))!!
            scene.settle(scene.tapOn(allow, time)).also {
                platform.locationAllowed = true
                model.locations.foundPlace(jerusalem)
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
        model.pages.open(CardKind.WHERE)
        drawingApp(model) { assertTrue(string(ZmanimRes.string.location_recommended) in texts()) }
        platform.locationAllowed = true
        drawingApp(model) {
            assertFalse(string(ZmanimRes.string.location_recommended) in texts())
            assertFalse(string(ZmanimRes.string.location_allow) in texts())
        }
    }

    @Test
    fun allowingLocationInThePhonesSettingsTakesTheNoteAwayOnTheWayBack() {
        val model = model().pastFirstRun()
        model.pages.open(CardKind.WHERE)
        drawingApp(model) {
            model.leaveApp()
            render()
            platform.locationAllowed = true
            model.returnToApp()
            render()
            assertFalse(string(ZmanimRes.string.location_recommended) in texts())
        }
    }

    /** On the Zmanim tab, with [place] on show if given, opens the page that picks its city and then takes [steps]. */
    private fun AppModel.pickingZmanimCity(
        place: Place? = null,
        steps: AppScene.() -> Unit,
    ) {
        pages.selectTab(Tab.Zmanim)
        place?.let(::showZmanimAt)
        // The pull-down's hint plays after a real wait, so it stands still: on a slow run it closed what the tap opened.
        drawingApp(this) {
            tapInPullDown(string(ZmanimRes.string.zmanim_options), string(ZmanimRes.string.zmanim_other_city))
            steps()
        }
    }

    @Test
    fun anotherCityOnZmanimIsPickedOnTheSamePageAndLeavesHerLocation() {
        store.entries.add(EntryType.SIGHTING, clock.now(), jerusalem)
        val model = model().pastFirstRun()
        val own = model.locations.location
        model.pickingZmanimCity {
            assertTrue(string(ZmanimRes.string.location_allow) in texts())
            assertTrue(string(ZmanimRes.string.location_recent) in texts())
            tap(checkNotNull(jerusalem.label))
        }
        assertEquals(Page.Home(Tab.Zmanim), model.pages.stack.last())
        assertEquals(jerusalem, model.zmanimPlace)
        assertEquals(own, model.locations.location)
    }

    @Test
    fun theCurrentLocationOnZmanimEndsAnotherCity() {
        platform.locationAllowed = true
        val model = model().pastFirstRun()
        model.locations.foundPlace(brooklyn)
        model.pickingZmanimCity(jerusalem) {
            assertFalse(string(ZmanimRes.string.location_last_known) in texts(), "the current one has its own row")
            tap(string(ZmanimRes.string.place_use_current))
        }
        assertNull(model.zmanimPlace)
    }

    @Test
    fun theDefaultLocationOnZmanimEndsAnotherCityWithLocationOff() {
        val model = model().pastFirstRun()
        model.locations.chooseDefaultPlace(brooklyn)
        val title = string(ZmanimRes.string.location_default)
        model.pickingZmanimCity {
            assertFalse(title in texts(), "it is on show already")
            pressBack()
        }
        model.pickingZmanimCity(jerusalem) {
            assertTrue(title in texts())
            tap(checkNotNull(brooklyn.label))
        }
        assertNull(model.zmanimPlace)
        assertEquals(Location(brooklyn, LocationSource.CHOSEN), model.locations.location)
    }

    @Test
    fun theWayBackDoesNotComeInWhileThePageSlidesAway() {
        val model = model().pastFirstRun()
        model.locations.chooseDefaultPlace(brooklyn)
        model.pickingZmanimCity {
            model.showZmanimAt(jerusalem)
            model.pages.back()
            render(frames = 4)
            assertTrue(string(ZmanimRes.string.place_search_hint) in texts(), "still sliding")
            assertFalse(string(ZmanimRes.string.location_default) in texts())
        }
    }

    @Test
    fun theTravelQuestionWaitsUntilTheZmanimCityIsPicked() {
        val model = inLondon()
        val title = string(ZmanimRes.string.travel_title)
        model.pages.open(CardKind.ZMANIM_CITY)
        assertEquals(ask, model.onReturnIn(london.timeZone))
        drawingApp(model) {
            render()
            assertFalse(title in texts())
            model.pages.back()
            render()
            assertTrue(title in texts())
        }
    }

    @Test
    fun aLastKnownPlacePickedOnZmanimWithLocationOffIsNotAskedForAgain() {
        val model = locationTurnedOff()
        model.showZmanimAt(brooklyn)
        assertEquals(brooklyn, model.zmanimPlace)
    }

    @Test
    fun allowingLocationOnZmanimShowsWhereThePhoneIs() {
        val model = model().pastFirstRun()
        model.locations.chooseDefaultPlace(brooklyn)
        model.pickingZmanimCity(jerusalem) {
            tap(string(ZmanimRes.string.location_allow))
            platform.locationAllowed = true
            model.locations.foundPlace(miami)
            render()
        }
        assertNull(model.zmanimPlace)
        assertEquals(Location(miami, LocationSource.PHONE), model.locations.location)
    }

    @Test
    fun theLastKnownLocationIsTheFirstChoiceOnceLocationIsOff() {
        val model = locationTurnedOff()
        drawingApp(model) {
            assertTrue(string(ZmanimRes.string.location_last_known) in texts())
            tap(checkNotNull(brooklyn.label))
            assertFalse(string(ZmanimRes.string.where_title) in texts())
        }
        assertEquals(Location(brooklyn, LocationSource.CHOSEN), model.locations.location)
    }

    @Test
    fun pickingThePhonesPlaceOnceLocationIsAllowedAgainKeepsItThePhones() {
        val model = locationTurnedOff()
        platform.locationAllowed = true
        model.locations.chooseDefaultPlace(brooklyn)
        assertEquals(Location(brooklyn, LocationSource.PHONE), model.locations.location)
        assertFalse(model.placeNeeded)
    }

    @Test
    fun todayNamesTheCityOnlyToChangeItOnAnyDayWithLocationOff() {
        val model = model().pastFirstRun()
        val change = "${string(ZmanimRes.string.change_location)} · ${brooklyn.label}"

        /** On this day it shows with location off alone, under the lines, and opens the question. */
        fun shows(day: String) {
            platform.locationAllowed = true
            drawingApp(model) { assertTrue(texts().none { "Brooklyn" in it }, "location on, $day: ${texts()}") }
            platform.locationAllowed = false
            val lines =
                composed { keep ->
                    val said = checkNotNull(model.calendar.today(clock.now())).view.lines
                    keep(said.map { plainTerms(statusText(it, brooklyn.timeZone)) })
                }
            drawingApp(model) {
                val under = texts().dropWhile { it != change }
                assertTrue(under.isNotEmpty() && under.none { it in lines }, "$day: ${texts()}")
                assertTrue(texts().containsAll(lines), "$day: ${texts()}")
                assertEquals(1, texts().count { "Brooklyn" in it }, "$day: ${texts()}")
                tap(change)
                assertTrue(string(ZmanimRes.string.where_title) in texts())
            }
            model.pages.back()
        }
        shows("no entries")
        store.add(sampleSighting())
        clock.time = Instant.parse("2026-11-30T17:00:00Z")
        shows("niddah")
        store.entries.add(EntryType.HEFSEK, Instant.parse("2026-12-03T20:00:00Z"), brooklyn)
        clock.time = Instant.parse("2026-12-06T13:00:00Z")
        shows("the seven days")
        store.entries.add(EntryType.SHAILAH, clock.now(), brooklyn)
        shows("a shailah, with no city on its line")
    }

    /** Her times are for Brooklyn, and the phone's clock is on London's. */
    private fun inLondon(): AppModel {
        platform.timeZone = london.timeZone
        // Before London is on, so choosing Brooklyn here does not say she is still there.
        return AppModel(store.also { it.settings.putPlace(LocationSource.CHOSEN.setting, brooklyn) }, platform, clock)
            .pastFirstRun()
    }

    /** What the window shows once the app is back on a phone in [zone]. */
    private fun AppModel.onReturnIn(zone: TimeZone): Travel? {
        leaveApp()
        this@LocationTest.platform.timeZone = zone
        returnToApp()
        locations.checkTravel()
        return locations.travel
    }

    private val ask = Travel.Ask(london.timeZone, brooklyn)

    @Test
    fun londonAsksOnceUntilThePhoneIsInAnotherZone() {
        val model = inLondon()
        assertEquals(ask, model.onReturnIn(london.timeZone))
        model.locations.stayedInPlace()
        assertNull(model.locations.travel)
        assertNull(model.onReturnIn(london.timeZone))
        // Only New York's clocks have changed: an hour less between them, and still London.
        clock.time = Instant.parse("2027-03-20T12:00:00Z")
        assertNull(model.onReturnIn(london.timeZone))
        assertNull(model.onReturnIn(brooklyn.timeZone))
        assertEquals(ask, model.onReturnIn(london.timeZone))
    }

    @Test
    fun aCityChosenOnAnotherClockIsNotAskedAboutAgain() {
        val model = inLondon()
        assertEquals(ask, model.onReturnIn(london.timeZone))
        model.locations.chooseDefaultPlace(jerusalem)
        assertNull(model.locations.travel)
        assertNull(model.onReturnIn(london.timeZone))
        assertEquals(Travel.Ask(losAngeles.timeZone, jerusalem), model.onReturnIn(losAngeles.timeZone))
    }

    @Test
    fun aCityFromSettingsShowsOnlyACautionThatIsNew() {
        val model = inSevenDays()
        model.locations.chooseDefaultPlace(miami)
        assertNull(model.locations.travel, "the seven days end later there")
        model.locations.chooseDefaultPlace(jerusalem)
        assertEquals(Travel.Moved(jerusalem, cautioned = true), model.locations.travel)
        model.locations.sawTravel()
        model.locations.chooseDefaultPlace(london)
        assertNull(model.locations.travel, "the caution stood already, and she knows where she is")
    }

    @Test
    fun aCorrectedOrSavedEntryThatMovesHerShowsANewCaution() {
        val model = inSevenDays()
        model.bedikos.checkOff(BedikahSlot.OfDay(1))
        model.saves.correctPlace(jerusalem)
        assertEquals(Travel.Moved(jerusalem, cautioned = true), model.locations.travel, "corrected in the window")
        model.locations.sawTravel()
        model.locations.chooseDefaultPlace(brooklyn)
        assertNull(model.locations.travel)
        model.entry.press(Action.SIGHTING)
        model.entry.pickType(EntryType.BEDIKAH)
        model.entry.pickPlace(jerusalem)
        model.entry.submit()
        assertEquals(Travel.Moved(jerusalem, cautioned = true), model.locations.travel, "picked on the entry screen")
    }

    @Test
    fun aCityChosenFromTheQuestionReachesTheEntryMadeWhileItWaited() {
        val model = inSevenDays()
        platform.locationAllowed = true
        model.leaveApp()
        clock.advance(1.hours)
        platform.timeZone = jerusalem.timeZone
        model.returnToApp()
        model.bedikos.checkOff(BedikahSlot.OfDay(1))
        model.locations.checkTravel()
        assertEquals(Travel.Ask(jerusalem.timeZone, brooklyn), model.locations.travel)
        model.locations.chooseDefaultPlace(jerusalem)
        assertEquals(jerusalem, model.waiting.place)
    }

    @Test
    fun aCityChosenFromTheQuestionLeavesAnEntryOpenedBeforeSheLeft() {
        val model = inSevenDays()
        // Past midday on Sunday, when it is not asked about.
        clock.advance(5.hours)
        platform.locationAllowed = true
        model.entry.press(Action.SIGHTING)
        model.entry.pickType(EntryType.BEDIKAH)
        model.entry.pause()
        model.leaveApp()
        clock.advance(1.hours)
        platform.timeZone = jerusalem.timeZone
        model.returnToApp()
        model.entry.submit()
        model.locations.checkTravel()
        assertEquals(Travel.Ask(jerusalem.timeZone, brooklyn), model.locations.travel)
        model.locations.chooseDefaultPlace(jerusalem)
        assertEquals(brooklyn, model.waiting.place)
    }

    @Test
    fun aQuestionTheClocksNoLongerAskIsDropped() {
        val model = inLondon()
        assertEquals(ask, model.onReturnIn(london.timeZone))
        assertNull(model.onReturnIn(brooklyn.timeZone))
    }

    @Test
    fun nothingIsAskedDuringTheFirstRunNorBehindTheLockNorOnceSheLeft() {
        platform.timeZone = london.timeZone
        store.settings.putPlace(LocationSource.CHOSEN.setting, brooklyn)
        val model = model()
        model.locations.checkTravel()
        assertNull(model.locations.travel, "the first run")
        model.pastFirstRun().leaveApp()
        model.locations.checkTravel()
        assertNull(model.locations.travel, "in the background")
        model.setFlag(Flag.APP_LOCK, true)
        val locked = model()
        locked.locations.checkTravel()
        assertNull(locked.locations.travel, "locked")
        locked.unlock()
        locked.locations.checkTravel()
        assertEquals(ask, locked.locations.travel)
    }

    @Test
    fun thePhonesPlaceOnAnotherClockIsToldOnce() {
        val model = inLondon()
        model.locations.foundPlace(london)
        assertEquals(Travel.Moved(london, cautioned = false), model.locations.travel)
        model.locations.checkTravel()
        assertEquals(Travel.Moved(london, cautioned = false), model.locations.travel, "it waits to be read")
        model.locations.sawTravel()
        assertNull(model.locations.travel)
        model.locations.foundPlace(london)
        assertNull(model.locations.travel)
    }

    @Test
    fun aFirstLocationIsNotTravel() {
        val model = restoredPhone()
        model.locations.foundPlace(london)
        assertNull(model.locations.travel)
    }

    @Test
    fun aMoveInsideOneTimeZoneSaysNothing() {
        val model = model().pastFirstRun()
        model.locations.foundPlace(miami)
        assertNull(model.locations.travel)
    }

    @Test
    fun aPlaceFoundOnTheWayAndLeftUnreadIsReplacedByWhereSheIs() {
        val model = inSevenDays()
        model.locations.foundPlace(london)
        assertEquals(Travel.Moved(london, cautioned = true), model.locations.travel)
        model.locations.foundPlace(jerusalem)
        assertEquals(
            Travel.Moved(jerusalem, cautioned = true),
            model.locations.travel,
            "sooner than in Brooklyn, not than in London",
        )
        model.locations.foundPlace(brooklyn)
        assertNull(model.locations.travel, "she is where she was")
    }

    /** Day 3 of the seven days, in Brooklyn, no bedikah recorded: Today asks about it in place of any caution. */
    private fun inSevenDays(): AppModel {
        clock.time = Instant.parse("2026-12-06T13:00:00Z")
        store.add(sampleSeparation())
        return model().pastFirstRun()
    }

    @Test
    fun travelThatEndsTheSevenDaysSoonerAsksARavAndDropsTheGreeting() {
        val model = inSevenDays()
        val caution = plainTerms(string(Res.string.status_caution_seven_days_end_sooner_here))
        val greeting = string(ZmanimRes.string.moved_title, jerusalem.label!!)
        val follows = string(ZmanimRes.string.moved_plain, jerusalem.label!!)
        model.locations.foundPlace(jerusalem)
        assertEquals(Travel.Moved(jerusalem, cautioned = true), model.locations.travel)
        drawingApp(model) {
            assertTrue(follows in texts() && caution in texts(), "${texts()}")
            assertFalse(greeting in texts())
            render()
            tap(string(DesignRes.string.ok))
            assertFalse(follows in texts())
        }
        // From Jerusalem to London nothing new is raised: the caution stood already.
        model.locations.foundPlace(london)
        assertEquals(Travel.Moved(london, cautioned = false), model.locations.travel)
        drawingApp(model) {
            assertTrue(string(ZmanimRes.string.moved_title, london.label!!) in texts(), "${texts()}")
            assertTrue(string(ZmanimRes.string.moved_plain, london.label!!) in texts())
        }
    }

    @Test
    fun aCityChosenFromTheQuestionSpeaksOnlyOfARav() {
        val model = inSevenDays()
        assertEquals(Travel.Ask(jerusalem.timeZone, brooklyn), model.onReturnIn(jerusalem.timeZone))
        model.locations.chooseDefaultPlace(jerusalem)
        assertEquals(Travel.Moved(jerusalem, cautioned = true), model.locations.travel)
        // The phone then finds the city she chose: the same window, still unread.
        platform.locationAllowed = true
        model.locations.foundPlace(jerusalem)
        assertEquals(Travel.Moved(jerusalem, cautioned = true), model.locations.travel)
    }

    @Test
    fun updatingTheLocationFromTheQuestionShowsOneWindow() {
        val model = inLondon()
        val title = string(ZmanimRes.string.travel_title)
        val greeting = string(ZmanimRes.string.moved_title, london.label!!)
        drawingApp(model) {
            render()
            tap(string(ZmanimRes.string.travel_update))
            assertTrue(string(ZmanimRes.string.where_title) in texts())
            assertFalse(title in texts())
            tap(string(ZmanimRes.string.location_allow))
            platform.locationAllowed = true
            model.locations.foundPlace(london)
            render()
            assertTrue(greeting in texts(), "${texts()}")
            tap(string(DesignRes.string.ok))
            assertFalse(title in texts() || greeting in texts())
        }
        assertNull(model.locations.travel)
    }

    @Test
    fun theCurrentLocationFromTheQuestionIsLookedUpAgain() {
        platform.locationAllowed = true
        platform.timeZone = brooklyn.timeZone
        val model = model().pastFirstRun()
        model.locations.foundPlace(brooklyn)
        assertEquals(ask, model.onReturnIn(london.timeZone))
        model.pages.open(CardKind.WHERE)
        drawingApp(model) {
            tap(string(ZmanimRes.string.place_use_current))
            assertEquals(ask, model.locations.travel, "the place found before the trip is not taken")
            model.locations.foundPlace(london)
            render()
            assertFalse(string(ZmanimRes.string.where_title) in texts())
        }
        assertEquals(Travel.Moved(london, cautioned = false), model.locations.travel)
    }

    /** What she taps with [row] on "Where are you?" is still picked, once found, after the screen is recreated. */
    private fun waitsThroughARecreation(
        model: AppModel,
        row: String,
    ) {
        model.pages.open(CardKind.WHERE)
        val title = string(ZmanimRes.string.where_title)
        val saved =
            drawingApp(model) {
                tap(row)
                assertTrue(title in texts())
                save()
            }
        platform.locationAllowed = true
        drawingApp(model, restored = saved) {
            assertTrue(title in texts())
            model.locations.foundPlace(london)
            render()
            assertFalse(title in texts())
        }
        assertEquals(Location(london, LocationSource.PHONE), model.locations.location)
    }

    @Test
    fun allowingLocationIsWaitedForThroughARecreatedScreen() =
        waitsThroughARecreation(model().pastFirstRun(), string(ZmanimRes.string.location_allow))

    @Test
    fun soIsTheCurrentLocationAskedForFromTheQuestion() {
        platform.locationAllowed = true
        platform.timeZone = brooklyn.timeZone
        val model = model().pastFirstRun()
        model.locations.foundPlace(brooklyn)
        assertEquals(ask, model.onReturnIn(london.timeZone))
        waitsThroughARecreation(model, string(ZmanimRes.string.place_use_current))
    }

    /** Asked in Jerusalem, her place Brooklyn as the phone found it, she taps "Use current location"; [then] follows. */
    private fun lookingAgain(then: AppScene.(AppModel) -> Unit): AppModel {
        platform.locationAllowed = true
        val model = inSevenDays()
        model.locations.foundPlace(brooklyn)
        assertEquals(Travel.Ask(jerusalem.timeZone, brooklyn), model.onReturnIn(jerusalem.timeZone))
        model.pages.open(CardKind.WHERE)
        drawingApp(model) {
            assertEquals(1, texts().count { it == brooklyn.label }, "among the recent ones, not on the row")
            // Reported before her tap: not what she asked for.
            model.locations.foundPlace(brooklyn)
            render()
            tap(string(ZmanimRes.string.place_use_current))
            assertTrue(string(ZmanimRes.string.where_title) in texts())
            then(model)
            assertFalse(string(ZmanimRes.string.where_title) in texts())
        }
        return model
    }

    @Test
    fun theSamePlaceReportedAgainAfterHerTapIsTaken() {
        val model =
            lookingAgain {
                it.locations.foundPlace(brooklyn)
                render()
            }
        assertEquals(Location(brooklyn, LocationSource.PHONE), model.locations.location)
        assertNull(model.locations.travel)
        assertNull(model.onReturnIn(jerusalem.timeZone), "the zone is remembered")
        model.locations.foundPlace(jerusalem)
        assertEquals(Travel.Moved(jerusalem, cautioned = true), model.locations.travel, "a later fix replaces it")
    }

    @Test
    fun aPlaceOffThePhonesClockAfterHerTapIsTaken() {
        val model =
            lookingAgain {
                it.locations.foundPlace(london)
                render()
            }
        assertEquals(Location(london, LocationSource.PHONE), model.locations.location)
        assertEquals(Travel.Moved(london, cautioned = true), model.locations.travel)
        model.locations.sawTravel()
        assertNull(model.onReturnIn(jerusalem.timeZone), "the zone is remembered")
    }

    @Test
    fun aStopOnTheWayIsAskedAboutWhenTheWaitEnds() {
        platform.locationAllowed = true
        platform.timeZone = jerusalem.timeZone
        val model = inSevenDays()
        val waits = UnconfinedTestDispatcher()
        drawingApp(model, waits = waits) {
            model.locations.foundPlace(london)
            render()
            assertNull(model.locations.travel, "the phone is not on London's clock")
            waits.advance(10.seconds)
            render()
            assertEquals(Travel.Ask(jerusalem.timeZone, london), model.locations.travel)
            tap(string(ZmanimRes.string.travel_still, london.label!!))
            assertEquals(Travel.Moved(london, cautioned = true), model.locations.travel, "sooner than in Brooklyn")
        }
    }

    @Test
    fun aStopReportedAfterTheWaitIsAskedAboutAtOnce() {
        platform.locationAllowed = true
        platform.timeZone = brooklyn.timeZone
        val model = inSevenDays()
        model.locations.foundPlace(brooklyn)
        val waits = UnconfinedTestDispatcher()
        drawingApp(model, waits = waits) {
            waits.advance(10.seconds)
            render()
            assertNull(model.locations.travel)
            model.locations.foundPlace(london)
            render()
            assertEquals(Travel.Ask(brooklyn.timeZone, london), model.locations.travel)
        }
    }

    /** Asked in Jerusalem, where the phone still reports Brooklyn, she picked Jerusalem. */
    private fun pickedJerusalem(): AppModel {
        platform.locationAllowed = true
        val model = model().pastFirstRun()
        model.locations.foundPlace(brooklyn)
        assertEquals(Travel.Ask(jerusalem.timeZone, brooklyn), model.onReturnIn(jerusalem.timeZone))
        model.locations.chooseDefaultPlace(jerusalem)
        return model
    }

    @Test
    fun anOldPlaceDoesNotReplaceTheCityShePicked() {
        val model = pickedJerusalem()
        repeat(3) {
            model.locations.foundPlace(brooklyn)
            assertNull(model.onReturnIn(jerusalem.timeZone))
            assertEquals(Location(jerusalem, LocationSource.CHOSEN), model.locations.location)
        }
        model.locations.foundPlace(helsinki)
        assertEquals(Location(helsinki, LocationSource.PHONE), model.locations.location, "on the phone's clock")
    }

    @Test
    fun anOldPlaceDoesNotReachAnEntryMadeInTheCityShePicked() {
        val model = pickedJerusalem()
        model.returnToApp()
        model.entry.press(Action.SIGHTING)
        model.locations.foundPlace(brooklyn)
        assertEquals(jerusalem, model.entry.draft?.place)
        model.entry.submit()
        model.locations.foundPlace(brooklyn)
        assertEquals(jerusalem, model.waiting.place)
        model.locations.foundPlace(helsinki)
        assertEquals(helsinki, model.waiting.place, "on the phone's clock")
    }

    @Test
    fun thePhonesPlaceIsStillTakenWhenSheAsksForIt() {
        val model = pickedJerusalem()
        model.pages.open(CardKind.WHERE)
        drawingApp(model) {
            tap(string(ZmanimRes.string.place_use_current))
            model.locations.foundPlace(london)
            render()
            assertFalse(string(ZmanimRes.string.where_title) in texts())
        }
        assertEquals(london, model.calendar.place())
    }

    @Test
    fun aQuestionAboutAPlaceNoLongerHersIsDroppedWhileSheIsAway() {
        val model = pickedJerusalem()
        val question = Travel.Ask(losAngeles.timeZone, jerusalem)
        assertEquals(question, model.onReturnIn(losAngeles.timeZone))
        model.leaveApp()
        model.locations.foundPlace(london)
        assertNull(model.locations.travel)
        model.returnToApp()
        model.locations.checkTravel()
        assertEquals(question.copy(place = london), model.locations.travel)
    }

    @Test
    fun aStopLeftUnreadIsAskedAboutOnTheNextReturn() {
        platform.timeZone = london.timeZone
        val model = inSevenDays()
        model.locations.foundPlace(london)
        assertEquals(Travel.Moved(london, cautioned = true), model.locations.travel)
        assertEquals(Travel.Ask(jerusalem.timeZone, london), model.onReturnIn(jerusalem.timeZone))
        model.locations.stayedInPlace()
        assertEquals(Travel.Moved(london, cautioned = true), model.locations.travel)
        assertEquals(
            Travel.Moved(london, cautioned = true),
            model.onReturnIn(jerusalem.timeZone),
            "it waits to be read",
        )
    }

    @Test
    fun sayingSheStayedDoesNotSilenceAnotherPlaceThePhoneFinds() {
        val model = inLondon()
        model.onReturnIn(london.timeZone)
        model.locations.stayedInPlace()
        model.locations.foundPlace(jerusalem)
        assertNull(model.locations.travel)
        assertEquals(Travel.Ask(london.timeZone, jerusalem), model.onReturnIn(london.timeZone))
    }

    @Test
    fun aCityIsKeptOnlyWithAllThatFollowsFromIt() {
        model().pastFirstRun()
        platform.timeZone = jerusalem.timeZone

        fun kept() = store.settings.place(LocationSource.CHOSEN.setting)
        val arrivals =
            listOf<AppModel.() -> Unit>({ locations.foundPlace(london) }, { locations.chooseDefaultPlace(london) })
        for (arrival in arrivals) {
            val stopping = TestClock(clock.time)
            val model = AppModel(store, platform, stopping)
            // The app stops at its first look at the time once the city is written.
            stopping.beforeRead = { check(kept() == brooklyn) { "Stopped" } }
            assertFailsWith<IllegalStateException> { model.arrival() }
            assertEquals(brooklyn, kept())
        }
    }

    @Test
    fun theCautionShowsWhenTheClocksPartOnlyLaterInTheSevenDays() {
        // One clock until Los Angeles leaves summer time on 1 November; day 7 is the 3rd.
        val phoenix = Place(33.4484, -112.0740, "America/Phoenix", label = "Phoenix")
        val synthetic =
            History(losAngeles).apply {
                sighting("2026-10-22T10:00")
                hefsek("2026-10-27T15:00")
            }
        clock.time = synthetic.at("2026-10-29T10:00")
        platform.timeZone = phoenix.timeZone
        store.add(synthetic)
        val model = model().pastFirstRun()
        model.locations.chooseDefaultPlace(losAngeles)
        model.locations.foundPlace(phoenix)
        assertEquals(Travel.Moved(phoenix, cautioned = true), model.locations.travel)
    }

    @Test
    fun withLocationOnTheQuestionWaitsForThePhonesPlace() {
        platform.locationAllowed = true
        val model = inLondon()
        val waits = UnconfinedTestDispatcher()
        val title = string(ZmanimRes.string.travel_title)
        drawingApp(model, waits = waits) {
            waits.advance(9.seconds)
            render()
            assertFalse(title in texts(), "too soon")
            waits.advance(1.seconds)
            render()
            assertTrue(title in texts())
            tap(string(ZmanimRes.string.travel_still, brooklyn.label!!))
            assertFalse(title in texts())
        }
    }

    @Test
    fun aQuestionLeftOpenGoesAtOnceWhenSheReturnsOnHerOwnClock() {
        platform.locationAllowed = true
        val model = inLondon()
        assertEquals(ask, model.onReturnIn(london.timeZone))
        val title = string(ZmanimRes.string.travel_title)

        /** Whether the question shows as she returns on the clock of [zone], before the phone had time to find her. */
        fun asksOnReturnIn(zone: TimeZone): Boolean =
            drawingApp(model) {
                model.leaveApp()
                platform.timeZone = zone
                model.returnToApp()
                render()
                title in texts()
            }
        assertTrue(asksOnReturnIn(london.timeZone), "still on another clock")
        assertFalse(asksOnReturnIn(brooklyn.timeZone))
    }

    @Test
    fun leavingTheAppEndsTheWait() {
        platform.locationAllowed = true
        val model = inLondon()
        val waits = UnconfinedTestDispatcher()
        drawingApp(model, waits = waits) {
            waits.advance(9.seconds)
            // Nothing is drawn while she is away, as on an iPhone.
            model.leaveApp()
            clock.advance(5.seconds)
            model.returnToApp()
            render()
            waits.advance(9.seconds)
            render()
            assertNull(model.locations.travel, "a new return waits its own ten seconds")
            model.leaveApp()
            waits.advance(10.seconds)
            assertNull(model.locations.travel, "she is away")
        }
    }

    @Test
    fun anOldPlaceFromThePhoneDoesNotSilenceTheQuestion() {
        platform.locationAllowed = true
        val model = inLondon()
        val waits = UnconfinedTestDispatcher()
        drawingApp(model, waits = waits) {
            waits.advance(5.seconds)
            model.locations.foundPlace(brooklyn)
            render()
            waits.advance(5.seconds)
            render()
            assertEquals(ask, model.locations.travel)
            model.locations.foundPlace(brooklyn)
            assertEquals(ask, model.locations.travel, "reported again")
            model.locations.foundPlace(miami)
            assertEquals(
                Travel.Ask(london.timeZone, miami),
                model.locations.travel,
                "another old place on Brooklyn's clock",
            )
        }
    }

    @Test
    fun theRightPlaceFromThePhoneMeansNoQuestion() {
        platform.locationAllowed = true
        val model = inLondon()
        val waits = UnconfinedTestDispatcher()
        drawingApp(model, waits = waits) {
            model.locations.foundPlace(london)
            render()
            tap(string(DesignRes.string.ok))
            waits.advance(10.seconds)
            render()
            assertNull(model.locations.travel)
        }
    }

    @Test
    fun theTravelWindowComesBeforeAWaitingEntry() {
        val model = inLondon()
        model.bedikos.checkOff(BedikahSlot.OfDay(1))
        val travel = string(ZmanimRes.string.travel_title)
        val saved = string(Res.string.saved_title)
        drawingApp(model) {
            assertTrue(travel in texts() && saved !in texts(), "${texts()}")
            render()
            tap(string(ZmanimRes.string.travel_still, brooklyn.label!!))
            assertTrue(saved in texts() && travel !in texts(), "${texts()}")
        }
    }

    @Test
    fun theTravelWindowWaitsBehindTheAppLock() {
        inLondon().setFlag(Flag.APP_LOCK, true)
        val model = model()
        val title = string(ZmanimRes.string.travel_title)
        drawingApp(model) {
            assertFalse(title in texts())
            model.unlock()
            render()
            assertTrue(title in texts())
        }
    }

    @Test
    fun whereSheSaidSheStayedNeverLeavesThePhone() {
        val model = inLondon()
        model.onReturnIn(london.timeZone)
        model.locations.stayedInPlace()
        assertEquals(london.tzId, store.settings.text(PlaceSetting.STAYED_IN_ZONE))
    }

    private val windows =
        mapOf(
            "ask" to ask,
            "moved" to Travel.Moved(london, cautioned = false),
            "ask-rav" to Travel.Moved(jerusalem, cautioned = true),
        )

    @Test
    fun aSavedEntryOrTravelToAPlaceWithNoNameShowsItsCoordinates() {
        val model = inSevenDays()
        val unnamed = brooklyn.copy(label = null)
        val bedikah = store.entries.add(EntryType.BEDIKAH, clock.now(), unnamed, slot = BedikahSlot.OfDay(1))
        store.entries.add(EntryType.SHAILAH, clock.now(), unnamed)
        store.entries.delete(store.entries.add(EntryType.SIGHTING, clock.now(), unnamed).id)
        val day = checkNotNull(model.calendar.day(brooklyn.dateOf(clock.now())))
        val coordinates = composed { keep -> keep(placeLabel(unnamed)) }
        val current = string(ZmanimRes.string.place_current)

        fun named(
            where: String,
            texts: List<String>,
        ) = assertTrue(texts.any { coordinates in it } && texts.none { current in it }, "$where: $texts")
        val missed = day.copy(entries = listOf(bedikah.copy(type = EntryType.MISSED_BEDIKAH)), bedikos = emptyList())
        mapOf<String, @Composable () -> Unit>(
            "the day card" to { DayCardContent(day, {}, {}, {}) },
            "a missed day" to { DayCardContent(missed, {}, {}, {}) },
            "the week" to { BedikahWeekScreen(model.bedikos.bedikahDays(), { _, _ -> }, {}, {}) },
            "the shailos" to {
                ShailahListScreen(model.shailahs.openShailahs(), { _, _ -> null }, {}, { _, _ -> }, {}, here = brooklyn)
            },
            "recently deleted" to { Column { RecentlyDeleted(model) } },
            "the question" to { Shown(Travel.Ask(london.timeZone, unnamed)) },
            "the greeting" to { Shown(Travel.Moved(unnamed, cautioned = false)) },
        ).forEach { (where, page) -> named(where, textsDrawn(content = page)) }
        model.entry.openEntry(bedikah.id)
        drawingApp(model) { named("the entry screen", texts()) }
        model.entry.submit()
        drawingApp(model) { named("the confirmation", texts()) }
    }

    @Test
    fun theWarningTriangleShowsOnlyWhenSheHasSomethingToDo() {
        inEveryLanguage { suffix, rtl ->
            for ((name, travel) in windows) {
                // Drawn once the window has faded in.
                lightAndDark("travel-$name-$suffix", rtl, frames = SETTLING_FRAMES, read = { palette, bitmap ->
                    assertEquals(name != "moved", bitmap.shows(palette.warning), "$name in $suffix")
                }) { Shown(travel) }
            }
        }
    }

    @Test
    fun theTriangleIsNotReadAloud() {
        val said = nodesDrawn(content = { Shown(ask) }, read = ::descriptionsOf)
        assertEquals(emptyList(), said)
    }

    @Test
    fun theTravelWindowIsWholeOrAScrollAwayInEveryWindow() =
        wholeInEveryWindow("travel", windows.mapValues { (_, travel) -> { Shown(travel) } })

    @Test
    fun theLastButtonIsReachedByScrollingOnTheSmallestPhoneOnItsSide() {
        var stayed = false
        val small = TestWindow.TINY_SIDE
        val dialog = @Composable {
            TravelDialog(
                ask,
                caution = {},
                onUpdate = {},
                onStayed = { stayed = true },
                onSeen = {},
            )
        }
        whileComposed(small.width, small.height, Density(1f, LARGEST_FONT), content = dialog) { scene ->
            val time = scene.settle(0)
            scene.scrollToFoot()
            val scrolled = scene.settle(time)
            val still = string(ZmanimRes.string.travel_still, brooklyn.label!!)
            scene.tapText(still, scrolled)
        }
        assertTrue(stayed)
    }

    @Composable
    private fun Shown(travel: Travel) =
        TravelDialog(travel, { TravelCaution(it) }, onUpdate = {}, onStayed = {}, onSeen = {})

    @Test
    fun theFirstRunIsNotInterruptedToAskWhereSheIs() {
        assertFalse(model().placeNeeded)
    }
}
