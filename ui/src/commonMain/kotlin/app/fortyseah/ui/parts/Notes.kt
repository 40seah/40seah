package app.fortyseah.ui.parts

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import app.fortyseah.ui.theme.Corner
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Sizes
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

/** A short message on a card floating over the page, such as the celebration's line; screen readers say it at once. */
@Composable
fun FloatingNote(
    text: String,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    Surface(
        color = color(p.surface),
        contentColor = color(p.text),
        shape = RoundedCornerShape(Corner.Card),
        shadowElevation = Sizes.Raised,
        modifier = modifier.padding(Space.End).semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Text(
            text,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = Space.Section, vertical = Space.Large),
        )
    }
}
