package app.fortyseah.ui

import androidx.navigationevent.NavigationEvent
import app.fortyseah.engine.facts.Action
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.string
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.freshStore
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.day_times
import app.fortyseah.ui.res.preset_chabad
import app.fortyseah.ui.res.where_title
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** A page slides over the one under it and away with the finger, a tapped tab shows at once, and none shows through. */
class PageMotionTest {
    private val clock = TestClock(Instant.parse("2026-12-09T17:00:00Z"))
    private val minhag = Card(CardKind.MINHAG)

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

    /** Where the Minhag card stands midway through opening, at rest, and midway through closing, if still drawn. */
    private fun minhagOpensAndCloses(
        platform: Platform = NoPlatform,
        rtl: Boolean = false,
    ): List<Float?> {
        val model = tabs(platform)
        return drawingApp(model, rtl = rtl) {
            show(model, Tab.Settings)
            model.pages.open(minhag)
            render(frames = MIDWAY)
            val opening = across(onMinhag)
            render()
            val open = across(onMinhag)
            model.pages.back()
            render(frames = MIDWAY)
            listOf(opening, open, across(onMinhag))
        }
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
    fun aCardSlidesInFromTheEndOfTheLineAndBackOutToIt() {
        val (opening, open, closing) = minhagOpensAndCloses().map { assertNotNull(it) }
        assertTrue(opening > open && closing > open, "$opening, $open, $closing")
        val (openingRtl, openRtl, closingRtl) = minhagOpensAndCloses(rtl = true).map { assertNotNull(it) }
        assertTrue(openingRtl < openRtl && closingRtl < openRtl, "right to left: $openingRtl, $openRtl, $closingRtl")
    }

    @Test
    fun wherePagesAlreadySlideTheAppAddsNoSlideOfItsOwn() {
        val stock =
            object : Platform {
                override val pagesSlide = true
            }
        // Navigation 3's own motion on the desktop, where this runs, is none.
        val (opening, open, closing) = minhagOpensAndCloses(stock)
        assertEquals(open, opening)
        assertNull(closing)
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
                val title = string(Res.string.where_title)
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
            model.pages.open(minhag)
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
            render(frames = MIDWAY)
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

        /** Frames into a slide, well before its end. */
        const val MIDWAY = 4
    }
}
