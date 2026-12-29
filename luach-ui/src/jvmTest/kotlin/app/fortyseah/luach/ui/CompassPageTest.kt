package app.fortyseah.luach.ui

import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.compass
import app.fortyseah.luach.ui.res.compass_ahead
import app.fortyseah.luach.ui.res.compass_eretz_yisroel
import app.fortyseah.luach.ui.res.compass_large
import app.fortyseah.luach.ui.res.compass_line
import app.fortyseah.luach.ui.res.compass_line_shortest
import app.fortyseah.luach.ui.res.compass_none
import app.fortyseah.luach.ui.res.compass_right
import app.fortyseah.luach.ui.res.compass_rough
import app.fortyseah.luach.ui.res.compass_yerushalayim
import app.fortyseah.luach.ui.theme.luachPalette
import app.fortyseah.places.Place
import app.fortyseah.screenkit.AppScene
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.string
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.TestPlaces.tzfat
import app.fortyseah.zmanim.FacingChoice
import app.fortyseah.zmanim.Line
import app.fortyseah.zmanim.Mark
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The compass on screen: what it points out in each place, and what it says of the phone's own. */
class CompassPageTest : ScreenshotTests(::luachPalette) {
    private val app = TestApp()
    private val compass = TestCompass().also { app.phone.compass = it }

    private fun onCompass(
        place: Place = brooklyn,
        act: AppScene.(LuachModel) -> Unit,
    ) {
        val model = app.openAt(place)
        model.pages.push(LuachPage.Card.COMPASS)
        onScreen(model) { act(model) }
    }

    /** What stands after each of the [names] on the page, the first time. */
    private fun AppScene.directions(vararg names: String) = names.map { texts()[texts().indexOf(it) + 1] }

    @Test
    fun abroadMizrachIsLargeAndYerushalayimIsByTheMap() =
        onCompass {
            assertEquals(listOf("East · 90°", "East · 96°"), directions("Mizrach", "Yerushalayim"))
            assertTrue(string(Res.string.compass_right, "Mizrach") in texts(), "${texts()}")
            compass.turnTo(85f)
            render()
            assertTrue(string(Res.string.compass_ahead, "Mizrach") in texts(), "${texts()}")
        }

    @Test
    fun heCanGoByTheShortestWayAndHaveYerushalayimLarge() {
        onCompass {
            tap(string(Res.string.compass_line_shortest))
            assertEquals(listOf("Northeast · 54°"), directions("Yerushalayim"))
        }
        val model = app.open().apply { shitos.facingLarge = Mark.YERUSHALAYIM }
        assertEquals(FacingChoice(Line.SHORTEST, Mark.YERUSHALAYIM), app.open().shitos.facing, "both are kept")
        model.pages.push(LuachPage.Card.COMPASS)
        onScreen(model) { assertTrue(texts().indexOf("Yerushalayim") < texts().indexOf("Mizrach"), "${texts()}") }
    }

    @Test
    fun inEretzYisroelOnlyYerushalayimIsShownAndNothingIsToChoose() =
        onCompass(tzfat) {
            assertTrue(string(Res.string.compass_eretz_yisroel) in texts() && "Yerushalayim" in texts(), "${texts()}")
            for (gone in listOf("Mizrach", string(Res.string.compass_line), string(Res.string.compass_large))) {
                assertFalse(gone in texts(), gone)
            }
        }

    @Test
    fun inYerushalayimNoDirectionIsShownAndTheCompassIsNotRead() =
        onCompass(jerusalem) {
            assertTrue(string(Res.string.compass_yerushalayim) in texts(), "${texts()}")
            assertTrue(texts().none { "°" in it }, "${texts()}")
            assertFalse(compass.isRead)
        }

    @Test
    fun withoutACompassItSaysSoAndKeepsTheDegrees() {
        app.phone.compass = null
        onCompass {
            assertTrue(string(Res.string.compass_none) in texts(), "${texts()}")
            assertEquals(listOf("East · 90°"), directions("Mizrach"))
        }
    }

    @Test
    fun aRoughCompassSaysHowToSetIt() =
        onCompass {
            val rough = string(Res.string.compass_rough)
            assertFalse(rough in texts())
            compass.turnTo(10f, isRough = true)
            render()
            assertTrue(rough in texts(), "${texts()}")
        }

    @Test
    fun thePhonesCompassIsReadOnlyWhileThePageIsOpenAndTheAppInFront() =
        onCompass { model ->
            assertTrue(compass.isRead)
            model.leaveApp()
            render()
            assertFalse(compass.isRead, "behind another app")
            model.returnToApp()
            render()
            assertTrue(compass.isRead)
            goBack()
            render()
            assertFalse(compass.isRead, "off the page")
        }

    @Test
    fun itOpensFromSettings() {
        val model = app.openAt().apply { selectTab(LuachTab.SETTINGS) }
        onScreen(model) {
            tap(string(Res.string.compass))
            assertEquals(LuachPage.Card.COMPASS, model.pages.pages.last())
        }
    }
}
