package app.fortyseah.design.parts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.min
import app.fortyseah.design.res.Res
import app.fortyseah.design.res.back
import app.fortyseah.design.res.cancel
import app.fortyseah.design.res.two_parts
import app.fortyseah.design.theme.CapFontScale
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.WholeWords
import app.fortyseah.design.theme.color
import org.jetbrains.compose.resources.stringResource

/**
 * A place gone into, such as a setting card or a list: a title with Back and what stands at its [end], a scrolling body,
 * and a [bottom] row that scrolls after the body while the keyboard is open.
 */
@Composable
fun CardPage(
    title: String,
    onBack: (() -> Unit)?,
    bottom: (@Composable () -> Unit)? = null,
    end: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    PageFrame(top = { PageHeader(title, onBack, end = end) }, bottom) { content() }
}

/** The height a page's body shows at once, for what has to be seen whole; none outside a page. */
internal val LocalPageHeight = compositionLocalOf { Dp.Infinity }

/**
 * A square as wide as there is room, up to [widest], and whole on its page, such as a QR code. What has to show over it at
 * the same time, as over the compass, is [under] high.
 */
@Composable
fun Modifier.wholeSquare(
    widest: Dp,
    under: Dp = Dp.Hairline,
): Modifier = widthIn(max = min(widest, LocalPageHeight.current - under)).fillMaxWidth().aspectRatio(1f)

/**
 * What every page with a foot stands on: a [top] row, a scrolling body told whether it is roomy enough for a picture,
 * and a [bottom] row, which scrolls after the body where [bottomScrolls] or the keyboard is open.
 */
@Composable
internal fun PageFrame(
    top: @Composable () -> Unit,
    bottom: (@Composable () -> Unit)?,
    bottomScrolls: Boolean = false,
    content: @Composable ColumnScope.(roomy: Boolean) -> Unit,
) {
    val ime = WindowInsets.ime
    val density = LocalDensity.current
    // Compose's isImeVisible is Android's alone; the inset is on every platform. Derived, so the keyboard's slide
    // recomposes the page only when it opens or closes.
    val typing by remember(ime, density) { derivedStateOf { ime.getBottom(density) > 0 } }
    // Movable, so what the bottom row remembers survives the move when the keyboard opens or closes.
    val latestBottom by rememberUpdatedState(bottom)
    val bottomRow = remember { movableContentOf { latestBottom?.invoke() } }
    val pinned = !typing && !bottomScrolls
    Column(Modifier.wholePage()) {
        top()
        BoxWithConstraints(Modifier.weight(1f)) {
            // The picture, and as much again for the text, which larger letters fill both across and down.
            val roomy = !typing && maxHeight >= Sizes.Picture * (1 + density.fontScale * density.fontScale)
            CompositionLocalProvider(LocalPageHeight provides maxHeight) {
                Column(Modifier.scrollingPage(minHeight = maxHeight)) {
                    content(roomy)
                    if (!pinned && bottom != null) Box(Modifier.padding(top = Space.Page)) { bottomRow() }
                }
            }
        }
        if (pinned && bottom != null) PageFoot(bottomRow)
    }
}

/** The row pinned at the foot of a page, such as a step's button. */
@Composable
internal fun PageFoot(row: @Composable () -> Unit) =
    Box(Modifier.fillMaxWidth().padding(horizontal = Space.Large, vertical = Space.Page)) { row() }

/**
 * The top row of a page: Back, a large [title] and its [end], or on a [sheet] Close on a disc and a small centered
 * title, or Back where it [closes] nothing. With no [onClose] the title stands alone; the phone's Back is the app's.
 */
@Composable
fun PageHeader(
    title: String,
    onClose: (() -> Unit)?,
    sheet: Boolean = false,
    closes: Boolean = sheet,
    end: @Composable () -> Unit = {},
) {
    val type = MaterialTheme.typography
    HeaderRow(onClose, sheet, closes) {
        Text(
            title,
            style = if (sheet) type.titleSmall else type.titleLarge,
            color = color(LocalPalette.current.text),
            textAlign = if (sheet) TextAlign.Center else null,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (sheet) Spacer(Modifier.width(Sizes.Touch)) else end()
    }
}

/** The top row of a page: Back, or Close on a disc where it [closes], if there is an [onClose], then [content]. */
@Composable
internal fun HeaderRow(
    onClose: (() -> Unit)?,
    sheet: Boolean = false,
    closes: Boolean = sheet,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = if (sheet) Sizes.Touch else Sizes.Row)
            .then(if (sheet) Modifier else Modifier.padding(horizontal = Space.Tight)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            onClose == null -> Spacer(Modifier.width(Space.Large))
            closes -> IconAction(LineIcon.CLOSE, stringResource(Res.string.cancel), onClose, filled = true)
            else -> IconAction(LineIcon.BACK, stringResource(Res.string.back), onClose)
        }
        content()
    }
}

/**
 * One option of a choice, in a [Section], with a radio button at the end; the whole row is the touch target. It may
 * [start] with a picture of the option, and have an [end] with a tap of its own, such as to remove it.
 */
@Composable
fun ChoiceRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    note: String? = null,
    enabled: Boolean = true,
    start: (@Composable () -> Unit)? = null,
    end: @Composable RowScope.() -> Unit = {},
) {
    val p = LocalPalette.current
    RowFrame(
        label,
        Modifier.selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick),
        detail = note,
        enabled = enabled,
        start = start,
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            enabled = enabled,
            colors = RadioButtonDefaults.colors(selectedColor = color(p.text), unselectedColor = color(p.textMuted)),
        )
        end()
    }
}

/**
 * One [ChoiceRow] per option in a [ChoiceSection], the [selected] one marked; each may have a muted [note] under
 * its [label] and a [picture] before it.
 */
@Composable
fun <T> Choices(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    title: String? = null,
    note: @Composable (T) -> String? = { null },
    picture: (@Composable (T) -> Unit)? = null,
    onPick: (T) -> Unit,
) = ChoiceSection(title) { ChoiceRows(options, selected, label, note, onPick, picture) }

@Composable
private fun <T> ChoiceRows(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    note: @Composable (T) -> String?,
    onPick: (T) -> Unit,
    picture: (@Composable (T) -> Unit)? = null,
) = options.forEach { option ->
    ChoiceRow(
        label(option),
        selected = option == selected,
        onClick = { onPick(option) },
        note = note(option),
        start = picture?.let { { it(option) } },
    )
}

/**
 * The [ChoiceRow]s of each [group] in a [Section] under its heading, in the order the groups come up. Screen readers
 * announce them all as one group.
 */
@Composable
fun <T> GroupedChoices(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    group: @Composable (T) -> String,
    onPick: (T) -> Unit,
) = Column(Modifier.selectableGroup()) {
    options.groupBy { group(it) }.forEach { (title, inside) ->
        Section(title) { ChoiceRows(inside, selected, label, note = { null }, onPick) }
    }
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
    RowFrame(
        label,
        Modifier.toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChange),
        detail = note,
        enabled = enabled,
    ) { RowSwitch(checked, enabled = enabled) }
}

/** An on-off setting that a tap opens: only the switch turns it, which a screen reader calls [switchName]. */
@Composable
fun OpenToggleRow(
    label: String,
    note: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    switchName: String,
    onClick: () -> Unit,
) = ListRow(label, detail = note, onClick = onClick, opens = false) {
    RowSwitch(checked, Modifier.semantics { contentDescription = switchName }, onChange)
}

@Composable
private fun RowSwitch(
    checked: Boolean,
    modifier: Modifier = Modifier,
    onChange: ((Boolean) -> Unit)? = null,
    enabled: Boolean = true,
) {
    val p = LocalPalette.current
    Switch(
        checked,
        onChange,
        modifier,
        enabled = enabled,
        colors =
            SwitchDefaults.colors(checkedTrackColor = color(p.text), checkedThumbColor = color(p.background)),
    )
}

/**
 * A [Section] of [rows], each with a check box under each of [columns], named once above them by [columnName]: for
 * choices made by row and column alike. A screen reader names each box by its row and column.
 */
@Composable
fun <R, C> CheckGrid(
    rows: List<R>,
    columns: List<C>,
    rowName: @Composable (R) -> String,
    columnName: @Composable (C) -> String,
    checked: (R, C) -> Boolean,
    onChange: (R, C, Boolean) -> Unit,
) {
    val p = LocalPalette.current
    val cell = Modifier.width(Sizes.GridColumn)
    Section(null) {
        LineWithEnd(
            Modifier.rowSpace(),
            end = {
                columns.forEach {
                    WholeWords(
                        columnName(it),
                        MaterialTheme.typography.labelMedium,
                        color(p.textMuted),
                        cell.semantics { heading() },
                    )
                }
            },
        ) {}
        rows.forEach { row ->
            val title = rowName(row)
            RowFrame(title) {
                columns.forEach { column ->
                    val on = checked(row, column)
                    val name = stringResource(Res.string.two_parts, title, columnName(column))
                    Box(
                        cell.toggleable(on, role = Role.Checkbox) { onChange(row, column, it) }.semantics {
                            contentDescription =
                                name
                        },
                        contentAlignment = Alignment.Center,
                    ) {
                        Checkbox(
                            on,
                            onCheckedChange = null,
                            colors =
                                CheckboxDefaults.colors(
                                    checkedColor = color(p.text),
                                    uncheckedColor = color(p.textMuted),
                                    checkmarkColor = color(p.background),
                                ),
                        )
                    }
                }
            }
        }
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
) = Stepper(canDown, canUp, onDown, onUp) {
    Text(
        value,
        style = MaterialTheme.typography.headlineMedium,
        color = color(LocalPalette.current.text),
        modifier = Modifier.padding(horizontal = Space.Section),
    )
}

/**
 * As [Stepper], for a value of words, which wrap or step down in size rather than push + off a small phone, and which a
 * screen reader says as they change. It does not grow with the phone's text, as its own buttons would cut off − and +.
 */
@Composable
fun WordsStepper(
    value: String,
    canDown: Boolean,
    canUp: Boolean,
    onDown: () -> Unit,
    onUp: () -> Unit,
) = CapFontScale(1f) {
    Stepper(canDown, canUp, onDown, onUp) {
        val ink = color(LocalPalette.current.text)
        val style = MaterialTheme.typography.headlineMedium
        WholeWords(value, style, ink, Modifier.weight(1f, fill = false).padding(horizontal = Space.Large).sayChanges())
    }
}

@Composable
private fun Stepper(
    canDown: Boolean,
    canUp: Boolean,
    onDown: () -> Unit,
    onUp: () -> Unit,
    value: @Composable RowScope.() -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = Space.Medium),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        StepButton(up = false, canDown, onDown)
        value()
        StepButton(up = true, canUp, onUp)
    }
}
