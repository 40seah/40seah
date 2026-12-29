package app.fortyseah.design.parts

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

/**
 * The one tap for what is not a shared button, chip or row; none with no [onClick]. [label] and [description] are said
 * aloud, [interactionSource] follows it, and a showcase's finger finds it unless not [showcased]: a part has it then.
 */
fun Modifier.press(
    onClick: (() -> Unit)?,
    role: Role = Role.Button,
    label: String? = null,
    description: String? = null,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    showcased: Boolean = true,
): Modifier =
    if (onClick == null) {
        this
    } else {
        showcased((description ?: label).takeIf { enabled && showcased }, interactionSource, onTap = onClick)
            .clickable(enabled, label, role, interactionSource, onClick)
            .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier)
    }

/**
 * Wraps a tap so it does nothing until a double tap that began on what was here before is over, such as on the
 * window or the first-run step this one took the place of.
 */
@Composable
fun rememberPastDoubleTap(): (() -> Unit) -> () -> Unit {
    val doubleTap = LocalViewConfiguration.current.doubleTapTimeoutMillis
    var past by remember { mutableStateOf(false) }
    // Counted in frames, not with delay, so it starts once this is drawn.
    LaunchedEffect(Unit) {
        val opened = withFrameMillis { it }
        while (!past) withFrameMillis { past = it - opened >= doubleTap }
    }
    return { tap -> { if (past) tap() } }
}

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
