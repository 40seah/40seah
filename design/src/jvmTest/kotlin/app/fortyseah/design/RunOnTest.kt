package app.fortyseah.design

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import app.fortyseah.screenkit.SETTLING_FRAMES
import app.fortyseah.screenkit.pixels
import app.fortyseah.screenkit.runOn
import app.fortyseah.screenkit.texts
import app.fortyseah.screenkit.whileComposed
import java.awt.EventQueue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** A scene has one thread, draws on only until it is still, and frees each frame but the one handed back, and its pixels at the end. */
class RunOnTest {
    @Test
    fun noMoreFramesLeaveTheFirstOpen() =
        whileComposed(content = {}) { scene ->
            scene.render().use { first -> assertFalse(scene.runOn(0, first).isClosed) }
        }

    @Test
    fun moreFramesCloseTheFirstAndLeaveTheLastOpen() =
        whileComposed(content = { Moving() }) { scene ->
            val first = scene.render()
            scene.runOn(2, first).use { last ->
                assertTrue(first.isClosed)
                assertFalse(last.isClosed)
            }
        }

    @Test
    fun aStillSceneIsDrawnNoFurther() =
        whileComposed(content = {}) { scene ->
            scene.render().use { first -> assertSame(first, scene.runOn(SETTLING_FRAMES, first)) }
        }

    @Test
    fun aStateWrittenSinceTheLastFrameIsStillDrawn() {
        var text by mutableStateOf("before")
        whileComposed(content = { Text(text) }) { scene ->
            val first = scene.render()
            text = "after"
            scene.runOn(SETTLING_FRAMES, first).close()
            assertEquals(listOf("after"), scene.texts())
        }
    }

    /** Two threads at one scene fail at random, on a slow machine mostly. */
    @Test
    fun aSceneIsDrawnOnTheThreadComposeTidiesItOn() {
        val threads = mutableSetOf(whileComposed(content = {}) { EventQueue.isDispatchThread() })
        whileComposed(content = { threads += EventQueue.isDispatchThread() }) {}
        assertEquals(setOf(true), threads)
    }

    /** Something that never comes to rest. */
    @Composable
    private fun Moving() {
        val turn by rememberInfiniteTransition().animateFloat(0f, 1f, infiniteRepeatable(tween()))
        Box(Modifier.size(1.dp).alpha(turn))
    }

    @Test
    fun aScenesPixelsAreFreedOnceItIsDoneWith() {
        val pixels = whileComposed(content = {}) { scene -> scene.pixels().also { assertFalse(it.isClosed) } }
        assertTrue(pixels.isClosed)
    }
}
