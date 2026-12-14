package app.fortyseah.ui.parts

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ripple
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role

/**
 * The one tap for anything that is not already a shared button, chip or row: Compose's own `clickable` with the
 * app's single touch feedback, so a later change of feel is made here alone. [label] names the action aloud.
 */
fun Modifier.press(
    onClick: () -> Unit,
    role: Role = Role.Button,
    label: String? = null,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
): Modifier = clickable(interactionSource, ripple(), enabled, label, role, onClick)
