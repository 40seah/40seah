package app.fortyseah.luach.ui

import app.fortyseah.luach.ui.model.STARTING_SHITOS
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.TestPlaces.london
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ui.model.title
import app.fortyseah.zmanim.ui.place.LocationSource
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LuachModelTest {
    private val app = TestApp()

    @Test
    fun theFirstRunIsOverForGood() {
        val model = app.open()
        assertTrue(model.settingUp)
        model.pickPlace(brooklyn)
        model.endSetup()
        assertFalse(model.settingUp)
        assertFalse(app.open().settingUp)
    }

    @Test
    fun aNewPhoneHasNothingNewAndAnUpdatedOneIsToldOnce() {
        val model = app.openAt()
        assertNull(model.whatsNew())
        app.phone.appVersion = "0.1.2"
        val updated = app.open()
        assertNotNull(updated.whatsNew())
        updated.sawWhatsNew()
        assertNull(app.open().whatsNew())
    }

    @Test
    fun theCitiesHePickedAreKeptToSwitchBetween() {
        val model = app.openAt(brooklyn)
        model.pickPlace(london)
        model.pickPlace(brooklyn)
        assertEquals(listOf(brooklyn, london), app.open().savedPlaces())
        assertEquals(brooklyn, model.locations.place)

        model.removePlace(london)
        assertEquals(listOf(brooklyn), app.open().savedPlaces())
    }

    @Test
    fun aCityHePickedStaysWhenThePhoneFindsHimElsewhere() {
        val model = app.openAt(jerusalem)
        app.phone.locationAllowed = true
        model.locations.foundPlace(brooklyn)
        assertEquals(jerusalem, model.locations.place)

        model.pickPlace(brooklyn)
        assertEquals(LocationSource.PHONE, model.locations.location?.source)
        assertEquals(listOf(jerusalem), model.savedPlaces(), "where the phone is needs no saving")
    }

    @Test
    fun theDayStartsWithTheGrasTimes() {
        val rows = app.openAt().let { it.zmanim(LocalDate(2026, 12, 28), brooklyn).rows }
        // Every one that starts on, but for those of Erev Pesach, Shabbos and the moon.
        val shown =
            listOf(LuachZman.DAWN.title, Zman.SUNRISE.title, LuachZman.LATEST_SHEMA.title) +
                listOf(LuachZman.LATEST_SHACHARIS.title, LuachZman.MIDDAY.title, LuachZman.MINCHA_GEDOLAH.title) +
                listOf(LuachZman.MINCHA_KETANAH.title, LuachZman.PLAG_HAMINCHA.title, Zman.SUNSET.title) +
                listOf(Zman.NIGHTFALL.title, LuachZman.MIDNIGHT.title)
        assertEquals(shown, rows.map { it.title })
        assertTrue(STARTING_SHITOS.values.all { it.size == 1 })
    }

    @Test
    fun closingACardTwiceStaysOnItsTab() {
        val model = app.openAt()
        model.selectTab(LuachTab.SETTINGS)
        model.pages.push(LuachPage.Card.PLACE)
        repeat(2) { model.pages.closeOnTop(LuachPage.Card.PLACE) }
        assertEquals(LuachPage.Home(LuachTab.SETTINGS), model.pages.pages.last())
    }
}
