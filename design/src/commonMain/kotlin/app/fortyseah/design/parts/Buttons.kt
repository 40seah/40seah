package app.fortyseah.design.parts

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import app.fortyseah.design.res.Res
import app.fortyseah.design.res.decrease
import app.fortyseah.design.res.file_not_saved
import app.fortyseah.design.res.file_saved
import app.fortyseah.design.res.file_working
import app.fortyseah.design.res.increase
import app.fortyseah.design.theme.CapFontScale
import app.fortyseah.design.theme.Corner
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.LineIconView
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.color
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * A page's main button, with a gap above it [afterFields] and [detail] under its label. [passed] is how much of a
 * countdown on it is over, from 0 to 1; a screen reader says a tap does [action], where the label does not.
 */
@Composable
fun MainButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    afterFields: Boolean = false,
    fill: Color = color(LocalPalette.current.text),
    onFill: Color = color(LocalPalette.current.background),
    detail: String? = null,
    passed: Float = 0f,
    action: String? = null,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier =
            Modifier
                .then(if (afterFields) Modifier.padding(top = Space.Small) else Modifier)
                .fillMaxWidth()
                .then(if (action != null) Modifier.semantics { onClick(action, null) } else Modifier),
        colors = ButtonDefaults.buttonColors(containerColor = fill, contentColor = onFill),
        contentPadding = PaddingValues(),
    ) {
        Box(Modifier.fillMaxWidth().heightIn(min = Sizes.Button), contentAlignment = Alignment.Center) {
            // The part of the countdown already passed, darker, filling in the reading direction.
            Box(Modifier.matchParentSize()) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(passed).background(Color.Black.copy(alpha = PASSED_SHADE)))
            }
            Column(
                Modifier.padding(ButtonDefaults.ContentPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(label, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                if (detail != null) {
                    Text(detail, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

private const val PASSED_SHADE = 0.22f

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

/** A quiet action in words: Cancel, Remove, a dialog's OK. [tint] colors it; [atEdge] lines it up with a text above. */
@Composable
fun QuietButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = color(LocalPalette.current.text),
    enabled: Boolean = true,
    atEdge: Boolean = false,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = Sizes.Touch),
        contentPadding = if (atEdge) PaddingValues() else ButtonDefaults.TextButtonContentPadding,
    ) {
        Text(label, color = if (enabled) tint else color(LocalPalette.current.textDisabled))
    }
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

/** − or + of a [Stepper], named aloud as Increase or Decrease. It does not grow with the text, which would cut it off. */
@Composable
internal fun StepButton(
    up: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) = CapFontScale(1f) {
    val p = LocalPalette.current
    TextButton(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        colors =
            ButtonDefaults.textButtonColors(
                contentColor = color(p.text),
                disabledContentColor = color(p.textDisabled),
            ),
        modifier = iconButton(stringResource(if (up) Res.string.increase else Res.string.decrease)),
    ) { Text(if (up) "+" else "−", style = MaterialTheme.typography.headlineMedium) }
}

/**
 * An action shown as an icon alone, such as Back or Close, named aloud by [description]; [filled] sets it on a disc.
 * The [dot] says that something is wrong, which [description] has to say too.
 */
@Composable
fun IconAction(
    icon: LineIcon,
    description: String,
    onClick: () -> Unit,
    filled: Boolean = false,
    dot: Boolean = false,
) {
    val p = LocalPalette.current
    IconButton(
        onClick = onClick,
        modifier = iconButton(description).showcased(description, onTap = onClick),
        colors =
            IconButtonDefaults.iconButtonColors(
                containerColor = if (filled) color(p.surfaceMuted) else Color.Transparent,
                contentColor = color(p.text),
            ),
    ) { BadgedBox({ if (dot) Badge(containerColor = color(p.problem)) }) { ButtonIcon(icon) } }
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

/** A switch of three levels, [filled], [outlined] or off and plain: the [state] reads by shape, not colour. */
@Composable
fun LevelIcon(
    name: String,
    state: String,
    filled: Boolean,
    outlined: Boolean,
    onTap: () -> Unit,
    content: @Composable (ink: Color) -> Unit,
) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(Corner.Small)
    Box(
        Modifier
            .size(Sizes.Touch)
            .clip(shape)
            .then(
                when {
                    filled -> Modifier.background(color(p.text), shape)
                    outlined -> Modifier.border(Sizes.Outline, color(p.text), shape)
                    else -> Modifier
                },
            ).press(onTap, description = "$name, $state"),
        contentAlignment = Alignment.Center,
    ) {
        content(
            when {
                filled -> color(p.background)
                outlined -> color(p.text)
                else -> color(p.textMuted)
            },
        )
    }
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
    modifier: Modifier = Modifier,
    strong: Boolean = false,
    label: String? = null,
) {
    val p = LocalPalette.current
    Row(
        onClick?.let {
            modifier
                .clip(RoundedCornerShape(Corner.Small))
                .press(it, label = label)
                .heightIn(min = Sizes.Touch)
                .padding(horizontal = Space.Small)
        } ?: modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.Tight),
    ) {
        TermText(
            text,
            MaterialTheme.typography.run { if (strong) bodyMedium else bodySmall },
            color(if (strong) p.text else p.textMuted),
            Modifier.weight(1f, false),
            TextAlign.Center,
        )
        if (onClick != null) LineIconView(LineIcon.FORWARD, color(p.textMuted), size = Sizes.InlineIcon)
    }
}
