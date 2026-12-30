package app.fortyseah.luach.ui

import androidx.compose.ui.geometry.Offset
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.compass
import app.fortyseah.luach.ui.res.compass_ahead
import app.fortyseah.luach.ui.res.compass_eretz_yisroel
import app.fortyseah.luach.ui.res.compass_large
import app.fortyseah.luach.ui.res.compass_large_by_place
import app.fortyseah.luach.ui.res.compass_line
import app.fortyseah.luach.ui.res.compass_line_shortest
import app.fortyseah.luach.ui.res.compass_none
import app.fortyseah.luach.ui.res.compass_right
import app.fortyseah.luach.ui.res.compass_rough
import app.fortyseah.luach.ui.res.compass_unknown
import app.fortyseah.luach.ui.res.compass_waiting
import app.fortyseah.luach.ui.res.compass_yerushalayim
import app.fortyseah.luach.ui.res.help_compass_phone
import app.fortyseah.luach.ui.res.help_compass_phone_title
import app.fortyseah.luach.ui.res.today_options
import app.fortyseah.luach.ui.theme.luachPalette
import app.fortyseah.luach.ui.tour.TourCompass
import app.fortyseah.places.Place
import app.fortyseah.screenkit.AppScene
import app.fortyseah.screenkit.FRAME_NANOS
import app.fortyseah.screenkit.SETTLING_FRAMES
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.nodeNamed
import app.fortyseah.screenkit.nodeShowing
import app.fortyseah.screenkit.pixelsOf
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.shows
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.tapInPullDown
import app.fortyseah.screenkit.usePixels
import app.fortyseah.screenkit.whileComposed
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.TestPlaces.melbourne
import app.fortyseah.testing.TestPlaces.oppositeYerushalayim
import app.fortyseah.testing.TestPlaces.tzfat
import app.fortyseah.zmanim.FacingChoice
import app.fortyseah.zmanim.Line
import app.fortyseah.zmanim.Mark
import kotlinx.coroutines.flow.emptyFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The compass on screen: what it points out in each place, and what it says of the phone's own. */
class CompassPageTest : ScreenshotTests(::luachPalette) {
    private val app = TestApp()
    private val compass = TourCompass().also { app.phone.compass = it }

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

    /** What a screen reader says of the degrees at the top of the page. */
    private fun AppScene.told() = icons().singleOrNull { it.startsWith(string(Res.string.compass)) }

    @Test
    fun theDegreesAtTheTopAreWhereThePhonePoints() =
        onCompass {
            compass.turnTo(127.2f)
            render()
            assertEquals("Compass, 127°", told())
            compass.turnTo(127.7f)
            render()
            assertEquals("Compass, 127°", told(), "it does not flicker")
            compass.turnTo(359.9f)
            render()
            assertEquals("Compass, 0°", told())
        }

    @Test
    fun theDegreesAreToldAsAboutWhileTheWarningSaysThatTheCompassMayBeOff() =
        onCompass {
            val warning = string(Res.string.compass_rough)
            compass.turnTo(90f, isRough = true)
            render()
            assertEquals("Compass, about 90°", told())
            assertTrue(warning in texts(), "${texts()}")
            compass.turnTo(90f)
            render()
            assertEquals("Compass, 90°", told())
            assertFalse(warning in texts(), "${texts()}")
        }

    @Test
    fun theDegreesTurnGrayAndPulseOnceTheCompassMayBeOff() {
        val model = app.openAt(brooklyn)
        compass.turnTo(90f)
        whileComposed(content = named(model, moves = true, page = showing(LuachPage.Card.COMPASS))) { scene ->
            var time = scene.settle(0)

            fun shows(
                ink: Int,
                of: String,
            ) = scene.render(time).usePixels {
                it.pixelsOf(ink, within = scene.nodeNamed(of).boundsInWindow).any()
            }
            val p = luachPalette(dark = false)
            assertTrue(shows(p.text, of = "Compass, 90°"))
            compass.turnTo(90f, isRough = true)
            val widths =
                List(SETTLING_FRAMES) {
                    time = scene.settle(time, frames = 1)
                    scene.nodeNamed("Compass, about 90°").boundsInWindow.width
                }
            assertTrue(widths.max() > widths.last(), "$widths")
            assertTrue(shows(p.textMuted, of = "Compass, about 90°"))
            assertFalse(shows(p.text, of = "Compass, about 90°"))
        }
    }

    @Test
    fun theDegreesStandBesideTheCityOnTheSmallestPhoneToo() =
        listOf(false, true).forEach { isRough ->
            compass.turnTo(359f, isRough)
            drawnWhole(
                "compass-tiny-${if (isRough) "rough" else "right"}",
                TestWindow.TINY,
                asPage = true,
                open = { it.settle(0) },
                check = { scene ->
                    val degrees =
                        scene
                            .nodeNamed(
                                if (isRough) "Compass, about 359°" else "Compass, 359°",
                            ).boundsInWindow
                    val city = scene.nodeShowing("Brooklyn, NY").boundsInWindow
                    assertTrue(city.center.y in degrees.top..degrees.bottom, "$city, $degrees")
                },
                content = named(app.openAt(brooklyn), page = showing(LuachPage.Card.COMPASS)),
            )
        }

    @Test
    fun theDialStandsStillWhateverTheNumberBesideALongName() =
        onCompass(brooklyn.copy(label = "London, United Kingdom")) {
            val downs =
                listOf(9f, 99f, 199f).map {
                    compass.turnTo(it)
                    render()
                    down("Yerushalayim")
                }
            assertEquals(1, downs.distinct().size, "$downs")
        }

    @Test
    fun theQuestionMarkOpensWhyACompassCanBeOff() =
        onCompass {
            val why = string(Res.string.help_compass_phone)
            assertFalse(why in texts())
            tapIcon(string(Res.string.help_compass_phone_title))
            assertTrue(why in texts(), "${texts()}")
        }

    @Test
    fun theDialTurnsUnderThePhone() =
        onCompass {
            // Only the arrow moves of what is drawn in the accent's color.
            fun arrow() =
                pixels { page ->
                    val ink = page.pixelsOf(luachPalette(dark = false).accent).toList()
                    Offset(ink.map { it.x }.average().toFloat(), ink.map { it.y }.average().toFloat())
                }
            val toTheRight = arrow()
            compass.turnTo(90f)
            render()
            val ahead = arrow()
            compass.turnTo(180f)
            render()
            val toTheLeft = arrow()
            assertTrue(toTheLeft.x < ahead.x && ahead.x < toTheRight.x, "$toTheLeft, $ahead, $toTheRight")
            assertTrue(ahead.y < toTheLeft.y && ahead.y < toTheRight.y, "$toTheLeft, $ahead, $toTheRight")
        }

    @Test
    fun onAPhoneOnItsSideTheWholeDialShowsAtOnce() {
        val model = app.openAt(brooklyn)
        // Yerushalayim's dot is then at the foot of the dial.
        compass.turnTo(270f)
        drawnWhole(
            "compass-on-its-side",
            TestWindow.SIDE,
            asPage = true,
            open = { it.settle(0) },
            check = { scene ->
                assertTrue(
                    scene.nodeNamed("Compass, 270°").boundsInWindow.height > 0f,
                    "the degrees too",
                )
                val dot = luachPalette(dark = false).warning
                scene.render(SETTLING_FRAMES * FRAME_NANOS).usePixels { assertTrue(it.shows(dot)) }
            },
        ) { showing(LuachPage.Card.COMPASS)(model) }
    }

    @Test
    fun theLargeMarkGoesByHisPlaceUntilHePicksOneAndAgainWhenHeSaysSo() {
        onCompass {
            tap(string(Res.string.compass_large_by_place))
            assertNull(it.shitos.facingLarge)
            scrollToFoot()
            tap("Yerushalayim")
            assertEquals(Mark.YERUSHALAYIM, it.shitos.facingLarge)
            assertTrue(texts().indexOf("Yerushalayim") < texts().indexOf("Mizrach"), "${texts()}")
            tap(string(Res.string.compass_large_by_place))
            assertNull(it.shitos.facingLarge)
        }
        onCompass(melbourne) {
            assertTrue(texts().indexOf("Yerushalayim") < texts().indexOf("Mizrach"), "${texts()}")
        }
    }

    @Test
    fun nearlyOppositeYerushalayimTheShortestWayIsToldAsNotKnown() =
        onCompass(oppositeYerushalayim) {
            tap(string(Res.string.compass_line_shortest))
            assertEquals(listOf(string(Res.string.compass_unknown)), directions("Yerushalayim"))
        }

    @Test
    fun aHairWestOfNorthIsToldAsZeroDegrees() =
        // Yerushalayim is at 359.99 degrees from here.
        onCompass(Place(-10.0, 35.24, "Africa/Dar_es_Salaam", label = "South of Yerushalayim")) {
            assertEquals(listOf("North · 0°"), directions("Yerushalayim"))
        }

    @Test
    fun untilThePhoneSaysWhichWayItPointsThePageSaysItIsWaiting() {
        app.phone.compass =
            object : PhoneCompass {
                override fun headings(place: Place) = emptyFlow<Heading>()
            }
        onCompass {
            assertTrue(string(Res.string.compass_waiting) in texts(), "${texts()}")
            assertNull(told(), "no degrees are told")
            assertTrue(string(Res.string.help_compass_phone_title) in icons(), "${icons()}")
        }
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
            assertNull(told())
            assertFalse(string(Res.string.help_compass_phone_title) in icons(), "${icons()}")
        }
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
    fun itOpensFromTheIconInTodaysPullDown() {
        val model = app.openAt()
        onScreen(model) {
            tapInPullDown(string(Res.string.today_options), string(Res.string.compass))
            assertEquals(LuachPage.Card.COMPASS, model.pages.pages.last())
        }
    }
}
