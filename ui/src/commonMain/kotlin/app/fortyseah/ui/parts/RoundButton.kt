package app.fortyseah.ui.parts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import app.fortyseah.ui.model.Action
import app.fortyseah.ui.model.Palette
import app.fortyseah.ui.model.Ring
import app.fortyseah.ui.model.ringArcs
import app.fortyseah.ui.model.tone
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.record_action
import app.fortyseah.ui.theme.CapFontScale
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Sizes
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.theme.WholeWords
import app.fortyseah.ui.theme.color
import app.fortyseah.ui.theme.layoutIsRtl
import app.fortyseah.ui.theme.motion
import org.jetbrains.compose.resources.stringResource

/**
 * The round entry button and its status ring. The fill is what comes next; the ring is where things stand now.
 * The same button is used on the Today screen and, later, on the day card (spec: "One way to add").
 */
@Composable
fun RoundButton(
    action: Action,
    label: String,
    ring: Ring?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    diameter: Dp = Sizes.RoundButton,
) {
    val p = LocalPalette.current
    val description = stringResource(Res.string.record_action, label)
    val fill = color(p.fill(action.type))
    val rtl = layoutIsRtl()
    val dark = p == Palette.DARK
    Box(modifier.size(diameter), contentAlignment = Alignment.Center) {
        if (ring != null) StatusRing(ring, rtl, Modifier.fillMaxSize())
        val inner = if (ring != null) diameter * INNER_SHARE else diameter
        val shape = morphingShape(outline(action))
        val interaction = remember { MutableInteractionSource() }
        val pressed by interaction.collectIsPressedAsState()
        val squeeze by animateFloatAsState(
            if (pressed) PRESSED_SCALE else 1f,
            motion(MaterialTheme.motionScheme.fastSpatialSpec()),
        )
        Box(
            Modifier
                .size(inner)
                // A shadow in the button's own color (black on the dark page, where color would glow), falling short
                // of its edge so the button seems to rest on the page; it stays put while the button gives.
                .dropShadow(
                    shape,
                    Shadow(
                        radius = inner * 0.12f,
                        color = if (dark) Color.Black else fill,
                        offset = DpOffset.Zero.copy(y = inner * 0.08f),
                        alpha = 0.45f,
                    ),
                ).graphicsLayer {
                    scaleX = squeeze
                    scaleY = squeeze
                }.clip(shape)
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
                }.press(onClick, description = description, interactionSource = interaction),
            contentAlignment = Alignment.Center,
        ) {
            val small = diameter <= Sizes.SmallRoundButton
            val type = MaterialTheme.typography
            // The small button cannot grow with the phone's font size, so its label stops growing a little past
            // normal; the large one has room for the largest.
            CapFontScale(if (small) SMALL_LABEL_MAX_SCALE else Float.MAX_VALUE) {
                WholeWords(
                    label,
                    style = if (small) type.labelMedium else type.titleLarge.copy(letterSpacing = 1.sp),
                    color = color(p.onFill(action.type)),
                    modifier = Modifier.padding(horizontal = if (small) Space.Small else Space.Large),
                )
            }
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
    val colors = p.tone(ring.tone)
    val arcs = ringArcs(ring, rtl)
    Canvas(modifier) {
        val stroke = Sizes.RingWidth.toPx()
        val inset = stroke / 2 + Sizes.RingInset.toPx()
        val diameter = size.minDimension - inset * 2
        val topLeft = Offset((size.width - diameter) / 2, (size.height - diameter) / 2)
        arcs.forEach { arc ->
            drawArc(
                color = color(if (arc.filled) colors.ring else colors.track),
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
private const val SMALL_LABEL_MAX_SCALE = 1.15f

/** How far the button gives under a finger before it springs back. */
private const val PRESSED_SCALE = 0.94f

/** The outline says what comes next as well as the color does: nine soft lobes, four, or twelve. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun outline(action: Action): RoundedPolygon =
    when (action) {
        Action.SIGHTING -> MaterialShapes.Cookie9Sided
        Action.HEFSEK -> MaterialShapes.Cookie4Sided
        Action.MIKVAH -> MaterialShapes.Cookie12Sided
    }

/**
 * [target] as a shape that morphs on a spring from the outline before it, or jumps when motion is reduced. Material
 * offers a shape for one outline but not for a morph between two, so this one is ours.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun morphingShape(target: RoundedPolygon): Shape {
    var from by remember { mutableStateOf(target) }
    var to by remember { mutableStateOf(target) }
    val progress = remember { Animatable(1f) }
    val spec = motion(MaterialTheme.motionScheme.slowSpatialSpec<Float>())
    LaunchedEffect(target) {
        if (target != to) {
            from = to
            to = target
            progress.snapTo(0f)
            progress.animateTo(1f, spec)
        }
    }
    val morph = remember(from, to) { Morph(from, to) }
    val shown = progress.value
    return remember(morph, shown) {
        // The morph's path spans a unit square; the shape stretches it over the button.
        GenericShape { size, _ ->
            addPath(morph.toPath(shown))
            transform(Matrix().apply { scale(size.width, size.height) })
        }
    }
}
