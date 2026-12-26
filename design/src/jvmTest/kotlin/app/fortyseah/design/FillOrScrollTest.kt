package app.fortyseah.design

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.dp
import app.fortyseah.design.parts.FillOrScroll
import app.fortyseah.screenkit.SETTLING_FRAMES
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.boundsOf
import app.fortyseah.screenkit.composed
import app.fortyseah.screenkit.nodesDrawn
import app.fortyseah.screenkit.pageScroll
import app.fortyseah.screenkit.tagged
import app.fortyseah.screenkit.whileInWindow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The one-scroll page: its middle takes the room the rest leave, down to a floor, and only then does it scroll. */
class FillOrScrollTest {
    /** The Compose behaviour [FillOrScroll] is written for, so a Compose release that changes it is noticed. */
    @Test
    fun aWeightedChildInAScrollingColumnGetsNoHeightOnceTheRestOverflow() {
        fun weighted(rest: Int) =
            composed<Int>(100, 100) { keep ->
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).heightIn(min = 100.dp)) {
                    Box(Modifier.height(rest.dp))
                    Box(Modifier.weight(1f).heightIn(min = 50.dp).onSizeChanged { keep(it.height) })
                }
            }
        assertEquals(40, weighted(60), "the weighted child shares the room while the rest fit")
        assertEquals(0, weighted(150), "and gets none, its least height too, once they overflow")
    }

    @Test
    fun theMiddleTakesTheRoomTheRestLeaveAndThePageScrollsOnlyAtItsFloor() {
        // An upright phone leaves the middle 844 - 300 - 200 dp; a small phone on its side, 320 dp tall, its floor.
        assertEquals(Placed(344f, 0f), placed(TestWindow.PHONE))
        assertEquals(Placed(100f, 300f + 100f + 200f - 320f), placed(TestWindow.TINY_SIDE))
    }

    @Test
    fun aMiddleShorterThanItsShareStandsWithTheRestInTheMiddleOfTheRoomUnderTheTop() {
        // Under a 40 dp top, 300 + 50 + 200 dp stand in the middle of the 804 dp left of an upright phone.
        val page =
            @Composable {
                Page(top = { Box(Modifier.height(40.dp)) }) {
                    Box(Modifier.fillMaxWidth().height(50.dp).testTag(MIDDLE))
                }
            }
        assertEquals(40f + (804f - 550f) / 2 + 300f, boundsOf(content = page) { it.tagged(MIDDLE) }.top)
    }

    /** Why a scroll into view keeps Compose's spring when the phone asks for less motion (ADR 0064). */
    @Test
    fun aScrollIntoViewThatJumpsGoesTwiceAsFarSoItKeepsComposesSpring() {
        // The middle lies 300 to 400 dp down a 320 dp room: wholly in view after a scroll of 80 to 300 dp.
        assertTrue(scrolledInto(spec = null) in 80f..300f, "Compose's own spring brings the middle into view")
        assertEquals(160f, scrolledInto(JumpIntoView), "a jump goes the 80 dp it needs twice")
    }

    private data class Placed(
        val middle: Float,
        val scrolls: Float,
    )

    /** The middle's height and how far the page scrolls, in [window], over 300 dp and under 200 dp. */
    private fun placed(window: TestWindow): Placed {
        val page = @Composable { Page { Box(Modifier.fillMaxSize().testTag(MIDDLE)) } }
        val found =
            nodesDrawn(content = page, window = window) { node ->
                listOfNotNull(
                    (MIDDLE to node.size.height.toFloat()).takeIf { node.tagged(MIDDLE) },
                    node.config
                        .getOrNull(
                            SemanticsProperties.VerticalScrollAxisRange,
                        )?.let { SCROLLS to it.maxValue() },
                )
            }.toMap()
        return Placed(found.getValue(MIDDLE), found.getValue(SCROLLS))
    }

    /** How far the page has scrolled, once settled, after its middle asked to be scrolled into view as [spec] says. */
    @OptIn(ExperimentalFoundationApi::class)
    private fun scrolledInto(spec: BringIntoViewSpec?): Float {
        val page =
            @Composable {
                CompositionLocalProvider(LocalBringIntoViewSpec provides (spec ?: LocalBringIntoViewSpec.current)) {
                    val middle = remember { BringIntoViewRequester() }
                    LaunchedEffect(Unit) {
                        // The scene's first frame comes before its first layout, so the middle is placed by the second.
                        repeat(2) { withFrameNanos {} }
                        middle.bringIntoView()
                    }
                    Page { Box(Modifier.fillMaxSize().bringIntoViewRequester(middle)) }
                }
            }
        return whileInWindow(TestWindow.TINY_SIDE, frames = SETTLING_FRAMES, content = page) { it.pageScroll() }
    }

    @Composable
    private fun Page(
        top: @Composable () -> Unit = {},
        middle: @Composable () -> Unit,
    ) = FillOrScroll(
        floor = 100.dp,
        above = { Box(Modifier.height(300.dp)) },
        below = { Box(Modifier.height(200.dp)) },
        modifier = Modifier.fillMaxSize(),
        top = top,
        middle = middle,
    )

    private companion object {
        const val MIDDLE = "middle"
        const val SCROLLS = "scrolls"
    }

    /** A scroll into view that jumps to its end, as every other motion does when the phone asks for less. */
    @Suppress("OVERRIDE_DEPRECATION")
    private object JumpIntoView : BringIntoViewSpec {
        override val scrollAnimationSpec: AnimationSpec<Float> = snap()
    }
}
