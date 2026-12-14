package app.fortyseah.ui.parts

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.DpOffset
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Sizes
import app.fortyseah.ui.theme.color

/**
 * Soft depth for whatever sits on the page, such as a card of rows, the month's sheet or a floating note: a soft
 * shadow under a white [shape] with a hairline, which still marks the edge in dark mode where a shadow cannot.
 */
@Composable
fun Modifier.raised(shape: Shape): Modifier {
    val p = LocalPalette.current
    return dropShadow(shape, softShadow(lift = 1))
        .clip(shape)
        .background(color(p.surface))
        .border(Sizes.Line, color(p.surfaceMuted), shape)
}

/** The app's one shadow, [lift] times its usual drop; a negative lift casts it upward, as the tab bar does. */
fun softShadow(lift: Int): Shadow =
    Shadow(
        radius = Sizes.ShadowBlur,
        color = Color.Black,
        offset = DpOffset.Zero.copy(y = Sizes.ShadowDrop * lift),
        alpha = SHADOW_ALPHA,
    )

/** Faint enough to read as depth on the light page; on the dark page it all but vanishes, which is right there. */
private const val SHADOW_ALPHA = 0.08f
