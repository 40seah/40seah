package app.fortyseah.ui.parts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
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
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import app.fortyseah.engine.facts.Action
import app.fortyseah.engine.facts.Ring
import app.fortyseah.engine.facts.tone
import app.fortyseah.ui.model.fillColors
import app.fortyseah.ui.model.ringArcs
import app.fortyseah.ui.model.tone
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.record_action
import app.fortyseah.ui.theme.CapFontScale
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Sizes
import app.fortyseah.ui.theme.WholeWords
import app.fortyseah.ui.theme.color
import app.fortyseah.ui.theme.fadingColor
import app.fortyseah.ui.theme.layoutIsRtl
import app.fortyseah.ui.theme.motion
import org.jetbrains.compose.resources.stringResource

/**
 * The round entry button and its status ring: the fill is what comes next, quiet while nothing is due; the ring is
 * where things stand now. The same button is on Today and the day card (spec: "One way to add").
 */
@Composable
fun RoundButton(
    action: Action,
    label: String,
    ring: Ring?,
    /** Null for a picture of one, which takes no taps. */
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    diameter: Dp = Sizes.RoundButton,
) {
    val p = LocalPalette.current
    val description = stringResource(Res.string.record_action, label)
    val rtl = layoutIsRtl()
    val face = ring?.let { p.tone(it.tone).face } ?: p.fillColors(action.type)
    Box(modifier.size(diameter), contentAlignment = Alignment.Center) {
        if (ring != null) StatusRing(ring, rtl, Modifier.fillMaxSize())
        val interaction = remember { MutableInteractionSource() }
        val pressed by interaction.collectIsPressedAsState()
        val squeeze =
            animateFloatAsState(
                if (pressed) PRESSED_SCALE else 1f,
                motion(MaterialTheme.motionScheme.fastSpatialSpec()),
            )
        // Read while drawing, so a press redraws the button without recomposing it.
        val give =
            Modifier.graphicsLayer {
                scaleX = squeeze.value
                scaleY = squeeze.value
            }
        val inner = if (ring != null) diameter * INNER_SHARE else diameter
        ButtonFace(
            action,
            face.fill,
            inner,
            give,
            Modifier.press(onClick, description = description, interactionSource = interaction),
        )
        val small = diameter <= Sizes.SmallRoundButton
        val type = MaterialTheme.typography
        // The label grows with the phone's font size as far as the day card's button lets its own, in proportion to
        // the face, and never shrinks below normal: so it fits at every size between the small and the full.
        CapFontScale(maxOf(1f, SMALL_LABEL_MAX_SCALE * (inner / Sizes.SmallRoundButton))) {
            WholeWords(
                label,
                style = if (small) type.labelMedium else type.titleLarge,
                color = fadingColor(color(face.onFill)),
                modifier =
                    give
                        .sizeIn(maxWidth = inner * LABEL_SHARE, maxHeight = inner)
                        .semantics { hideFromAccessibility() },
            )
        }
    }
}

/**
 * The button's face in [action]'s outline and [fill], on its own so that a morph recomposes only the face. [tap] sits
 * outside [give], so a finger that drifts while the face gives still counts, and inside the outline for its ripple.
 */
@Composable
private fun ButtonFace(
    action: Action,
    fill: Int,
    face: Dp,
    give: Modifier,
    tap: Modifier,
) {
    val p = LocalPalette.current
    val wash = fadingColor(color(fill))
    val shade = fadingColor(color(p.shadowUnder(fill)))
    val shape = morphingShape(outline(action))
    Box(
        Modifier
            .size(face)
            .dropShadow(
                shape,
                Shadow(
                    radius = face * SHADOW_BLUR,
                    color = shade,
                    offset = DpOffset.Zero.copy(y = face * SHADOW_DROP),
                    alpha = SHADOW_ALPHA,
                ),
            ).clip(shape)
            .then(tap)
            .then(give)
            .clip(shape)
            .drawBehind {
                drawRect(wash)
                // Soft depth: a gentle highlight top left and a little shade bottom right; not flat, not glassy.
                drawRect(
                    Brush.radialGradient(
                        0f to Color.White.copy(alpha = 0.22f),
                        1f to Color.White.copy(alpha = 0f),
                        center = Offset(size.width * 0.34f, size.height * 0.26f),
                        radius = size.width * 0.52f,
                    ),
                )
                drawRect(
                    Brush.radialGradient(
                        0f to Color.Black.copy(alpha = 0.14f),
                        1f to Color.Black.copy(alpha = 0f),
                        center = Offset(size.width * 0.62f, size.height * 0.82f),
                        radius = size.width * 0.58f,
                    ),
                )
            },
    )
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
        // Drawn as on the full-size button, scaled to this one.
        val share = size.minDimension / Sizes.RoundButton.toPx()
        val stroke = Sizes.RingWidth.toPx() * share
        val inset = stroke / 2 + Sizes.RingInset.toPx() * share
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

/** The share of a ringed button's width its face takes, the part that is tapped. */
internal const val INNER_SHARE = 220f / 280f
private const val SMALL_LABEL_MAX_SCALE = 1.15f

/** The share of the face's width its label may take, a little short of the face across its middle. */
private const val LABEL_SHARE = 0.9f

/** How far the button gives under a finger before it springs back. */
private const val PRESSED_SCALE = 0.94f

/** The shadow's softness and fall, as shares of the face, so the button seems to rest on the page. */
private const val SHADOW_BLUR = 0.12f
private const val SHADOW_DROP = 0.08f

/** Strong enough to read as the button's own shade, faint enough not to look like a second button. */
private const val SHADOW_ALPHA = 0.45f

/** The outline says what comes next as well as the color does. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun outline(action: Action): RoundedPolygon =
    when (action) {
        Action.SIGHTING -> MaterialShapes.Cookie9Sided
        Action.HEFSEK -> MaterialShapes.Cookie4Sided
        Action.MIKVAH -> MaterialShapes.Cookie12Sided
    }

/**
 * [target] as a shape that morphs on a spring from the outline on screen, or jumps when motion is reduced. Material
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
        when {
            target == to -> {}

            // Turned back before it got there: go back the way it came.
            target == from && progress.value != 1f -> {
                progress.animateTo(0f, spec)
                to = target
                progress.snapTo(1f)
            }

            else -> {
                val start = if (progress.value < 1f / 2) from else to
                progress.snapTo(0f)
                from = start
                to = target
                progress.animateTo(1f, spec)
            }
        }
    }
    val morph = remember(from, to) { Morph(from, to) }
    val shown = progress.value
    return remember(morph, shown) {
        // Scaled by the morph's widest reach, not its box, so every outline fits inside the ring.
        val bounds = morph.calculateMaxBounds()
        GenericShape { size, _ ->
            addPath(morph.toPath(shown))
            translate(Offset(-bounds[0], -bounds[1]))
            transform(
                Matrix().apply { scale(size.width / (bounds[2] - bounds[0]), size.height / (bounds[3] - bounds[1])) },
            )
        }
    }
}
