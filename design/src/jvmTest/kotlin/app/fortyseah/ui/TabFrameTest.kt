package app.fortyseah.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Rect
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Where Material places an app's tabs for each window, and that the page beside them is whole. */
class TabFrameTest : ScreenshotTests() {
    private val frame = @Composable { SampleFrame() }

    /** The page's bounds and each tab label's, in [window], once what [content] set going has settled. */
    private fun placed(
        window: TestWindow,
        rtl: Boolean = false,
        content: @Composable () -> Unit = frame,
    ): Pair<Rect, List<Rect>> {
        val labels = SampleTab.entries.map { string(it.label) }
        val (pages, tabs) =
            whereDrawn(
                window,
                rtl,
                frames = SETTLING_FRAMES,
                content = content,
                first = { it.tagged(SAMPLE_PAGE) },
            ) {
                textsOf(it).any { text -> text in labels }
            }
        return pages.single() to tabs
    }

    @Test
    fun anUprightPhoneHasTheTabsAlongItsFootUnderThePage() {
        val window = TestWindow.PHONE
        val (page, labels) = placed(window)
        drawnWhole("tab-frame-phone", window, content = frame)
        assertEquals(3, labels.size)
        assertTrue(labels.all { it.top >= page.bottom }, "the tabs are under the page")
        assertTrue(labels.all { it.center.y > window.height - BAR / 2 }, "each label is under its icon")
    }

    @Test
    fun aPhoneOnItsSideHasItsTabsInOneShortBarUnderThePage() {
        val window = TestWindow.SIDE
        val (page, labels) = placed(window)
        drawnWhole("tab-frame-side", window, content = frame)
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

    @Test
    fun aPhoneTurnedTheOtherWayKeepsTheTabsAndPageClearOfItsButtonsAndCamera() {
        val window = TestWindow.SIDE_TURNED
        val (page, labels) = placed(window)
        drawnWhole("tab-frame-side-turned", window, content = frame)
        val room = window.insets.clearAcross(window.width.toFloat())
        val clear = (labels + page).all { it.left >= room.start && it.right <= room.endInclusive }
        assertTrue(clear, "the tabs and the page clear the buttons and the camera")
    }

    @Test
    fun aTabletHasARailAtTheStartBesideThePage() {
        val window = TestWindow.TABLET
        for (rtl in listOf(false, true)) {
            val (page, labels) = placed(window, rtl)
            val name = "tab-frame-tablet-${if (rtl) "rtl" else "ltr"}"
            drawnWhole(name, window, rtl, content = frame)
            assertTrue(labels.all { page.after(it, rtl) }, "the rail is at the start, rtl=$rtl")
            assertEquals(3, labels.map { it.top }.distinct().size, "the tabs stand one under another, rtl=$rtl")
        }
    }

    @Test
    fun aFrameWithItsTabsHiddenGivesThePageTheWholeWindow() {
        for (window in listOf(TestWindow.PHONE, TestWindow.SIDE, TestWindow.TABLET)) {
            val (page, labels) = placed(window) { SampleFrame(showTabs = false) }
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
