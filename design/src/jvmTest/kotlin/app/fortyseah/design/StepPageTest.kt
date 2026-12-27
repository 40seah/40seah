package app.fortyseah.design

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import app.fortyseah.design.model.Progress
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.parts.MainButton
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.PictureIcon
import app.fortyseah.design.parts.SoftOutline
import app.fortyseah.design.parts.StepPage
import app.fortyseah.design.res.Res
import app.fortyseah.design.res.back
import app.fortyseah.design.res.skip
import app.fortyseah.design.res.step_of
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.boundsOf
import app.fortyseah.screenkit.descriptionsOf
import app.fortyseah.screenkit.nodeNamed
import app.fortyseah.screenkit.nodeShowing
import app.fortyseah.screenkit.nodesDrawn
import app.fortyseah.screenkit.scrollers
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.tapText
import app.fortyseah.screenkit.textsDrawn
import app.fortyseah.screenkit.textsOf
import app.fortyseah.screenkit.whileComposed
import app.fortyseah.screenkit.whileInWindow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** A step's page: its bar, Back and Skip at the top, a picture and heading, and its button always at the foot. */
class StepPageTest : ScreenshotTests() {
    /** A step with one row and a button, "Go". */
    @Composable
    private fun Step(
        progress: Progress? = null,
        onBack: (() -> Unit)? = null,
        onSkip: (() -> Unit)? = null,
        rows: Int = 1,
        picture: @Composable () -> Unit = { PictureIcon(SoftOutline.NINE, LineIcon.GLOBE) },
    ) = StepPage(
        "Title",
        "Line",
        onBack,
        bottom = { MainButton("Go", {}) },
        picture = picture,
        progress = progress,
        onSkip = onSkip,
    ) { repeat(rows) { ListRow("Row") } }

    @Test
    fun theBarSaysWhichStepThisIs() {
        val said = nodesDrawn(content = { Step(Progress(2, 4)) }, read = ::descriptionsOf)
        assertEquals(1, said.count { it == string(Res.string.step_of, "2", "4") }, "$said")
        assertEquals(emptyList(), nodesDrawn(content = { Step() }, read = ::descriptionsOf))
    }

    @Test
    fun skipIsThereOnlyWhereTheStepCanBeSkipped() {
        val skip = string(Res.string.skip)
        var skipped = 0
        whileComposed(content = { Step(onSkip = { skipped++ }) }) { it.tapText(skip, 0L) }
        assertEquals(1, skipped)
        assertFalse(skip in textsDrawn { Step() })
    }

    @Test
    fun theButtonKeepsItsPlaceWhateverIsAbove() {
        fun button(content: @Composable () -> Unit) = boundsOf(content = content) { "Go" in textsOf(it) }
        val alone = button { Step() }
        assertEquals(alone, button { Step(Progress(1, 2), {}, {}, rows = 2) })
        assertEquals(alone, button { Step(rows = 30) }, "with more rows than fit")
    }

    @Test
    fun thePictureGivesItsRoomToTheKeyboardAShortWindowAndLargeText() {
        val step = @Composable { Step(picture = { Note("Picture") }) }

        fun shown(
            window: TestWindow,
            fontScale: Float = 1f,
        ) = nodesDrawn(content = step, window = window, fontScale = fontScale, read = ::textsOf)

        fun buttonScrolls(window: TestWindow) =
            whileInWindow(window, content = step) {
                it.nodeShowing("Go").scrollers(SemanticsProperties.VerticalScrollAxisRange).any()
            }
        assertTrue("Picture" in shown(TestWindow.PHONE))
        assertFalse("Picture" in shown(TestWindow.TYPING))
        assertFalse("Picture" in shown(TestWindow.SIDE))
        assertTrue("Picture" in shown(TestWindow.PHONE, fontScale = 1.3f))
        assertFalse("Picture" in shown(TestWindow.PHONE, fontScale = 2f))
        assertFalse(buttonScrolls(TestWindow.PHONE), "pinned at the foot")
        assertTrue(buttonScrolls(TestWindow.TYPING), "scrolling after the content")
    }

    @Test
    fun theTitleIsAHeadingSaidAsThePageComes() {
        val headings =
            nodesDrawn(content = { Step() }) { node ->
                if (SemanticsProperties.Heading in node.config) textsOf(node) else emptyList()
            }
        assertEquals(listOf("Title"), headings)
        val panes =
            nodesDrawn(content = { Step() }) { listOfNotNull(it.config.getOrNull(SemanticsProperties.PaneTitle)) }
        assertEquals(listOf("Title"), panes)
    }

    @Test
    fun theStepPageIsWholeInEveryWindow() =
        wholeInEveryWindow("step", mapOf("full" to { Step(Progress(4, 4), {}, {}) })) { name, _, _, scene ->
            // Back, the bar and Skip share one line at every size.
            val top = scene.nodeNamed(string(Res.string.back)).boundsInRoot
            val skip = scene.nodeShowing(string(Res.string.skip)).boundsInRoot
            assertTrue(skip.center.y in top.top..top.bottom, name)
            val bar = scene.nodeNamed(string(Res.string.step_of, "4", "4")).boundsInRoot
            assertTrue(bar.width >= LEAST_BAR, "$name leaves the bar ${bar.width} dp")
        }

    @Test
    fun theStepPageInBothThemes() = lightAndDark("step") { Step(Progress(2, 4), {}, {}) }

    private companion object {
        /** In dp: room for each of four parts to be seen as one. */
        const val LEAST_BAR = 80
    }
}
