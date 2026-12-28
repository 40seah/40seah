package app.fortyseah.luach.ui

import app.fortyseah.calendar.ui.res.day_next
import app.fortyseah.design.res.cancel
import app.fortyseah.design.res.remove
import app.fortyseah.design.res.setup_continue
import app.fortyseah.design.res.tab_today
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.place_remove
import app.fortyseah.luach.ui.res.places_saved
import app.fortyseah.luach.ui.res.settings_place
import app.fortyseah.luach.ui.res.siddur_soon
import app.fortyseah.luach.ui.res.sun_never_dark
import app.fortyseah.luach.ui.res.tab_luach
import app.fortyseah.luach.ui.res.tab_siddur
import app.fortyseah.luach.ui.res.time_left_hours
import app.fortyseah.luach.ui.res.time_left_in
import app.fortyseah.luach.ui.res.time_left_minutes
import app.fortyseah.luach.ui.res.zmanim_passed
import app.fortyseah.luach.ui.res.zmanim_time_left
import app.fortyseah.luach.ui.res.zmanim_tomorrow
import app.fortyseah.luach.ui.theme.luachPalette
import app.fortyseah.screenkit.AppScene
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.string
import app.fortyseah.shell.res.whats_new_in
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.fairbanks
import app.fortyseah.testing.TestPlaces.helsinki
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.TestPlaces.london
import app.fortyseah.zmanim.ui.res.location_allow
import app.fortyseah.zmanim.ui.res.place_use_current
import app.fortyseah.zmanim.ui.res.tab_zmanim
import app.fortyseah.zmanim.ui.res.travel_title
import app.fortyseah.zmanim.ui.res.travel_update
import app.fortyseah.zmanim.ui.res.where_title
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import app.fortyseah.calendar.ui.res.Res as CalendarRes
import app.fortyseah.design.res.Res as DesignRes
import app.fortyseah.shell.res.Res as ShellRes
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** The app on screen, worked by taps. */
class LuachAppTest : ScreenshotTests(::luachPalette) {
    private val app = TestApp()

    @Test
    fun theFirstRunAsksTheLanguageAndThePlaceAndOpensTheZmanim() {
        val model = app.open()
        onScreen(model) {
            tap(string(DesignRes.string.setup_continue))
            assertTrue(string(ZmanimRes.string.where_title) in texts())
            model.pickPlace(brooklyn)
            render()
            assertTrue("Shkiah" in texts(), "his place's times show that it is right: ${texts()}")
            tap(string(DesignRes.string.setup_continue))
            assertTrue(brooklyn.label!! in texts())
            assertTrue(string(DesignRes.string.tab_today) in texts())
        }
        assertFalse(app.open().settingUp)
    }

    @Test
    fun whatPassedTodayIsOneLineThatOpens() =
        onScreen(app.openAt()) {
            // At 11:20 alos, netz, shema and tefillah are over: 5:46, 7:19, 9:38 and 10:25.
            val passed = string(Res.string.zmanim_passed, "4")
            assertTrue(passed in texts(), "${texts()}")
            assertFalse("Netz hachamah" in texts())
            tap(passed)
            assertTrue("Netz hachamah" in texts())
        }

    @Test
    fun theNextZmanSaysHowLongIsLeft() =
        onScreen(app.openAt()) {
            val left = string(Res.string.time_left_minutes, "37")
            assertEquals(1, texts().count { it == string(Res.string.time_left_in, left) }, "${texts()}")
            assertFalse(string(Res.string.time_left_hours, "5", "15") in texts())

            tapIcon(string(Res.string.zmanim_time_left))
            assertTrue(left in texts(), "${texts()}")
            assertTrue(texts().any { it.startsWith("5 h") }, "every time is the time left: ${texts()}")
        }

    @Test
    fun tomorrowsZmanimAreOneTapAwayAndNoneHasPassed() =
        onScreen(app.openAt()) {
            tap(string(Res.string.zmanim_tomorrow))
            assertTrue("Alos hashachar" in texts())
            tapIcon(string(CalendarRes.string.day_next))
            assertTrue("Alos hashachar" in texts())
            tap(string(DesignRes.string.tab_today))
            assertFalse("Alos hashachar" in texts(), "over by now, and folded")
        }

    @Test
    fun aSavedCityIsOneTapAway() {
        val model = app.openAt(london).apply { pickPlace(brooklyn) }
        onScreen(model) {
            tapIcon(string(Res.string.settings_place))
            assertTrue(string(Res.string.places_saved) in texts())
            tap(london.label!!)
            assertEquals(london, model.locations.place)
            assertFalse(string(Res.string.places_saved) in texts(), "the page closes")

            tapIcon(string(Res.string.settings_place))
            assertFalse(string(Res.string.place_remove, london.label!!) in icons(), "the times are for it")
            tapIcon(string(Res.string.place_remove, brooklyn.label!!))
            tap(string(DesignRes.string.cancel))
            assertTrue(brooklyn.label!! in texts())
            tapIcon(string(Res.string.place_remove, brooklyn.label!!))
            tap(string(DesignRes.string.remove))
            assertFalse(brooklyn.label!! in texts())
        }
        assertEquals(listOf(london), model.savedPlaces())
    }

    @Test
    fun theFirstRunFindsHimOnceHeAllowsIt() {
        app.phone.canChooseLanguage = false
        val model = app.open()
        app.phone.onRequest = {
            app.phone.locationAllowed = true
            model.locations.foundPlace(brooklyn)
        }
        onScreen(model) {
            tap(string(ZmanimRes.string.location_allow))
            assertTrue("Shkiah" in texts(), "${texts()}")
        }
        assertEquals(true, model.locations.followsPhone)
        assertEquals(emptyList(), model.savedPlaces())
    }

    @Test
    fun withLocationTurnedOffHeIsAskedWhereHeIs() {
        app.phone.locationAllowed = true
        val model = app.openAt().apply { followPhone(london) }
        app.phone.locationAllowed = false
        model.returnToApp()
        onScreen(model) {
            assertTrue(string(ZmanimRes.string.where_title) in texts())
            tap(brooklyn.label!!)
            assertTrue(string(Res.string.zmanim_tomorrow) in texts())
        }
        assertEquals(brooklyn, model.locations.place)
    }

    @Test
    fun onAnotherClockHeIsAskedWhereHeIsAndNotDuringTheFirstRun() {
        app.phone.timeZone = london.timeZone
        onScreen(app.open()) { assertFalse(string(ZmanimRes.string.travel_title) in texts()) }
        val model = app.openAt()
        // The first city he picked answered it.
        onScreen(model) { assertFalse(string(ZmanimRes.string.travel_title) in texts()) }
        app.phone.timeZone = jerusalem.timeZone
        onScreen(model) {
            assertTrue(string(ZmanimRes.string.travel_title) in texts())
            tap(string(ZmanimRes.string.travel_update))
            assertTrue(string(Res.string.places_saved) in texts())
        }
    }

    @Test
    fun afterAnUpdateWhatIsNewComesUpOnce() {
        val running = app.phone.appVersion
        app.phone.appVersion = "0.1.0"
        app.openAt()
        app.phone.appVersion = running
        val title = string(ShellRes.string.whats_new_in, running)
        val model = app.open()
        onScreen(model) {
            assertTrue(title in texts(), "${texts()}")
            model.sawWhatsNew()
            render()
            assertFalse(title in texts())
        }
        onScreen(app.open()) { assertFalse(title in texts()) }
    }

    @Test
    fun hisTimesFollowThePhoneOnceHePicksWhereHeIs() {
        app.phone.locationAllowed = true
        val model = app.openAt(jerusalem)
        app.phone.onRequest = { model.locations.foundPlace(brooklyn) }
        val current = string(ZmanimRes.string.place_use_current)
        onScreen(model) {
            tapIcon(string(Res.string.settings_place))
            assertTrue(isChosen(jerusalem.label!!))
            assertFalse(isChosen(current))
            tap(current)
            assertEquals(brooklyn, model.locations.place)
            tapIcon(string(Res.string.settings_place))
            assertTrue(isChosen(current))
            assertFalse(isChosen(jerusalem.label!!))
        }
        assertEquals(listOf(jerusalem), model.savedPlaces(), "where he is now is not a city he saved")
    }

    @Test
    fun leftOnTomorrowItOpensTheNextMorningOnToday() {
        val model = app.openAt()
        onScreen(model) {
            tap(string(Res.string.zmanim_tomorrow))
            assertOnShow("Tue, Dec 29")
            model.leaveApp()
            render()
            app.clock.advance(1.days)
            model.returnToApp()
            render()
            assertOnShow("Tue, Dec 29")
        }
    }

    @Test
    fun onASmallPhoneOnItsSideTheHeadScrollsAwayWithTheTimes() {
        val place = brooklyn.label!!
        val scrolled =
            listOf(TestWindow.PHONE, TestWindow.SMALL_SIDE).map { window ->
                onScreen(app.openAt(), window) {
                    val before = down(place)!!
                    scrollPageBy(100f)
                    before - down(place)!!
                }
            }
        assertEquals(listOf(0f, 100f), scrolled)
    }

    @Test
    fun twoQuickTapsOnTheArrowGoTwoDaysOn() =
        onScreen(app.openAt()) {
            doubleTapIcon(string(CalendarRes.string.day_next))
            assertOnShow("Wed, Dec 30")
        }

    /** The page headed [date] is the one on screen, not one the pager keeps beside it. */
    private fun AppScene.assertOnShow(date: String) = assertTrue(across(date)!! in 0f..100f, "${across(date)}")

    @Test
    fun aTimeThatIsNotOnTheDaysOwnDateSaysWhichItIsOn() {
        onScreen(TestApp("2027-06-21T10:00").openAt(fairbanks)) {
            val dated = texts().count { it == "Tue, Jun 22" }
            assertEquals(3, dated, "shkiah, chatzos halaylah and tzeis: ${texts()}")
        }
    }

    @Test
    fun theFirstRunShowsWhenShabbosEnds() =
        onScreen(TestApp("2026-12-26T21:00").open().apply { pickPlace(brooklyn) }) {
            tap(string(DesignRes.string.setup_continue))
            assertTrue("Havdalah" in texts(), "${texts()}")
        }

    @Test
    fun aDayTappedInTheMonthShowsItsZmanim() =
        onScreen(app.openAt()) {
            tap(string(Res.string.tab_luach))
            tap("25")
            assertTrue("Hadlakas neiros" in texts(), "25 December 2026 is a Friday: ${texts()}")
        }

    @Test
    fun theSiddurIsStillToCome() =
        onScreen(app.openAt()) {
            tap(string(Res.string.tab_siddur))
            assertTrue(string(Res.string.siddur_soon) in texts())
            tap(string(ZmanimRes.string.tab_zmanim))
            assertTrue("Shkiah" in texts())
        }

    @Test
    fun whereItIsNotDarkAllNightTheDaySaysSo() =
        onScreen(TestApp("2027-06-21T10:00").openAt(helsinki)) {
            assertTrue(string(Res.string.sun_never_dark) in texts(), "${texts()}")
        }
}
