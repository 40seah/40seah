package app.fortyseah.ui

import androidx.navigationevent.NavigationEvent
import app.fortyseah.engine.facts.Action
import app.fortyseah.screenkit.AppScene
import app.fortyseah.screenkit.MIDWAY_FRAMES
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.string
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.freshStore
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.day_times
import app.fortyseah.ui.res.preset_chabad
import app.fortyseah.zmanim.ui.res.where_title
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/**
 * A page slides over the one under it and away with the finger, a tapped tab shows at once, and none shows through.
 * A tap on the tab already on show goes back to today.
 */
class PageMotionTest {
    private val clock = TestClock(Instant.parse("2026-12-09T17:00:00Z"))

    /** A text only the Minhag card has. */
    private val onMinhag = string(Res.string.preset_chabad)
    private val half = TestWindow.PHONE.width / 2
    private val left = 0 until half
    private val right = half until TestWindow.PHONE.width

    /** The left half, less the strip beside a half-moved page that its cards' soft shadows tint. */
    private val clearOfShadows = 0 until half - 20

    private val lessMotion =
        object : Platform {
            override val reduceMotion = true
        }

    private fun firstRun(platform: Platform = NoPlatform) = AppModel(freshStore(clock), platform, clock)

    private fun tabs(platform: Platform = NoPlatform) = firstRun(platform).pastFirstRun()

    /** The colors in [columns] of the page on screen, down to a phone's tabs. */
    private fun AppScene.drawn(columns: IntRange): List<Int> =
        pixels { image ->
            (0 until image.height - TABS step 2).flatMap { y -> columns.map { image.getColor(it, y) } }
        }

    private fun AppScene.show(
        model: AppModel,
        tab: Tab,
    ) {
        model.pages.selectTab(tab)
        render()
    }

    @Test
    fun aHeldBackSlidesATabsPageOffTodayWithoutShowingThroughIt() {
        val model = tabs()
        drawingApp(model) {
            val behind =
                listOf(Tab.Settings, Tab.Calendar, Tab.Zmanim).map { tab ->
                    show(model, tab)
                    holdBack(progress = 0.5f)
                    drawn(clearOfShadows).also { letBackGo() }
                }
            assertEquals(1, behind.toSet().size, "the same Today is behind every tab")
            assertTrue(behind.first().toSet().size > 1, "Today is drawn there")
        }
    }

    @Test
    fun aPageFollowsTheFingerFromEitherEdge() {
        val model = tabs()
        drawingApp(model) {
            show(model, Tab.Settings)
            val page = listOf(left, right).map { drawn(it) }
            holdBack(progress = 0.5f)
            assertEquals(page.first(), drawn(right))
            letBackGo()
            holdBack(progress = 0.5f, edge = NavigationEvent.EDGE_RIGHT)
            assertEquals(page.last(), drawn(left))
        }
    }

    @Test
    fun aBackLetGoEarlyPutsThePageBack() {
        val model = tabs()
        drawingApp(model) {
            show(model, Tab.Settings)
            val page = drawn(left)
            holdBack(progress = 0.5f)
            assertNotEquals(page, drawn(left))
            letBackGo()
            assertEquals(page, drawn(left))
            assertEquals(Tab.Settings, model.pages.tab)
        }
    }

    @Test
    fun aPageMovedOnATabletStaysOffTheRail() {
        val model = tabs()
        drawingApp(model, window = TestWindow.TABLET) {
            show(model, Tab.Settings)
            val rail = drawn(0 until RAIL)
            holdBack(progress = 0.9f, edge = NavigationEvent.EDGE_RIGHT)
            assertEquals(rail, drawn(0 until RAIL))
        }
    }

    @Test
    fun aTappedTabShowsAtOnce() {
        val model = tabs()
        drawingApp(model) {
            render()
            for (tab in listOf(Tab.Settings, Tab.Today)) {
                model.pages.selectTab(tab)
                render(frames = 2)
                val first = drawn(left)
                render()
                assertEquals(drawn(left), first, "$tab")
            }
        }
    }

    @Test
    fun aTapOnTheTabAlreadyOnShowGoesBackToToday() {
        val model = tabs()
        drawingApp(model) {
            for (tab in listOf(Tab.Calendar, Tab.Zmanim)) {
                show(model, tab)
                val home = texts()
                swipeToNextPage()
                assertNotEquals(home, texts(), "$tab")
                tap(string(tab.label))
                assertEquals(home, texts(), "$tab")
            }
        }
    }

    @Test
    fun aDayLeftForAnotherTabIsThereOnTheWayBack() {
        val model = tabs()
        drawingApp(model) {
            show(model, Tab.Calendar)
            tap(string(Tab.Calendar.label))
            show(model, Tab.Zmanim)
            swipeToNextPage()
            val left = texts()
            show(model, Tab.Today)
            tap(string(Tab.Zmanim.label))
            assertEquals(left, texts())
        }
    }

    @Test
    fun aCardSlidesUnlessThePhonesPagesAlreadyDo() {
        val stock =
            object : Platform {
                override val pagesSlide = true
            }
        // Navigation 3's own motion on the desktop, where this runs, is none.
        val slides =
            listOf(NoPlatform, stock).map { platform ->
                val model = tabs(platform)
                drawingApp(model) {
                    show(model, Tab.Settings)
                    model.pages.open(CardKind.MINHAG)
                    render(frames = MIDWAY_FRAMES)
                    val opening = across(onMinhag)
                    render()
                    opening != across(onMinhag)
                }
            }
        assertEquals(listOf(true, false), slides)
    }

    @Test
    fun theFirstRunsStepsMoveAsPagesDo() {
        for ((platform, moves) in listOf(NoPlatform to true, lessMotion to false)) {
            val model = firstRun(platform)
            drawingApp(model) {
                render()
                repeat(2) { model.nextStep() }
                render()
                // Where its title stands, as its picture's round edge is smoothed otherwise at another place.
                val title = string(ZmanimRes.string.where_title)
                val step = assertNotNull(across(title))
                holdBack(progress = 0.5f)
                assertEquals(if (moves) step + half else step, assertNotNull(across(title)), 0.5f, "moves: $moves")
            }
        }
    }

    @Test
    fun withLessMotionAHeldBackLeavesThePageWhereItIs() {
        val model = tabs(lessMotion)
        drawingApp(model) {
            show(model, Tab.Settings)
            val settings = drawn(left)
            holdBack(progress = 0.5f)
            assertEquals(settings, drawn(left))
            letBackGo()
            model.pages.open(CardKind.MINHAG)
            render(frames = 2)
            val card = drawn(left)
            render()
            assertEquals(drawn(left), card, "a card opens at once")
            holdBack(progress = 0.5f)
            assertEquals(card, drawn(left))
        }
    }

    @Test
    fun aDaysCardIsNotDrawnUntilTheEntryOpenedFromItIsClosed() {
        val times = string(Res.string.day_times)
        val day = LocalDate(2026, 12, 8)
        val model = tabs()
        drawingApp(model) {
            fun cardShows() = texts().any { it.startsWith(times) }
            show(model, Tab.Calendar)
            model.pages.calendarDay = day
            render()
            assertTrue(cardShows())
            model.entry.pressOn(day, Action.SIGHTING)
            render(frames = MIDWAY_FRAMES)
            assertFalse(cardShows(), "the entry slides in with no card over it")
            render()
            holdBack(progress = 0.5f)
            assertFalse(cardShows(), "and moves with the finger alone")
            letBackGo()
            model.pages.back()
            render()
            assertTrue(cardShows(), "the card is back")
        }
    }

    private companion object {
        /** More than the tabs take at the foot of a phone, in px. */
        const val TABS = 120

        /** Less than the rail takes at the side of a tablet, in px. */
        const val RAIL = 80
    }
}
