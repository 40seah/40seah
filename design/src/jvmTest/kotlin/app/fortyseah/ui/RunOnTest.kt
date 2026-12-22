package app.fortyseah.ui

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** A scene frees each frame it is done with, leaving the one it hands back to read, and its own pixels at the end. */
class RunOnTest {
    @Test
    fun noMoreFramesLeaveTheFirstOpen() =
        whileComposed(content = {}) { scene ->
            scene.render().use { first -> assertFalse(scene.runOn(0, first).isClosed) }
        }

    @Test
    fun moreFramesCloseTheFirstAndLeaveTheLastOpen() =
        whileComposed(content = {}) { scene ->
            val first = scene.render()
            scene.runOn(2, first).use { last ->
                assertTrue(first.isClosed)
                assertFalse(last.isClosed)
            }
        }

    @Test
    fun aScenesPixelsAreFreedOnceItIsDoneWith() {
        val pixels = whileComposed(content = {}) { scene -> scene.pixels().also { assertFalse(it.isClosed) } }
        assertTrue(pixels.isClosed)
    }
}
