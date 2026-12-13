package app.fortyseah.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.back
import app.fortyseah.ui.res.decrease
import app.fortyseah.ui.res.increase
import app.fortyseah.ui.theme.LocalPalette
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
            Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                BackButton(onBack)
            } else {
                Spacer(Modifier.width(16.dp))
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
                .padding(horizontal = 20.dp),
            content = content,
        )
        if (bottom != null) {
            Box(Modifier.fillMaxWidth().padding(20.dp)) { bottom() }
        }
    }
}

/** Back: an arrow pointing against the reading direction. */
@Composable
fun BackButton(onBack: () -> Unit) {
    val label = stringResource(Res.string.back)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    IconButton(onClick = onBack, modifier = Modifier.semantics { contentDescription = label }) {
        val ink = color(LocalPalette.current.text)
        Canvas(Modifier.size(24.dp).graphicsLayer { scaleX = if (rtl) -1f else 1f }) {
            val u = size.width / 24f
            val w = 2f * u
            drawLine(ink, Offset(19f * u, 12f * u), Offset(5f * u, 12f * u), w, StrokeCap.Round)
            drawLine(ink, Offset(5f * u, 12f * u), Offset(11f * u, 6f * u), w, StrokeCap.Round)
            drawLine(ink, Offset(5f * u, 12f * u), Offset(11f * u, 18f * u), w, StrokeCap.Round)
        }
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

/** A row in a list that opens a card: its title and, under it, the current value. */
@Composable
fun SettingRow(
    title: String,
    value: String?,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val p = LocalPalette.current
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, color = color(p.text))
        if (value != null) {
            Text(value, style = MaterialTheme.typography.bodyMedium, color = color(p.textMuted))
        }
    }
    HorizontalDivider(color = color(p.border))
}

/** A small heading over a group of rows. */
@Composable
fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = color(LocalPalette.current.textMuted),
        modifier = Modifier.padding(top = 20.dp, bottom = 4.dp).semantics { heading() },
    )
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
        modifier = modifier.padding(vertical = 8.dp),
    )
}

/** One option of a choice, with a radio button; the whole row is the touch target. */
@Composable
fun ChoiceRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    note: String? = null,
    enabled: Boolean = true,
) {
    val p = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            enabled = enabled,
            colors = RadioButtonDefaults.colors(selectedColor = color(p.text), unselectedColor = color(p.textMuted)),
        )
        Spacer(Modifier.width(12.dp))
        Column {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = color(if (enabled) p.text else p.textMuted))
            if (note != null) {
                Text(note, style = MaterialTheme.typography.bodySmall, color = color(p.textMuted))
            }
        }
    }
}

/** An on-off setting; the whole row toggles. */
@Composable
fun ToggleRow(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    val p = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = 56.dp)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = color(p.text),
            modifier = Modifier.weight(1f),
        )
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
    val less = stringResource(Res.string.decrease)
    val more = stringResource(Res.string.increase)
    Row(
        Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        StepButton("−", less, canDown, onDown)
        Text(
            value,
            style = MaterialTheme.typography.headlineMedium,
            color = color(p.text),
            modifier = Modifier.padding(horizontal = 28.dp),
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
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.size(56.dp).semantics { contentDescription = description },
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
        modifier = Modifier.fillMaxWidth().height(52.dp),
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
    TextButton(onClick = onClick, modifier = modifier.heightIn(min = 48.dp)) {
        Text(label, color = color(LocalPalette.current.text))
    }
}
