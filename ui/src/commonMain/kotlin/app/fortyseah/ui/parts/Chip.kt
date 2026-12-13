package app.fortyseah.ui.parts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import app.fortyseah.ui.theme.LineIcon
import app.fortyseah.ui.theme.LineIconView
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Sizes
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.theme.color

/**
 * The one chip of the app: a pill to pick from a few choices or to press. Off, it is outlined in [outline] with
 * text in [ink]; [filled], it takes [tint] with text in [onTint]. A [selected] chip is one of a set of choices for
 * screen readers (put the set in a `selectableGroup`), and is filled unless told otherwise; with [selected] null
 * the chip is a plain button. A [dot] in the tint, or an [icon] in the text's color, goes before the text.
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
            Modifier.clickable(role = Role.Button, onClick = onClick)
        }
    Surface(
        color = if (filled) tint else color(LocalPalette.current.surface),
        contentColor = if (filled) onTint else ink,
        shape = CircleShape,
        border = BorderStroke(Sizes.Outline, if (filled) tint else outline),
        modifier = modifier.heightIn(min = Sizes.Touch).clip(CircleShape).then(tap),
    ) {
        Row(
            Modifier.heightIn(min = Sizes.Touch).padding(horizontal = Space.Large),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.Small),
        ) {
            if (dot) Box(Modifier.size(Sizes.Dot).clip(CircleShape).background(if (filled) onTint else tint))
            icon?.let { LineIconView(it, LocalContentColor.current, size = Sizes.InlineIcon) }
            Text(text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/**
 * A row of chips in a section, wrapping onto more lines, under an optional muted [title], such as how long before
 * a reminder. With [choices] the chips are one set of choices for screen readers; without, they are buttons.
 * [centered] puts them in the middle, as under Today's status.
 */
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
                modifier = Modifier.padding(bottom = Space.Tight).semantics { heading() },
            )
        }
        FlowRow(
            Modifier.fillMaxWidth().then(if (choices) Modifier.selectableGroup() else Modifier),
            horizontalArrangement =
                Arrangement.spacedBy(Space.Small, if (centered) Alignment.CenterHorizontally else Alignment.Start),
            verticalArrangement = Arrangement.spacedBy(Space.Small),
        ) { chips() }
    }
}
