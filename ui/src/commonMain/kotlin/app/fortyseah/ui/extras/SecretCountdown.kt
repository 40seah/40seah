package app.fortyseah.ui.extras

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.pointerInput
import app.fortyseah.ui.model.Action
import app.fortyseah.ui.model.Ring
import app.fortyseah.ui.model.TodayView

/** Whether the user turned animations off on the phone; the extras then hold still. */
val LocalReduceMotion = staticCompositionLocalOf { false }

/**
 * The hidden countdown on Today (docs/adr, "Hidden extras"). Holding an empty part of the screen for [HOLD_MILLIS] arms it at
 * [START]; each tap after that counts one down, and the tap that reaches zero fires and disarms it. It lives only
 * in memory: nothing about it is ever stored, logged, exported or backed up.
 */
class SecretCountdown(
    private val start: Int = START,
) {
    /** Taps left, or null when not armed. */
    var left: Int? by mutableStateOf(null)
        private set

    fun arm() {
        left = start
    }

    /** One tap; true when this tap reaches zero. Does nothing unless armed. */
    fun tap(): Boolean {
        val now = left ?: return false
        left = if (now > 1) now - 1 else null
        return now == 1
    }

    fun reset() {
        left = null
    }

    companion object {
        const val START = 5
        const val HOLD_MILLIS = 5_000L

        /** A countdown left this long without a tap quietly disarms. */
        const val IDLE_MILLIS = 10_000L
    }
}

/**
 * Whether the celebration may run: only while permitted, with no onah, bedikah or open shailah. A permitted Today
 * is the one with the green countdown ring.
 */
fun celebrationAllowed(view: TodayView?): Boolean =
    view != null && view.ring is Ring.Countdown && view.action != Action.SHAILAH

/**
 * Calls [onHold] when a finger rests on this element for [millis] without lifting, and [onTap] for a press that
 * lifts sooner. Presses a child element handles, such as a button's, never reach it.
 */
fun Modifier.holdOrTap(
    millis: Long,
    onHold: () -> Unit,
    onTap: () -> Unit,
): Modifier =
    composed {
        val hold by rememberUpdatedState(onHold)
        val tap by rememberUpdatedState(onTap)
        pointerInput(millis) {
            awaitEachGesture {
                awaitFirstDown()
                // true: lifted; false: the press was taken over or left; null: still down after [millis].
                val lifted = withTimeoutOrNull(millis) { waitForUpOrCancellation() != null }
                when (lifted) {
                    true -> {
                        tap()
                    }

                    false -> {}

                    null -> {
                        hold()
                        waitForUpOrCancellation()
                    }
                }
            }
        }
    }
