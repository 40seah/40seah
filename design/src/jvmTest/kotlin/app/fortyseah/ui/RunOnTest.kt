package app.fortyseah.ui

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Running a scene on frees each frame it is done with, and leaves the one it hands back to read. */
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
}
