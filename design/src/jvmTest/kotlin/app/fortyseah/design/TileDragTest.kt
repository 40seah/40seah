package app.fortyseah.design

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import app.fortyseah.design.parts.TileDrag
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Which tile a finger holds. What it is dropped on is tested on a page, in the app that has one. */
class TileDragTest {
    private var felt = 0
    private val feel =
        object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                felt++
            }
        }
    private val drag = TileDrag(feel, reach = 40f) { key, on -> error("$key was dropped on $on") }

    @Test
    fun aSecondFingerNeitherTakesTheHoldNorEndsIt() {
        drag.lift("first", Offset.Zero)
        drag.lift("second", Offset.Zero)
        assertEquals("first", drag.held)
        assertEquals(1, felt)
        drag.drop("second")
        drag.letGo("second")
        assertEquals("first", drag.held)
        drag.drop("first")
        assertNull(drag.held)
    }

    @Test
    fun nothingIsHeldWhileAnotherFingerRestsOnThePage() {
        drag.fingers = 2
        drag.lift("first", Offset.Zero)
        assertNull(drag.held)
    }
}
