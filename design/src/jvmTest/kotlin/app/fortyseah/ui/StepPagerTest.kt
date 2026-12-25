package app.fortyseah.ui

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import app.fortyseah.design.res.Res
import app.fortyseah.design.res.back
import app.fortyseah.design.res.skip
import app.fortyseah.design.res.step_of
import app.fortyseah.ui.parts.MainButton
import app.fortyseah.ui.parts.StepPager
import app.fortyseah.ui.parts.StepTitle
import app.fortyseah.ui.parts.scrollingPage
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/** Pages swiped through in order: what is round them stays, and only the pages move. */
class StepPagerTest : ScreenshotTests() {
    private lateinit var pager: PagerState

    @Composable
    private fun Pages(start: Int = 0) {
        pager = rememberPagerState(start) { PAGES }
        StepPager(pager, {}, {}, { MainButton("Go", {}) }) {
            Column(Modifier.scrollingPage()) { StepTitle("Title $it", "Line $it") }
        }
    }

    /** Where Back, Skip and the button are drawn. */
    private fun ImageComposeScene.controls(): List<Rect> =
        listOf(nodeNamed(string(Res.string.back)), nodeShowing(string(Res.string.skip)), nodeShowing("Go"))
            .map { it.boundsInRoot }

    @Test
    fun theButtonSkipAndBackStayWhereTheyAreAsThePagesMove() =
        whileComposed(content = { Pages() }) { scene ->
            val still = scene.controls()
            runBlocking { pager.scrollBy(TestWindow.PHONE.width / 2f) }
            scene.render(FRAME_NANOS).close()
            assertEquals(still, scene.controls(), "halfway through a swipe")
            runBlocking { pager.scrollToPage(1) }
            scene.settle(2 * FRAME_NANOS)
            assertEquals(still, scene.controls(), "on the next page")
        }

    @Test
    fun theBarSaysWhichPageThisIs() =
        whileComposed(content = { Pages(start = 2) }) { scene ->
            scene.nodeNamed(string(Res.string.step_of, "3", "$PAGES"))
            Unit
        }

    @Test
    fun everyPageIsWhole() = wholeInEveryWindow("step-pager", mapOf("last" to { Pages(start = PAGES - 1) }))

    private companion object {
        const val PAGES = 3
    }
}
