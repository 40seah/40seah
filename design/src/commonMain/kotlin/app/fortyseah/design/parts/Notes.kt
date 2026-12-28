package app.fortyseah.design.parts

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import app.fortyseah.design.theme.Corner
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.SHARED_ROW_FONT_SCALE
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.color
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** A small muted line that explains what is near it, such as the countdown's "Saving automatically". */
@Composable
fun Hint(
    text: String,
    modifier: Modifier = Modifier,
    align: TextAlign? = null,
) {
    TermText(
        text,
        MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal),
        color(LocalPalette.current.textMuted),
        modifier,
        align,
    )
}

/** Muted explanatory text on a card. */
@Composable
fun Note(
    text: String,
    modifier: Modifier = Modifier,
    align: TextAlign? = null,
) {
    TermText(
        text,
        MaterialTheme.typography.bodyMedium,
        color(LocalPalette.current.textMuted),
        modifier.padding(horizontal = Space.Large, vertical = Space.Small),
        align,
    )
}

/**
 * A [title] over a [Note], then [content] such as its buttons: the body of a notice or of an offer on a card. On a page of
 * several, [isHeading] lets a screen reader go from one title to the next.
 */
@Composable
fun TitledNote(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    isHeading: Boolean = false,
    content: @Composable () -> Unit = {},
) {
    Column(modifier.padding(vertical = Space.Small)) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = color(LocalPalette.current.text),
            modifier =
                Modifier
                    .padding(horizontal = Space.Large, vertical = Space.Small)
                    .semantics { if (isHeading) heading() },
        )
        Note(body)
        content()
    }
}

/** Has a screen reader say this text when it appears or changes in place, such as "Copied". */
fun Modifier.sayChanges(): Modifier = semantics { liveRegion = LiveRegionMode.Polite }

/** Says what was just done, one message at a time, at the foot of the page its [Bar] is on. */
@Stable
class Messages internal constructor(
    private val scope: CoroutineScope,
) {
    private val host = SnackbarHostState()

    /** Says [text] in place of whatever stands there, for a few seconds, with [undo]: its name and what it does. */
    fun say(
        text: String,
        undo: Pair<String, () -> Unit>,
    ) {
        scope.launch {
            host.currentSnackbarData?.dismiss()
            val answer = host.showSnackbar(text, undo.first, duration = SnackbarDuration.Short)
            if (answer == SnackbarResult.ActionPerformed) undo.second()
        }
    }

    @Composable
    fun Bar(modifier: Modifier = Modifier) {
        val p = LocalPalette.current
        // In large text the two do not fit side by side.
        val isUnder = LocalDensity.current.fontScale > SHARED_ROW_FONT_SCALE
        SnackbarHost(host, modifier) { message ->
            Snackbar(
                action = {
                    TextButton(message::performAction) {
                        Text(message.visuals.actionLabel.orEmpty(), color = color(p.background))
                    }
                },
                actionOnNewLine = isUnder,
                shape = RoundedCornerShape(Corner.Card),
                containerColor = color(p.text),
                contentColor = color(p.background),
            ) {
                Text(message.visuals.message, if (isUnder) Modifier.padding(top = Space.Medium) else Modifier)
            }
        }
    }
}

@Composable
fun rememberMessages(): Messages {
    val scope = rememberCoroutineScope()
    return remember { Messages(scope) }
}

/** A short message on a card floating over the page, such as the celebration's line; screen readers say it at once. */
@Composable
fun FloatingNote(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = color(LocalPalette.current.text),
        textAlign = TextAlign.Center,
        modifier =
            modifier
                .padding(Space.End)
                .raised()
                // Taken here, so a tap on the note never reaches the button under it.
                .pointerInput(Unit) {}
                .padding(horizontal = Space.Section, vertical = Space.Large)
                .sayChanges(),
    )
}
