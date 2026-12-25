package app.fortyseah.ui

import androidx.navigationevent.NavigationEvent
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.freshStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

/** A page slides over the one under it and away with the finger, a tapped tab switches at once, and none shows through. */
class PageMotionTest {
    private val clock = TestClock(Instant.parse("2026-12-09T17:00:00Z"))
    private val minhag = Card(CardKind.MINHAG)
    private val half = TestWindow.PHONE.width / 2
    private val left = 0 until half
    private val right = half until TestWindow.PHONE.width

    /** The left half, less the strip beside a half-moved page that its cards' soft shadows tint. */
    private val clearOfShadows = 0 until half - 20

    private fun model(platform: Platform = NoPlatform) = AppModel(freshStore(clock), platform, clock)

    private fun stillModel() =
        model(
            object : Platform {
                override val reduceMotion = true
            },
        ).pastFirstRun()

    /** The colors in [columns] of the page on screen, down to the tabs. */
    private fun AppScene.drawn(columns: IntRange): List<Int> =
        pixels { image ->
            (0 until TestWindow.PHONE.height - TABS step 2).flatMap { y -> columns.map { image.getColor(it, y) } }
        }

    private fun AppScene.show(tab: Tab) {
        model.selectTab(tab)
        render()
    }

    private lateinit var model: AppModel

    private fun <T> onApp(
        of: AppModel,
        act: AppScene.() -> T,
    ): T {
        model = of
        return drawingApp(of) {
            render()
            act()
        }
    }

    @Test
    fun aHeldBackSlidesATabsPageOffTodayWithoutShowingThroughIt() =
        onApp(model().pastFirstRun()) {
            val behind =
                listOf(Tab.Settings, Tab.Calendar, Tab.Zmanim).map { tab ->
                    show(tab)
                    holdBack(progress = 0.5f)
                    drawn(clearOfShadows).also { letBackGo() }
                }
            assertEquals(1, behind.toSet().size, "the same Today is behind every tab")
            assertTrue(behind.first().toSet().size > 1, "Today is drawn there")
        }

    @Test
    fun aPageFollowsTheFingerFromEitherEdge() =
        onApp(model().pastFirstRun()) {
            show(Tab.Settings)
            val page = listOf(left, right).map { drawn(it) }
            holdBack(progress = 0.5f)
            assertEquals(page.first(), drawn(right))
            letBackGo()
            holdBack(progress = 0.5f, edge = NavigationEvent.EDGE_RIGHT)
            assertEquals(page.last(), drawn(left))
        }

    @Test
    fun aBackLetGoEarlyPutsThePageBack() =
        onApp(model().pastFirstRun()) {
            show(Tab.Settings)
            val page = drawn(left)
            holdBack(progress = 0.5f)
            assertNotEquals(page, drawn(left))
            letBackGo()
            assertEquals(page, drawn(left))
            assertEquals(Tab.Settings, model.tab)
        }

    @Test
    fun aTappedTabShowsAtOnce() =
        onApp(model().pastFirstRun()) {
            for (tab in listOf(Tab.Settings, Tab.Today)) {
                model.selectTab(tab)
                render(frames = 2)
                val first = drawn(left)
                render()
                assertEquals(drawn(left), first, "$tab")
            }
        }

    @Test
    fun aCardSlidesOverItsTabAndAwayAgain() =
        onApp(model().pastFirstRun()) {
            show(Tab.Settings)
            val settings = drawn(left)
            model.open(minhag)
            render(frames = MIDWAY)
            val opening = drawn(left)
            render()
            val card = drawn(left)
            assertNotEquals(card, opening)
            holdBack(progress = 0.5f)
            assertEquals(card, drawn(right))
            letBackGo()
            model.back()
            render(frames = MIDWAY)
            assertNotEquals(settings, drawn(left))
            render()
            assertEquals(settings, drawn(left))
        }

    @Test
    fun theFirstRunsStepsSlideToo() =
        onApp(model()) {
            repeat(2) { model.nextStep() }
            render()
            val step = drawn(left)
            holdBack(progress = 0.5f)
            assertEquals(step, drawn(right))
        }

    @Test
    fun withLessMotionAHeldBackLeavesThePageWhereItIs() {
        onApp(stillModel()) {
            show(Tab.Settings)
            val settings = drawn(left)
            holdBack(progress = 0.5f)
            assertEquals(settings, drawn(left))
            letBackGo()
            model.open(minhag)
            render(frames = 2)
            val card = drawn(left)
            render()
            assertEquals(drawn(left), card, "a card opens at once")
            holdBack(progress = 0.5f)
            assertEquals(card, drawn(left))
        }
    }

    private companion object {
        /** More than the tabs take at the foot of the window, in px. */
        const val TABS = 120

        /** Frames into a slide, well before its end. */
        const val MIDWAY = 4
    }
}
