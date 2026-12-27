package app.fortyseah.design.parts

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.DpOffset
import app.fortyseah.design.theme.Corner
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.color

/**
 * Soft depth for whatever sits on the page, such as a card of rows, the month's sheet or a floating note: the app's
 * soft shadow under a surface-colored [shape] with a hairline, which still marks the edge where a shadow cannot.
 */
@Composable
fun Modifier.raised(shape: Shape = RoundedCornerShape(Corner.Card)): Modifier {
    val p = LocalPalette.current
    return dropShadow(
        shape,
        Shadow(
            radius = Sizes.ShadowBlur,
            color = Color.Black,
            offset = DpOffset.Zero.copy(y = Sizes.ShadowDrop),
            alpha = SHADOW_ALPHA,
        ),
    ).clip(shape)
        .background(color(p.surface))
        .border(Sizes.Line, color(p.surfaceMuted), shape)
}

/** A quiet surface set into the page rather than raised from it, such as the calendar's switch or a notice. */
@Composable
fun Modifier.sunken(
    shape: Shape = RoundedCornerShape(Corner.Card),
    fill: Int = LocalPalette.current.surfaceMuted,
): Modifier = clip(shape).background(color(fill))

/** A calendar tint's color at its top and at its foot: lit from above by [sheen], its own color at its foot. */
fun softTintColors(
    tint: Color,
    sheen: Float,
): List<Color> = listOf(lerp(tint, Color.White, sheen), tint)

/** A calendar tint with soft depth: [softTintColors] from top to foot, with a faint shade under it. */
fun DrawScope.drawSoftTint(
    outline: Path,
    tint: Color,
    sheen: Float,
) {
    translate(top = Sizes.TintDrop.toPx()) { drawPath(outline, Color.Black.copy(alpha = TINT_SHADE_ALPHA)) }
    val bounds = outline.getBounds()
    drawPath(outline, Brush.verticalGradient(softTintColors(tint, sheen), bounds.top, bounds.bottom))
}

/**
 * A calendar tint too pale to show by itself, in a [line] that runs inside [band]. A side with no corner, [left] or
 * [right] zero, runs on into its neighbor, so it has no line: it is drawn past the band and cut off.
 */
fun DrawScope.drawOutlinedTint(
    band: Rect,
    left: CornerRadius,
    right: CornerRadius,
    tint: Color,
    line: Color,
) {
    val width = Sizes.Outline.toPx()
    val corner = maxOf(left.x, right.x)
    // Past where the corner's curve ends, or it would show as a notch where two days of a stretch meet.
    val past = corner + width
    val box =
        Rect(
            if (left == CornerRadius.Zero) band.left - past else band.left,
            band.top,
            if (right == CornerRadius.Zero) band.right + past else band.right,
            band.bottom,
        ).deflate(width / 2)
    clipRect(band.left, band.top, band.right, band.bottom) {
        drawRoundRect(tint, box.topLeft, box.size, CornerRadius(corner))
        drawRoundRect(line, box.topLeft, box.size, CornerRadius(corner), Stroke(width))
    }
}

/** [drawSoftTint] filling [shape], for a tint that is a piece of its own, such as the calendar key's swatch. */
@Composable
fun Modifier.softTint(
    tint: Color,
    shape: Shape,
): Modifier {
    val sheen = LocalPalette.current.sheen
    return drawWithCache {
        val outline = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache)) }
        onDrawBehind { drawSoftTint(outline, tint, sheen) }
    }
}

/** Faint enough to read as depth on the light page; on the dark page it all but vanishes, so the hairline stays. */
private const val SHADOW_ALPHA = 0.08f

/** The tint's shade is unblurred, so it stays fainter than a hairline would be. */
private const val TINT_SHADE_ALPHA = 0.06f
