package app.fortyseah.luach.ui

import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.helsinki
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.TestPlaces.london
import app.fortyseah.testing.TestPlaces.tromso
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ui.model.title
import app.fortyseah.zmanim.ui.place.LocationSource
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LuachModelTest {
    private val app = TestApp()

    /** A key that changes loses what he chose: add new ones here, and never change one. */
    @Test
    fun theReleasedKeysStayAsTheyAre() =
        assertEquals(
            listOf("setup-done", "whats-new-seen", "saved-places", "calendar-strip-hinted"),
            LuachSetting.entries.map { it.key },
        )

    @Test
    fun wherePhonesHaveNoLanguageOfTheirOwnForAnAppOnlyThePlaceIsAsked() {
        app.phone.canChooseLanguage = false
        val model = app.open()
        assertEquals(listOf(SetupStep.PLACE), model.steps.pages.toList())
        assertNull(model.progress(SetupStep.PLACE))
        assertNull(model.stepBack(SetupStep.PLACE))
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

        model.followPhone(brooklyn)
        assertEquals(LocationSource.PHONE, model.locations.location?.source)
        assertEquals(listOf(jerusalem), model.savedPlaces(), "where the phone is needs no saving")
        model.locations.foundPlace(london)
        assertEquals(london, model.locations.place)
    }

    @Test
    fun aDaysCardAndItsSquareAgreeOnShabbosInTheFarNorth() {
        for (place in listOf(helsinki, tromso)) {
            val model = app.openAt(place)
            val days = LocalDate(2027, 6, 1)..LocalDate(2027, 6, 30)
            val month = model.month(days, days.start, place)
            val titles = setOf(Zman.CANDLE_LIGHTING.title, Zman.HAVDALAH.title)
            for (square in month.weeks.flatten()) {
                val times = model.zmanim(square.date, place).rows.filter { it.title in titles }
                val onCard = times.mapNotNull { row -> row.at?.toLocalDateTime(place.timeZone)?.time }
                assertEquals(listOfNotNull(square.restTime?.at), onCard, "$place ${square.date}")
            }
        }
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
