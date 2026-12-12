package app.fortyseah.ui.today

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.fortyseah.ui.model.Action
import app.fortyseah.ui.model.Ring
import app.fortyseah.ui.model.Tone
import app.fortyseah.ui.model.ringArcs
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.color

/**
 * The round entry button and its status ring. The fill is what comes next; the ring is where things stand now.
 * The same button is used on the Today screen and, later, on the day card (spec: "One way to add").
 */
@Composable
fun RoundButton(
    action: Action,
    label: String,
    description: String,
    ring: Ring?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    diameter: Dp = 280.dp,
) {
    val p = LocalPalette.current
    val fill = color(p.fill(action))
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(modifier.size(diameter), contentAlignment = Alignment.Center) {
        if (ring != null) StatusRing(ring, rtl, Modifier.fillMaxSize())
        val inner = if (ring != null) diameter * INNER_SHARE else diameter
        Box(
            Modifier
                .size(inner)
                .scale(if (pressed) PRESSED_SCALE else 1f)
                .shadow(elevation = 14.dp, shape = CircleShape, ambientColor = SHADOW, spotColor = SHADOW)
                .clip(CircleShape)
                .drawBehind {
                    drawCircle(fill)
                    // Soft depth: a gentle highlight top left and a little shade bottom right; not flat, not glassy.
                    drawCircle(
                        Brush.radialGradient(
                            0f to Color.White.copy(alpha = 0.22f),
                            1f to Color.White.copy(alpha = 0f),
                            center = Offset(size.width * 0.34f, size.height * 0.26f),
                            radius = size.width * 0.52f,
                        ),
                    )
                    drawCircle(
                        Brush.radialGradient(
                            0f to Color.Black.copy(alpha = 0.14f),
                            1f to Color.Black.copy(alpha = 0f),
                            center = Offset(size.width * 0.62f, size.height * 0.82f),
                            radius = size.width * 0.58f,
                        ),
                    )
                }.clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
                .semantics { contentDescription = description },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                label,
                color = color(p.onFill(action)).copy(alpha = LABEL_ALPHA),
                fontSize = if (diameter < 120.dp) 13.sp else 19.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }
}

/** The ring alone, drawn from [ringArcs] so tests and the screen agree on its geometry. */
@Composable
fun StatusRing(
    ring: Ring,
    rtl: Boolean,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    val tone =
        when (ring) {
            is Ring.Segments -> ring.tone
            is Ring.Solid -> ring.tone
            is Ring.Countdown -> Tone.PERMITTED
        }
    val (full, track) = p.ring(tone)
    val arcs = ringArcs(ring, rtl)
    Canvas(modifier) {
        val stroke = RING_WIDTH.toPx()
        val inset = stroke / 2 + RING_INSET.toPx()
        val diameter = size.minDimension - inset * 2
        val topLeft = Offset((size.width - diameter) / 2, (size.height - diameter) / 2)
        arcs.forEach { arc ->
            drawArc(
                color = color(if (arc.filled) full else track),
                startAngle = arc.startAngle,
                sweepAngle = arc.sweepAngle,
                useCenter = false,
                topLeft = topLeft,
                size = Size(diameter, diameter),
                style = Stroke(width = stroke, cap = if (arc.sweepAngle >= 359f) StrokeCap.Butt else StrokeCap.Round),
            )
        }
    }
}

private const val INNER_SHARE = 220f / 280f
private const val PRESSED_SCALE = 0.97f
private const val LABEL_ALPHA = 0.7f

private val RING_WIDTH = 8.dp
private val RING_INSET = 4.dp
private val SHADOW = Color(0x331F1D24)
