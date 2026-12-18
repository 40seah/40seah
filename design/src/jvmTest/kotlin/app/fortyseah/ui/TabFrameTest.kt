package app.fortyseah.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import app.fortyseah.design.res.Res
import app.fortyseah.design.res.back
import app.fortyseah.design.res.go_to_date
import app.fortyseah.design.res.tab_today
import app.fortyseah.ui.parts.FrameTab
import app.fortyseah.ui.parts.TabFrame
import app.fortyseah.ui.theme.LineIcon
import org.jetbrains.compose.resources.StringResource
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Where Material places an app's tabs for each window, and that the page beside them is whole. */
class TabFrameTest : ScreenshotTests() {
    private val frame =
        @Composable { TabFrame(SampleTab.entries, SampleTab.First, {}) { Box(it.testTag(PAGE)) } }

    /** The page's bounds and each tab label's, in [window]. */
    private fun placed(
        window: TestWindow,
        rtl: Boolean = false,
    ): Pair<Rect, List<Rect>> {
        val labels = SampleTab.entries.map { string(it.label) }
        val (pages, tabs) =
            whereDrawn(
                window,
                rtl,
                content = frame,
                first = { it.config.getOrNull(SemanticsProperties.TestTag) == PAGE },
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
        val room = window.insets.buttonsLeft.value..window.width - window.insets.cutoutRight.value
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

    private companion object {
        const val PAGE = "page"

        /** The short navigation bar's height in dp: Material keeps its own (ShortNavigationBarHeight) private. */
        const val BAR = 64
    }
}

/** Three tabs named with design's own text, for drawing the tab frame as an app would fill it. */
private enum class SampleTab(
    override val label: StringResource,
    override val icon: LineIcon,
) : FrameTab {
    First(Res.string.tab_today, LineIcon.TODAY),
    Second(Res.string.go_to_date, LineIcon.CALENDAR),
    Third(Res.string.back, LineIcon.SETTINGS),
}

/** Whether this lies wholly after [other] along a line of text: to its right, or to its left right to left. */
private fun Rect.after(
    other: Rect,
    rtl: Boolean,
): Boolean = if (rtl) right <= other.left + 1 else left >= other.right - 1
