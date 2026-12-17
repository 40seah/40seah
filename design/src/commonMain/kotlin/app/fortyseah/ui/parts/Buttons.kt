package app.fortyseah.ui.parts

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import app.fortyseah.design.res.Res
import app.fortyseah.design.res.decrease
import app.fortyseah.design.res.file_not_saved
import app.fortyseah.design.res.file_saved
import app.fortyseah.design.res.file_working
import app.fortyseah.design.res.increase
import app.fortyseah.design.res.setup_skip
import app.fortyseah.ui.theme.Corner
import app.fortyseah.ui.theme.LineIcon
import app.fortyseah.ui.theme.LineIconView
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Sizes
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.theme.color
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** The main button at the bottom of a card, a sheet or a first-run step; [afterFields] leaves a gap above it. */
@Composable
fun MainButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    afterFields: Boolean = false,
) {
    val p = LocalPalette.current
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier =
            Modifier
                .then(if (afterFields) Modifier.padding(top = Space.Small) else Modifier)
                .fillMaxWidth()
                .height(Sizes.Button),
        colors = ButtonDefaults.buttonColors(containerColor = color(p.text), contentColor = color(p.background)),
    ) { Text(label, style = MaterialTheme.typography.titleMedium) }
}

/** The platform's way to save a file where the person picks: its name, its bytes, and true once it is written. */
typealias SaveFile = (name: String, bytes: ByteArray, onDone: (Boolean) -> Unit) -> Unit

/**
 * The main button, after fields, that saves a file where the person picks through [saveFile] (the platform's), says
 * whether it was saved, and once it was, calls [onSaved]. [file] makes the file's name and bytes; it must not throw.
 */
@Composable
fun SaveFileButton(
    label: String,
    file: suspend () -> Pair<String, ByteArray>,
    saveFile: SaveFile,
    enabled: Boolean = true,
    onSaved: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    var working by remember { mutableStateOf(false) }
    var saved by rememberSaveable { mutableStateOf<Boolean?>(null) }
    MainButton(label, {
        working = true
        saved = null
        scope.launch {
            val (name, bytes) = file()
            saveFile(name, bytes) {
                working = false
                saved = it
                if (it) onSaved()
            }
        }
    }, enabled && !working, afterFields = true)
    when {
        working -> Note(stringResource(Res.string.file_working))
        saved != null -> Note(stringResource(if (saved == true) Res.string.file_saved else Res.string.file_not_saved))
    }
}

/** The main button with a quiet [skipLabel] under it, Skip unless told otherwise, when [onSkip] is given. */
@Composable
fun MainButtonOrSkip(
    label: String,
    onClick: () -> Unit,
    onSkip: (() -> Unit)?,
    enabled: Boolean = true,
    skipLabel: String = stringResource(Res.string.setup_skip),
) {
    Column(Modifier.fillMaxWidth()) {
        MainButton(label, onClick, enabled)
        if (onSkip != null) QuietButton(skipLabel, onSkip, Modifier.fillMaxWidth())
    }
}

/** A quiet action in words: Skip, Cancel, Remove, Not yet, a dialog's OK. [tint] is the text's color. */
@Composable
fun QuietButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = color(LocalPalette.current.text),
) {
    TextButton(onClick = onClick, modifier = modifier.heightIn(min = Sizes.Touch)) { Text(label, color = tint) }
}

/** An outlined button for an action that stands on its own line, such as Unlock. */
@Composable
fun OutlineButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    OutlinedButton(onClick = onClick, enabled = enabled, modifier = modifier.heightIn(min = Sizes.Touch)) {
        Text(label, color = color(LocalPalette.current.text))
    }
}

/** "‹" or "›" beside a date, moving to the previous or next one; the glyph mirrors in right-to-left text. */
@Composable
fun ArrowButton(
    sign: String,
    description: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) = SignButton(sign, description, enabled, MaterialTheme.typography.headlineSmall, Modifier, onClick)

/** − or + beside a number. */
@Composable
fun StepButton(
    up: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) = SignButton(
    if (up) "+" else "−",
    stringResource(if (up) Res.string.increase else Res.string.decrease),
    enabled,
    MaterialTheme.typography.headlineMedium,
    Modifier.size(Sizes.Touch),
    onClick,
)

/** A button that is one sign, named for screen readers by [description]. */
@Composable
private fun SignButton(
    sign: String,
    description: String,
    enabled: Boolean,
    style: TextStyle,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val p = LocalPalette.current
    TextButton(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        modifier = modifier.semantics { contentDescription = description },
    ) { Text(sign, style = style, color = color(if (enabled) p.text else p.textDisabled)) }
}

/**
 * An action shown as an icon alone, such as Back or Close, named aloud by [description]; [filled] sets it on a disc.
 */
@Composable
fun IconAction(
    icon: LineIcon,
    description: String,
    onClick: () -> Unit,
    filled: Boolean = false,
) {
    val p = LocalPalette.current
    IconButton(
        onClick = onClick,
        modifier = iconButton(description),
        colors =
            IconButtonDefaults.iconButtonColors(
                containerColor = if (filled) color(p.surfaceMuted) else Color.Transparent,
                contentColor = color(p.text),
            ),
    ) { ButtonIcon(icon) }
}

/**
 * An on/off setting shown as an icon alone: in full ink (inverted) while [checked], outlined while off, so it never
 * looks like an [IconAction] beside it. Screen readers say [description] and whether it is on.
 */
@Composable
fun IconToggle(
    icon: LineIcon,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val p = LocalPalette.current
    IconToggleButton(
        checked,
        onCheckedChange,
        iconButton(description).then(
            if (checked) Modifier else Modifier.border(Sizes.Outline, color(p.border), CircleShape),
        ),
        colors =
            IconButtonDefaults.iconToggleButtonColors(
                contentColor = color(p.text),
                checkedContainerColor = color(p.text),
                checkedContentColor = color(p.background),
            ),
    ) { ButtonIcon(icon) }
}

private fun iconButton(description: String) = Modifier.size(Sizes.Touch).semantics { contentDescription = description }

@Composable
private fun ButtonIcon(icon: LineIcon) = LineIconView(icon, LocalContentColor.current, size = Sizes.ToolbarIcon)

/**
 * A line of text that opens something else, with a chevron to show it can, such as a day ahead on Today. With no
 * [onClick] it is the same line as plain text. [label] names the action aloud.
 */
@Composable
fun LinkLine(
    text: String,
    onClick: (() -> Unit)?,
    strong: Boolean = false,
    label: String? = null,
) {
    val p = LocalPalette.current
    Row(
        onClick?.let {
            Modifier
                .clip(RoundedCornerShape(Corner.Small))
                .press(it, label = label)
                .heightIn(min = Sizes.Touch)
                .padding(horizontal = Space.Small)
        } ?: Modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.Tight),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.run { if (strong) bodyMedium else bodySmall },
            color = color(if (strong) p.text else p.textMuted),
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f, false),
        )
        if (onClick != null) LineIconView(LineIcon.FORWARD, color(p.textMuted), size = Sizes.InlineIcon)
    }
}
