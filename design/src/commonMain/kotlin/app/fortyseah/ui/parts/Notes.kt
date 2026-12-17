package app.fortyseah.ui.parts

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.theme.color

/** A small muted line that explains what is near it, such as the countdown's "Saving automatically". */
@Composable
fun Hint(
    text: String,
    modifier: Modifier = Modifier,
    align: TextAlign? = null,
) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal),
        color = color(LocalPalette.current.textMuted),
        textAlign = align,
        modifier = modifier,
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
        modifier = modifier.padding(horizontal = Space.Large, vertical = Space.Small),
    )
}

/** A [title] over a [Note], then [content] such as its buttons: the body of a notice or of an offer on a card. */
@Composable
fun TitledNote(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit = {},
) {
    Column(modifier.padding(vertical = Space.Small)) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = color(LocalPalette.current.text),
            modifier = Modifier.padding(horizontal = Space.Large, vertical = Space.Small),
        )
        Note(body)
        content()
    }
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
                .semantics { liveRegion = LiveRegionMode.Polite },
    )
}
