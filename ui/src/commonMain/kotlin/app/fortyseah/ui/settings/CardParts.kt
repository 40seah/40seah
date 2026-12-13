package app.fortyseah.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import app.fortyseah.ui.parts.RowFrame
import app.fortyseah.ui.parts.Section
import app.fortyseah.ui.parts.StepButton
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.back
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

/**
 * One [ChoiceRow] per option in a [ChoiceSection], the [selected] one marked; each may have a muted [note] under
 * its [label].
 */
@Composable
fun <T> Choices(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    title: String? = null,
    note: @Composable (T) -> String? = { null },
    onPick: (T) -> Unit,
) = ChoiceSection(title) {
    options.forEach { ChoiceRow(label(it), selected = it == selected, onClick = { onPick(it) }, note = note(it)) }
}

/** A switch alone in a card of its own and, while it is on, what belongs to it ([more]) under it. */
@Composable
fun SwitchCard(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    note: String? = null,
    more: @Composable () -> Unit = {},
) {
    Section(null) {
        Column {
            ToggleRow(label, checked, onChange, note = note)
            if (checked) more()
        }
    }
}

/** A labelled line of text to type on a card; [secret] hides what is typed, for a passphrase. */
@Composable
fun LineField(
    value: String,
    label: String,
    secret: Boolean = false,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        label = { Text(label) },
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions =
            if (secret) {
                KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false)
            } else {
                KeyboardOptions.Default
            },
        modifier = Modifier.fillMaxWidth().padding(vertical = Space.Small),
    )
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
    Row(
        Modifier.fillMaxWidth().padding(vertical = Space.Medium),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        StepButton(up = false, canDown, onDown)
        Text(
            value,
            style = MaterialTheme.typography.headlineMedium,
            color = color(p.text),
            modifier = Modifier.padding(horizontal = Space.Section),
        )
        StepButton(up = true, canUp, onUp)
    }
}
