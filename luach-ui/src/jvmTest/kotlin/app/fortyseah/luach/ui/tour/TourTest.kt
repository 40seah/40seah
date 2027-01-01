package app.fortyseah.luach.ui.tour

import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toComposeImageBitmap
import app.fortyseah.design.res.hide
import app.fortyseah.design.res.setup_continue
import app.fortyseah.design.res.skip
import app.fortyseah.luach.ui.LuachModel
import app.fortyseah.luach.ui.LuachPage
import app.fortyseah.luach.ui.LuachTab
import app.fortyseah.luach.ui.SetupStep
import app.fortyseah.luach.ui.TestApp
import app.fortyseah.luach.ui.assertNoPageOpen
import app.fortyseah.luach.ui.isRead
import app.fortyseah.luach.ui.named
import app.fortyseah.luach.ui.onScreen
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.compass
import app.fortyseah.luach.ui.res.compass_ahead
import app.fortyseah.luach.ui.res.compass_mizrach
import app.fortyseah.luach.ui.res.compass_rough
import app.fortyseah.luach.ui.res.kiddush_levana
import app.fortyseah.luach.ui.res.tile_daf_yomi_bavli
import app.fortyseah.luach.ui.setting
import app.fortyseah.luach.ui.theme.luachPalette
import app.fortyseah.screenkit.AppScene
import app.fortyseah.screenkit.FRAME_NANOS
import app.fortyseah.screenkit.SETTLING_FRAMES
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.assertPlaysAndRests
import app.fortyseah.screenkit.assertStandsStill
import app.fortyseah.screenkit.descriptionsOf
import app.fortyseah.screenkit.heard
import app.fortyseah.screenkit.offers
import app.fortyseah.screenkit.placedNodes
import app.fortyseah.screenkit.playUntil
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.tapText
import app.fortyseah.screenkit.texts
import app.fortyseah.screenkit.whileComposed
import app.fortyseah.shell.MadeUp
import app.fortyseah.shell.TourPages
import app.fortyseah.shell.res.offer_dismiss
import app.fortyseah.shell.res.settings_tour
import app.fortyseah.shell.res.setup_done
import app.fortyseah.shell.res.tab_settings
import app.fortyseah.shell.res.tour_again
import app.fortyseah.shell.res.tour_offer_line
import app.fortyseah.shell.res.tour_offer_title
import app.fortyseah.shell.res.tour_show
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.freshDriver
import app.fortyseah.zmanim.CardLevel
import app.fortyseah.zmanim.LuachZman
import org.jetbrains.skia.Image
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import app.fortyseah.design.res.Res as DesignRes
import app.fortyseah.shell.res.Res as ShellRes

/** The tour: what each page plays, where it is offered and found, and that nothing of his is touched. */
class TourTest : ScreenshotTests(::luachPalette) {
    private val compass = TourCompass()

    /** How large each widget's picture was last drawn, and how large it is itself, by its name. */
    private val drawnAt = mutableMapOf<String, Pair<Size, Size>>()

    /** A phone that can play the tour and has widgets, whose pictures are the ones the phone's own list shows. */
    private val app =
        TestApp().apply {
            phone.compass = compass
            phone.widgetPictures = listOf("next_zman", "day_zmanim", "shabbos").map(::widget)
        }

    private fun widget(name: String): @Composable () -> Painter {
        val file = File("../zmanimApp/src/main/res/drawable-nodpi/widget_${name}_preview.webp")
        val picture = BitmapPainter(Image.makeFromEncoded(file.readBytes()).toComposeImageBitmap())
        val painter =
            object : Painter() {
                override val intrinsicSize = picture.intrinsicSize

                override fun DrawScope.onDraw() {
                    drawnAt[name] = size to intrinsicSize
                    with(picture) { draw(size) }
                }
            }
        return { painter }
    }

    private val played = TourPage.entries.filter { it.plays != null }

    /** What the end of [page] shows, which with less motion is the picture its title is about. */
    private fun assertAtItsEnd(
        page: TourPage,
        day: TourDay,
        scene: ImageComposeScene,
        name: String,
        still: Boolean,
    ) {
        // The pull-down's icons have their names only for a screen reader.
        val texts = scene.texts() + scene.placedNodes().flatMap(::descriptionsOf)

        fun shows(text: String) = assertTrue(text in texts, "$name: no $text in $texts")
        val model = day.model
        when (page) {
            TourPage.BANNER_OF_TODAY -> {
                shows(string(Res.string.kiddush_levana))
            }

            TourPage.TILES -> {
                shows(string(Res.string.tile_daf_yomi_bavli))
                assertEquals(
                    1,
                    model.todays.tiles.size -
                        app
                            .open()
                            .todays.tiles.size,
                    name,
                )
            }

            TourPage.ZMAN -> {
                if (still) {
                    shows(string(DesignRes.string.hide))
                } else {
                    assertEquals(LuachZman.LATEST_SHEMA.setting, model.pages.pages.last(), name)
                }
            }

            TourPage.PULL_DOWN -> {
                if (still) {
                    model.assertNoPageOpen(name)
                    shows(string(Res.string.compass))
                } else {
                    assertEquals(LuachPage.Card.COMPASS, model.pages.pages.last(), name)
                    shows(string(Res.string.compass_ahead, string(Res.string.compass_mizrach)))
                    assertFalse(string(Res.string.compass_rough) in texts, "$name still warns")
                }
            }

            TourPage.WIDGETS -> {
                error("it plays nothing")
            }
        }
    }

    /** Draws [page] on a day the test can read, playing unless [still], for [then]. */
    private fun drawn(
        page: TourPage,
        rtl: Boolean = false,
        still: Boolean = false,
        then: (ImageComposeScene, TourDay) -> Unit,
    ) {
        val plays = page.plays!!
        val day = TourDay(freshDriver(), plays.at)
        val picture = named(day.model, moves = !still) { TourPicture(plays, day, resting = true) {} }
        whileComposed(rtl = rtl, content = picture) { then(it, day) }
    }

    @Test
    fun eachPagePlaysForSixToTwelveSecondsAndComesToRest() =
        inEveryLanguage { suffix, rtl ->
            played.forEach { page ->
                val name = "$page $suffix"
                drawn(page, rtl) { scene, day ->
                    var warned = false
                    scene.assertPlaysAndRests(name, 6.seconds..12.seconds, ShellRes.string.tour_again) {
                        warned = warned || string(Res.string.compass_rough) in scene.texts()
                    }
                    assertEquals(page == TourPage.PULL_DOWN, warned, "$name warns of a compass that may be off")
                    assertAtItsEnd(page, day, scene, name, still = false)
                }
            }
        }

    @Test
    fun withLessMotionEachPageOpensOnItsLastPicture() =
        played.forEach { page ->
            drawn(page, still = true) { scene, day ->
                scene.assertStandsStill("$page")
                assertAtItsEnd(page, day, scene, "$page", still = true)
            }
        }

    /** The banner shows what is new by a motion of its own, which no Pause would hold. */
    @Test
    fun theBannerOfTheMadeUpDayHasNothingNewToAnnounce() =
        TourDay(freshDriver(), TourPage.BANNER_OF_TODAY.plays!!.at).use { day ->
            val today = { seen: Set<String> ->
                day.model
                    .today(day.now, MadeUp.CITY, seen)
                    .cards
                    .map { it.level }
            }
            assertTrue(CardLevel.ANNOUNCED in today(emptySet()))
            assertFalse(CardLevel.ANNOUNCED in today(day.model.todays.seen))
        }

    @Test
    fun theTourTouchesNothingOfHis() {
        val model = app.openAt(brooklyn)
        // Raised by whatever he saves.
        val revision = model.revision
        whileComposed(content = named(model, moves = true) { Tour(it, {}) }) { scene ->
            var time = 0L
            played.forEach { _ ->
                time = scene.playUntil(time) { scene.offers(ShellRes.string.tour_again) }
                assertFalse(compass.isRead)
                time = scene.tapText(string(DesignRes.string.setup_continue), time)
            }
        }
        assertEquals(revision, model.revision)
        assertEquals<List<LuachPage>>(listOf(LuachPage.Home(LuachTab.TODAY)), model.pages.pages.toList())
        assertNull(app.phone.shared)
        assertEquals(0, app.phone.notificationRequests)
    }

    /** Whether the page that offers the tour is on screen. */
    private fun AppScene.offersTheTour() = string(ShellRes.string.tour_offer_title) in texts()

    @Test
    fun aNewPhoneIsOfferedTheTourOnceAfterItsQuestions() {
        val model = app.open().apply { pickPlace(brooklyn) }
        onScreen(model) {
            repeat(2) { tap(string(DesignRes.string.setup_continue)) }
            tap(string(DesignRes.string.skip))
            val said = { string(ShellRes.string.tour_offer_line, string(ShellRes.string.tab_settings)) }
            assertTrue(offersTheTour() && said() in texts(), "${texts()}")
            assertTrue(pressBack(), "no question is gone back to")
            tap(string(ShellRes.string.offer_dismiss))
            assertFalse(offersTheTour())
        }
        assertFalse(app.open().settingUp)
    }

    /** Answers the first run's questions, with the tour still to come. */
    private fun answerTheQuestions() =
        app.open().run {
            pickPlace(brooklyn)
            endQuestions()
        }

    @Test
    fun aTourCutShortIsOfferedAgainAndDoneEndsIt() {
        answerTheQuestions()
        repeat(2) {
            val model = app.open()
            assertEquals(listOf(SetupStep.FINISH), model.steps.pages.toList())
            onScreen(model) {
                tap(string(ShellRes.string.tour_show))
                assertTrue(string(TourPage.entries.first().title) in texts(), "${texts()}")
            }
        }
        val model = app.open()
        onScreen(model) {
            tap(string(ShellRes.string.tour_show))
            repeat(TourPage.entries.size - 1) { tap(string(DesignRes.string.setup_continue)) }
            tap(string(ShellRes.string.setup_done))
            assertFalse(model.settingUp)
        }
        assertFalse(app.open().settingUp)
    }

    @Test
    fun theFirstPagesBackEndsTheTourOfTheFirstRun() {
        answerTheQuestions()
        val model = app.open()
        onScreen(model) {
            tap(string(ShellRes.string.tour_show))
            goBack()
        }
        assertFalse(model.settingUp)
    }

    @Test
    fun aPhoneSetUpBeforeTheTourCameIsNotOfferedIt() {
        app.phone.memoryDriver = null
        answerTheQuestions()
        app.phone.memoryDriver = ::freshDriver
        assertFalse(app.open().settingUp)
    }

    @Test
    fun settingsHasTheTourAndSkipGoesBackThere() {
        val model = app.openAt(brooklyn)
        onScreen(model) {
            tap(string(ShellRes.string.tab_settings))
            tap(string(ShellRes.string.settings_tour))
            assertEquals(LuachPage.Card.TOUR, model.pages.pages.last())
            tap(string(DesignRes.string.skip))
            assertEquals<LuachPage>(LuachPage.Home(LuachTab.SETTINGS), model.pages.pages.last())
        }
    }

    @Test
    fun aPhoneWithoutTheTourHasNeitherItsOfferNorItsRow() {
        app.phone.memoryDriver = null
        answerTheQuestions()
        val model = app.open()
        assertFalse(model.settingUp)
        onScreen(model) {
            tap(string(ShellRes.string.tab_settings))
            assertFalse(string(ShellRes.string.settings_tour) in texts())
        }
    }

    @Test
    fun aPhoneWithoutPicturesOfWidgetsEndsTheTourAtThePageBefore() {
        app.phone.widgetPictures = emptyList()
        val model = app.openAt(brooklyn)
        whileComposed(content = named(model) { Tour(it, {}) }) { scene ->
            var time = scene.settle(0L)
            repeat(TourPage.PULL_DOWN.ordinal) { time = scene.tapText(string(DesignRes.string.setup_continue), time) }
            assertTrue(scene.offers(ShellRes.string.setup_done), "${scene.heard()}")
        }
    }

    /** The tour from [page] on, which spares a sweep the pages before it. */
    @Composable
    private fun FromPage(
        page: TourPage,
        model: LuachModel,
    ) = TourPages(TourPage.entries.drop(page.ordinal), ownsBack = false, {}) { shown, resting ->
        PictureOf(shown, model, resting)
    }

    @Test
    fun everyPageIsWholeInEveryWindow() =
        TourPage.entries.forEach { page ->
            val model = app.openAt(brooklyn)
            val tour = mapOf(page.name.lowercase() to named(model) { FromPage(page, it) })
            val open = { scene: ImageComposeScene ->
                // Two seconds on by the clock, what slides in is there, and the sweep is spared all the frames between.
                scene.settle(0L, frames = 2) + SETTLING_FRAMES * FRAME_NANOS
            }
            wholeInEveryWindow("tour", tour, open) { name, _, _, scene ->
                val isLast = page == TourPage.entries.last()
                assertTrue(
                    scene.offers(if (isLast) ShellRes.string.setup_done else DesignRes.string.setup_continue),
                    name,
                )
                if (page == TourPage.WIDGETS) assertAllWidgetsFit(name)
                drawnAt.clear()
            }
        }

    /** All three were drawn, by one scale, and large enough that their text can be read, at one pixel per dp. */
    private fun assertAllWidgetsFit(name: String) {
        assertEquals(3, drawnAt.size, "$name shows ${drawnAt.keys}")
        val scales = drawnAt.values.map { (drawn, own) -> drawn.width / own.width }
        assertEquals(scales.min(), scales.max(), 0.02f, name)
        assertTrue(drawnAt.values.maxOf { (drawn, _) -> drawn.width } >= 260f, "$name: $drawnAt")
    }
}
