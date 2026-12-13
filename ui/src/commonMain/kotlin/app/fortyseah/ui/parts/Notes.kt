package app.fortyseah.ui.parts

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
