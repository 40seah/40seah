package app.fortyseah.ui.theme

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

/**
 * A sideways swipe of at least [SWIPE_DP] calls [onMove] with 1 (toward the start of the line, as a page turns)
 * or -1 (back). [key] restarts the gesture when what it moves through changes.
 */
fun Modifier.swipeToMove(
    key: Any?,
    rtl: Boolean,
    onMove: (Int) -> Unit,
): Modifier =
    pointerInput(key, rtl) {
        val threshold = SWIPE_DP.dp.toPx()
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

private const val SWIPE_DP = 72
