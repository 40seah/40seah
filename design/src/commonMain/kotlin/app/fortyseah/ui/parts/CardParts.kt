package app.fortyseah.ui.parts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import app.fortyseah.design.res.Res
import app.fortyseah.design.res.back
import app.fortyseah.design.res.cancel
import app.fortyseah.ui.theme.LineIcon
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Sizes
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.theme.color
import org.jetbrains.compose.resources.stringResource

/**
 * A setting card or first-run step: a title with Back, a scrolling body, and a [bottom] row that scrolls after the
 * body while the keyboard is open. With no [title], the body sits in the middle of the page, as on Welcome.
 */
@Composable
fun CardPage(
    title: String?,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    bottom: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = LocalPalette.current
    val ime = WindowInsets.ime
    val density = LocalDensity.current
    // Compose's isImeVisible is Android's alone; the inset is on every platform. Derived, so the keyboard's slide
    // recomposes the page only when it opens or closes.
    val typing by remember(ime, density) { derivedStateOf { ime.getBottom(density) > 0 } }
    // Movable, so what the bottom row remembers survives the move when the keyboard opens or closes.
    val latestBottom by rememberUpdatedState(bottom)
    val bottomRow = remember { movableContentOf { latestBottom?.invoke() } }
    Column(modifier.fillMaxSize().background(color(p.background)).safeDrawingPadding()) {
        if (title != null) PageHeader(title, onBack)
        BoxWithConstraints(Modifier.weight(1f)) {
            Column(
                Modifier.scrollingPage(minHeight = maxHeight),
                verticalArrangement = if (title == null) Arrangement.Center else Arrangement.Top,
            ) {
                content()
                if (typing && bottom != null) Box(Modifier.padding(top = Space.Page)) { bottomRow() }
            }
        }
        if (!typing && bottom != null) {
            Box(Modifier.fillMaxWidth().padding(horizontal = Space.Large, vertical = Space.Page)) { bottomRow() }
        }
    }
}

/**
 * The top row of a page: Back and a large [title] at the start, or on a [sheet] Close on a disc and a small centered
 * title. With no [onClose] the title stands alone.
 */
@Composable
fun PageHeader(
    title: String,
    onClose: (() -> Unit)?,
    sheet: Boolean = false,
) {
    val type = MaterialTheme.typography
    // The phone's Back does what this page's own Back or Close does, so the page on top answers it.
    onClose?.let { OnBack(action = it) }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = if (sheet) Sizes.Touch else Sizes.Row)
            .then(if (sheet) Modifier else Modifier.padding(horizontal = Space.Tight)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            onClose == null -> Spacer(Modifier.width(Space.Large))
            sheet -> IconAction(LineIcon.CLOSE, stringResource(Res.string.cancel), onClose, filled = true)
            else -> IconAction(LineIcon.BACK, stringResource(Res.string.back), onClose)
        }
        Text(
            title,
            style = if (sheet) type.titleSmall else type.titleLarge,
            color = color(LocalPalette.current.text),
            textAlign = if (sheet) TextAlign.Center else null,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (sheet) Spacer(Modifier.width(Sizes.Touch))
    }
}

/**
 * Runs [action] for the phone's Back, the iPhone's back swipe or Escape on the desktop, while [enabled]. The page
 * composed last answers it; with none enabled, Back is the phone's.
 */
@Composable
fun OnBack(
    enabled: Boolean = true,
    action: () -> Unit,
) = NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), enabled, onBackCompleted = action)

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
        label,
        Modifier.selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick),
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
        label,
        Modifier.toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChange),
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
