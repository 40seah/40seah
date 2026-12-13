package app.fortyseah.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.fortyseah.ui.parts.RowFrame
import app.fortyseah.ui.parts.Section
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.back
import app.fortyseah.ui.res.decrease
import app.fortyseah.ui.res.increase
import app.fortyseah.ui.theme.LineIcon
import app.fortyseah.ui.theme.LineIconView
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Sizes
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.theme.color
import org.jetbrains.compose.resources.stringResource

/**
 * One setting card: a title with Back, the card's content in a scrolling column, and an optional [bottom] row for
 * the main button. Used both in Settings and as a first-run step.
 */
@Composable
fun CardPage(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    bottom: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = LocalPalette.current
    Column(modifier.fillMaxSize().background(color(p.background)).safeDrawingPadding()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = Sizes.Row).padding(horizontal = Space.Tight),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                BackButton(onBack)
            } else {
                Spacer(Modifier.width(Space.Large))
            }
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                color = color(p.text),
                modifier = Modifier.semantics { heading() },
            )
        }
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = Space.Large, end = Space.Large, bottom = Space.End),
            content = content,
        )
        if (bottom != null) {
            Box(Modifier.fillMaxWidth().padding(horizontal = Space.Large, vertical = Space.Page)) { bottom() }
        }
    }
}

/** Back: an arrow pointing against the reading direction. */
@Composable
fun BackButton(onBack: () -> Unit) {
    val label = stringResource(Res.string.back)
    IconButton(onClick = onBack, modifier = Modifier.semantics { contentDescription = label }) {
        LineIconView(LineIcon.BACK, color(LocalPalette.current.text), size = Sizes.ToolbarIcon)
    }
}

/** "‹" or "›" beside a date, moving to the previous or next one; the glyph mirrors in right-to-left text. */
@Composable
fun ArrowButton(
    sign: String,
    description: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val p = LocalPalette.current
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.semantics { contentDescription = description },
    ) {
        Text(
            sign,
            style = MaterialTheme.typography.headlineSmall,
            color = color(if (enabled) p.text else p.textDisabled),
        )
    }
}

/** Muted explanatory text on a card. */
@Composable
fun Note(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = color(LocalPalette.current.textMuted),
        modifier = modifier.padding(horizontal = Space.Large, vertical = Space.Small),
    )
}

/** One option of a choice, in a [Section], with a radio button at the end; the whole row is the touch target. */
@Composable
fun ChoiceRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    note: String? = null,
    enabled: Boolean = true,
) {
    val p = LocalPalette.current
    RowFrame(
        Modifier.selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick),
        icon = null,
        title = label,
        detail = note,
        enabled = enabled,
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            enabled = enabled,
            colors = RadioButtonDefaults.colors(selectedColor = color(p.text), unselectedColor = color(p.textMuted)),
        )
    }
}

/** A [Section] of [ChoiceRow]s, which screen readers announce as one group ("2 of 3"). */
@Composable
fun ChoiceSection(
    title: String? = null,
    choices: @Composable () -> Unit,
) = Section(title, Modifier.selectableGroup(), choices)

/** An on-off setting, in a [Section], with an optional muted [note] under it; the whole row toggles. */
@Composable
fun ToggleRow(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    note: String? = null,
) {
    val p = LocalPalette.current
    RowFrame(
        Modifier.toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChange),
        icon = null,
        title = label,
        detail = note,
        enabled = enabled,
    ) {
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors =
                SwitchDefaults.colors(
                    checkedTrackColor = color(p.text),
                    checkedThumbColor = color(p.background),
                ),
        )
    }
}

/**
 * A row of chips in a section, under an optional muted [title], such as how long before a reminder. With [choices]
 * the chips are one set of choices for screen readers; without, they are buttons.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChipsBlock(
    title: String?,
    choices: Boolean = true,
    chips: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(start = Space.Large, end = Space.Large, bottom = Space.Small)) {
        if (title != null) {
            Text(title, style = MaterialTheme.typography.bodySmall, color = color(LocalPalette.current.textMuted))
        }
        FlowRow(
            if (choices) Modifier.selectableGroup() else Modifier,
            horizontalArrangement = Arrangement.spacedBy(Space.Small),
            verticalArrangement = Arrangement.spacedBy(Space.Small),
        ) { chips() }
    }
}

/** A number with − and + buttons, for whole numbers and tenths of a degree alike. */
@Composable
fun Stepper(
    value: String,
    canDown: Boolean,
    canUp: Boolean,
    onDown: () -> Unit,
    onUp: () -> Unit,
) {
    val p = LocalPalette.current
    val less = stringResource(Res.string.decrease)
    val more = stringResource(Res.string.increase)
    Row(
        Modifier.fillMaxWidth().padding(vertical = Space.Medium),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        StepButton("−", less, canDown, onDown)
        Text(
            value,
            style = MaterialTheme.typography.headlineMedium,
            color = color(p.text),
            modifier = Modifier.padding(horizontal = Space.Section),
        )
        StepButton("+", more, canUp, onUp)
    }
}

@Composable
private fun StepButton(
    sign: String,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val p = LocalPalette.current
    TextButton(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        modifier = Modifier.size(Sizes.Touch).semantics { contentDescription = description },
    ) {
        Text(
            sign,
            style = MaterialTheme.typography.headlineMedium,
            color = color(if (enabled) p.text else p.textDisabled),
        )
    }
}

/** The main button at the bottom of a card or first-run step. */
@Composable
fun MainButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val p = LocalPalette.current
    androidx.compose.material3.Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().height(Sizes.Button),
        colors =
            androidx.compose.material3.ButtonDefaults.buttonColors(
                containerColor = color(p.text),
                contentColor = color(p.background),
            ),
    ) { Text(label, style = MaterialTheme.typography.titleMedium) }
}

/** A quiet secondary action, such as Skip. */
@Composable
fun QuietButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TextButton(onClick = onClick, modifier = modifier.heightIn(min = Sizes.Touch)) {
        Text(label, color = color(LocalPalette.current.text))
    }
}
