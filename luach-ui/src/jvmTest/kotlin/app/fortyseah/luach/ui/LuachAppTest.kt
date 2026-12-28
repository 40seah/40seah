package app.fortyseah.luach.ui

import app.fortyseah.calendar.ui.res.day_next
import app.fortyseah.design.res.setup_continue
import app.fortyseah.design.res.tab_today
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.place_remove
import app.fortyseah.luach.ui.res.places_saved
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
import app.fortyseah.screenkit.string
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.helsinki
import app.fortyseah.testing.TestPlaces.london
import app.fortyseah.zmanim.ui.res.change_location
import app.fortyseah.zmanim.ui.res.tab_zmanim
import app.fortyseah.zmanim.ui.res.where_title
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import app.fortyseah.calendar.ui.res.Res as CalendarRes
import app.fortyseah.design.res.Res as DesignRes
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** The app on screen, worked by taps. */
class LuachAppTest {
    private val savedLocale = Locale.getDefault()

    @BeforeTest
    fun startInEnglish() = Locale.setDefault(Locale.ENGLISH)

    @AfterTest
    fun restoreLocale() = Locale.setDefault(savedLocale)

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
            tapIcon(string(ZmanimRes.string.change_location))
            assertTrue(string(Res.string.places_saved) in texts())
            tap(london.label!!)
            assertEquals(london, model.locations.place)
            assertFalse(string(Res.string.places_saved) in texts(), "the page closes")

            tapIcon(string(ZmanimRes.string.change_location))
            tapIcon(string(Res.string.place_remove, brooklyn.label!!))
            assertFalse(brooklyn.label!! in texts())
        }
        assertEquals(listOf(london), model.savedPlaces())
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
