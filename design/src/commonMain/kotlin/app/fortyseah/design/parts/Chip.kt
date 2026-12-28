package app.fortyseah.design.parts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.fortyseah.design.theme.Corner
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.LineIconView
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.color

/**
 * The one chip of the app. A [selected] chip belongs to a set of choices for screen readers (in a
 * `selectableGroup`); with [selected] null it is a plain button.
 */
@Composable
fun Chip(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean? = null,
    filled: Boolean = selected == true,
    tint: Color = color(LocalPalette.current.text),
    onTint: Color = color(LocalPalette.current.background),
    ink: Color = color(LocalPalette.current.text),
    outline: Color = color(LocalPalette.current.border),
    dot: Boolean = false,
    icon: LineIcon? = null,
) {
    val tap =
        if (selected != null) {
            Modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
        } else {
            Modifier.press(onClick)
        }
    val shape = RoundedCornerShape(Corner.Chip)
    Surface(
        color = if (filled) tint else color(LocalPalette.current.surface),
        contentColor = if (filled) onTint else ink,
        shape = shape,
        border = BorderStroke(Sizes.Outline, if (filled) tint else outline),
        modifier = modifier.heightIn(min = Sizes.Touch).clip(shape).then(tap),
    ) {
        Row(
            Modifier.heightIn(min = Sizes.Touch).padding(horizontal = Space.Large, vertical = Space.Tight),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.Small),
        ) {
            if (dot) Box(Modifier.size(Sizes.Dot).clip(CircleShape).background(if (filled) onTint else tint))
            icon?.let { LineIconView(it, LocalContentColor.current, size = Sizes.InlineIcon) }
            Text(text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** With [choices] the chips are one set of choices for screen readers; without, they are buttons. */
@Composable
fun ChipsBlock(
    title: String?,
    choices: Boolean = true,
    centered: Boolean = false,
    chips: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(start = Space.Large, end = Space.Large, bottom = Space.Small)) {
        if (title != null) {
            Text(
                title,
                style = MaterialTheme.typography.bodySmall,
                color = color(LocalPalette.current.textMuted),
                // Clear of a card's edge or the hairline above, as a row's text is.
                modifier = Modifier.padding(top = Space.Small, bottom = Space.Tight).semantics { heading() },
            )
        }
        ChipsFlow(Modifier.fillMaxWidth(), choices, centered, chips)
    }
}

/** The chips of a [ChipsBlock] alone, going on to another line where they need it. */
@Composable
fun ChipsFlow(
    modifier: Modifier = Modifier,
    choices: Boolean = true,
    centered: Boolean = false,
    chips: @Composable () -> Unit,
) = FlowRow(
    modifier.then(if (choices) Modifier.selectableGroup() else Modifier),
    horizontalArrangement =
        Arrangement.spacedBy(Space.Small, if (centered) Alignment.CenterHorizontally else Alignment.Start),
    verticalArrangement = Arrangement.spacedBy(Space.Small),
) { chips() }
