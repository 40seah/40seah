package app.fortyseah.ui.extras

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.celebration
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.color
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** How long the hearts fall and the line stays up. */
private const val SHOW_MILLIS = 3_500

/** One heart or dot: where it starts across the screen, how it falls and turns, and its color index. */
private class Piece(
    val x: Float,
    val delay: Float,
    val speed: Float,
    val sway: Float,
    val spin: Float,
    val size: Float,
    val heart: Boolean,
    val tint: Int,
)

/**
 * Hearts and confetti over the screen with one warm line in the middle, then gone after [SHOW_MILLIS]. With
 * [LocalReduceMotion] the pieces stay where they are and only the line shows. It records nothing.
 */
@Composable
fun Celebration(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    val still = LocalReduceMotion.current
    val colors = remember(p) { listOf(p.sighting, p.mikvah, p.hefsek, p.permittedRing).map(::color) }
    val pieces = remember { Random(SEAH).let { random -> List(PIECES) { piece(random) } } }
    val progress = remember { Animatable(if (still) 0.5f else 0f) }
    LaunchedEffect(Unit) {
        if (!still) progress.animateTo(1f, tween(SHOW_MILLIS, easing = LinearEasing))
        if (still) delay(SHOW_MILLIS.toLong())
        onFinished()
    }
    Box(modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val t = progress.value
            pieces.forEach { piece -> draw(piece, t, colors[piece.tint % colors.size]) }
        }
        Surface(
            color = color(p.surface),
            contentColor = color(p.text),
            shape = RoundedCornerShape(16.dp),
            shadowElevation = 4.dp,
            modifier = Modifier.align(Alignment.Center).padding(32.dp).semantics { liveRegion = LiveRegionMode.Polite },
        ) {
            Text(
                stringResource(Res.string.celebration),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            )
        }
    }
}

private const val PIECES = 70

private fun piece(random: Random) =
    Piece(
        x = random.nextFloat(),
        delay = random.nextFloat() * 0.35f,
        speed = 0.8f + random.nextFloat() * 0.7f,
        sway = 0.02f + random.nextFloat() * 0.05f,
        spin = (random.nextFloat() - 0.5f) * 720f,
        size = 8f + random.nextFloat() * 10f,
        heart = random.nextFloat() < 0.6f,
        tint = random.nextInt(4),
    )

/** Draws [piece] at [t] of the way through: falling from above the top edge, swaying, turning, fading at the end. */
private fun DrawScope.draw(
    piece: Piece,
    t: Float,
    tint: Color,
) {
    val local = ((t - piece.delay) / (1f - piece.delay)).coerceIn(0f, 1f)
    if (local <= 0f) return
    val y = -0.1f + local * piece.speed * 1.2f
    val x = piece.x + sin(local * 2f * PI.toFloat() * 2f) * piece.sway
    val alpha = if (local > 0.8f) (1f - local) / 0.2f else 1f
    val unit = density * piece.size
    translate(x * size.width, y * size.height) {
        rotate(piece.spin * local, pivot = Offset.Zero) {
            if (piece.heart) {
                drawPath(heart(unit), tint.copy(alpha = alpha))
            } else {
                drawCircle(tint.copy(alpha = alpha), radius = unit / 3f, center = Offset.Zero)
            }
        }
    }
}

/** A heart [s] across, centered on the origin. */
private fun heart(s: Float): Path =
    Path().apply {
        val h = s / 2f
        moveTo(0f, h * 0.9f)
        cubicTo(-h * 1.4f, -h * 0.1f, -h * 0.6f, -h * 1.2f, 0f, -h * 0.4f)
        cubicTo(h * 0.6f, -h * 1.2f, h * 1.4f, -h * 0.1f, 0f, h * 0.9f)
        close()
    }
