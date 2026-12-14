package app.fortyseah.ui.parts

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

/**
 * The one tap for anything that is not already a shared button, chip or row, with the theme's touch feedback.
 * [label] names the action aloud; [description] names the element when it shows no text.
 */
fun Modifier.press(
    onClick: () -> Unit,
    role: Role = Role.Button,
    label: String? = null,
    description: String? = null,
    enabled: Boolean = true,
): Modifier =
    clickable(enabled = enabled, onClickLabel = label, role = role, onClick = onClick)
        .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier)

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
