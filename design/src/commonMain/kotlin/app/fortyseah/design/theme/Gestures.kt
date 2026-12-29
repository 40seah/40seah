package app.fortyseah.design.theme

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput

/**
 * A sideways swipe of at least [Sizes.SwipeToMove] calls [onMove] with 1 (toward the start of the line, as a page turns)
 * or -1 (back). [key] restarts the gesture when what it moves through changes.
 */
fun Modifier.swipeToMove(
    key: Any?,
    rtl: Boolean,
    onMove: (Int) -> Unit,
): Modifier =
    pointerInput(key, rtl) {
        val threshold = Sizes.SwipeToMove.toPx()
        var drag = 0f
        detectHorizontalDragGestures(
            onDragStart = { drag = 0f },
            onDragEnd = {
                val forward = if (rtl) drag > threshold else drag < -threshold
                val back = if (rtl) drag < -threshold else drag > threshold
                if (forward) {
                    onMove(1)
                } else if (back) {
                    onMove(-1)
                }
            },
        ) { _, amount -> drag += amount }
    }
