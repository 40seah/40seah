package app.fortyseah.design

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Rect
import app.fortyseah.screenkit.SAMPLE_PAGE
import app.fortyseah.screenkit.SampleFrame
import app.fortyseah.screenkit.SampleTab
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.tagged
import app.fortyseah.screenkit.textsOf
import app.fortyseah.screenkit.whereDrawn
import app.fortyseah.screenkit.whileInWindow
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Where Material places an app's tabs for each window, and that the page beside them is whole. */
class TabFrameTest : ScreenshotTests() {
    /** The page's bounds and each tab label's, once what the first drawing set going has settled. */
    private fun ImageComposeScene.placed(): Pair<Rect, List<Rect>> {
        settle(0L)
        val labels = SampleTab.entries.map { string(it.label) }
        val (pages, tabs) = whereDrawn({ it.tagged(SAMPLE_PAGE) }, { node -> textsOf(node).any { it in labels } })
        return pages.single() to tabs
    }

    /** The frame whole in [window], as [name], and [check] on where its page and tab labels are. */
    private fun frameIn(
        window: TestWindow,
        name: String,
        rtl: Boolean = false,
        check: (page: Rect, labels: List<Rect>) -> Unit,
    ) = drawnWhole("tab-frame-$name", window, rtl, check = {
        val (page, labels) = it.placed()
        check(page, labels)
    }) { SampleFrame() }

    @Test
    fun anUprightPhoneHasTheTabsAlongItsFootUnderThePage() {
        val window = TestWindow.PHONE
        frameIn(window, "phone") { page, labels ->
            assertEquals(3, labels.size)
            assertTrue(labels.all { it.top >= page.bottom }, "the tabs are under the page")
            assertTrue(labels.all { it.center.y > window.height - BAR / 2 }, "each label is under its icon")
        }
    }

    @Test
    fun aPhoneOnItsSideHasItsTabsInOneShortBarUnderThePage() {
        val window = TestWindow.SIDE
        frameIn(window, "side") { page, labels ->
            assertEquals(3, labels.size)
            assertTrue(labels.all { it.top >= page.bottom }, "the tabs are under the page")
            val clear = window.insets
            assertTrue(
                page.top >= clear.statusBar.value && page.left >= clear.cutoutLeft.value,
                "the page clears the bar and the camera",
            )
            val barMiddle = window.height - clear.navigationBar.value - BAR / 2
            assertTrue(labels.all { abs(it.center.y - barMiddle) < 4 }, "labels in mid-bar, over the gesture bar")
        }
    }

    @Test
    fun aPhoneTurnedTheOtherWayKeepsTheTabsAndPageClearOfItsButtonsAndCamera() {
        val window = TestWindow.SIDE_TURNED
        frameIn(window, "side-turned") { page, labels ->
            val room = window.insets.clearAcross(window.width.toFloat())
            val clear = (labels + page).all { it.left >= room.start && it.right <= room.endInclusive }
            assertTrue(clear, "the tabs and the page clear the buttons and the camera")
        }
    }

    @Test
    fun aTabletHasARailAtTheStartBesideThePage() {
        for (rtl in listOf(false, true)) {
            frameIn(TestWindow.TABLET, "tablet-${if (rtl) "rtl" else "ltr"}", rtl) { page, labels ->
                assertTrue(labels.all { page.after(it, rtl) }, "the rail is at the start, rtl=$rtl")
                assertEquals(3, labels.map { it.top }.distinct().size, "the tabs stand one under another, rtl=$rtl")
            }
        }
    }

    @Test
    fun aFrameWithItsTabsHiddenGivesThePageTheWholeWindow() {
        for (window in listOf(TestWindow.PHONE, TestWindow.SIDE, TestWindow.TABLET)) {
            val (page, labels) = whileInWindow(window, content = { SampleFrame(showTabs = false) }) { it.placed() }
            val clear = window.insets
            val across = clear.clearAcross(window.width.toFloat())
            // Material slides the hidden bar or rail out of the window rather than taking it away.
            val inside = Rect(0f, 0f, window.width.toFloat(), window.height.toFloat())
            assertTrue(labels.none { it.overlaps(inside) }, "no tab is in $window")
            assertEquals(across.start, page.left, 1f, "$window")
            assertEquals(across.endInclusive, page.right, 1f, "$window")
            assertEquals(clear.statusBar.value, page.top, 1f, "$window")
            assertEquals(window.height - clear.navigationBar.value, page.bottom, 1f, "$window")
        }
    }

    private companion object {
        /** The short navigation bar's height in dp: Material keeps its own (ShortNavigationBarHeight) private. */
        const val BAR = 64
    }
}

/** Whether this lies wholly after [other] along a line of text: to its right, or to its left right to left. */
private fun Rect.after(
    other: Rect,
    rtl: Boolean,
): Boolean = if (rtl) right <= other.left + 1 else left >= other.right - 1
