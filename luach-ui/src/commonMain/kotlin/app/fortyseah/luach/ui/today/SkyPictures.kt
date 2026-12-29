package app.fortyseah.luach.ui.today

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.clearAndSetSemantics
import app.fortyseah.design.theme.LocalReduceMotion
import app.fortyseah.design.theme.OneLine
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.color
import app.fortyseah.design.theme.layoutIsRtl
import app.fortyseah.design.theme.playing
import app.fortyseah.luach.ui.model.SkyOpening
import app.fortyseah.luach.ui.theme.SkyColors
import app.fortyseah.luach.ui.theme.SkyLight
import app.fortyseah.zmanim.Arc
import app.fortyseah.zmanim.ArcDot
import kotlin.math.PI
import kotlin.math.absoluteValue
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.time.Instant

// The pictures at the foot of the banner's cards. Each is drawn in parts of the picture's own height, so it keeps its
// shape at any width.

/** The picture at a card's foot, between the words at its [ends], which give way while a card's name [isNaming]. */
@Composable
internal fun BannerPicture(
    ends: Pair<String, String>?,
    ink: Color,
    isNaming: Boolean,
    modifier: Modifier = Modifier,
    draw: DrawScope.(isRtl: Boolean) -> Unit,
) {
    val isRtl = layoutIsRtl()
    // Seen only: the card's words say what is drawn.
    Column(modifier.fillMaxWidth().height(Sizes.BannerPicture).clearAndSetSemantics {}) {
        Canvas(Modifier.fillMaxWidth().weight(1f)) { draw(isRtl) }
        if (ends != null) {
            // Its room is kept, so that the picture does not grow under a name.
            Row(Modifier.fillMaxWidth().drawWithContent { if (!isNaming) drawContent() }, Arrangement.SpaceBetween) {
                ends.toList().forEach { OneLine(it, MaterialTheme.typography.labelSmall, ink) }
            }
        }
    }
}

/** The way across the picture, from one end at the horizon to the other. */
private class Way(
    private val picture: Size,
    private val isRtl: Boolean,
) {
    /** A hundredth of the picture's height. */
    val unit = picture.height / 100

    fun at(part: Float): Offset {
        val angle = PI * part
        val half = picture.width / 2
        val across = half - (half - END * unit) * cos(angle).toFloat()
        return Offset(
            if (isRtl) picture.width - across else across,
            (HORIZON - RISE * sin(angle).toFloat()) * unit,
        )
    }

    companion object {
        const val HORIZON = 78f
        private const val RISE = 62f
        private const val END = 22f
    }
}

private fun DrawScope.drawWay(
    way: Way,
    ink: Color,
) {
    val quiet = ink.copy(alpha = QUIET)
    val unit = way.unit
    val path =
        Path().apply {
            (0..WAY_STEPS).forEach {
                val at = way.at(it / WAY_STEPS.toFloat())
                if (it == 0) moveTo(at.x, at.y) else lineTo(at.x, at.y)
            }
        }
    val dashes = PathEffect.dashPathEffect(floatArrayOf(3 * unit, 5 * unit))
    drawPath(path, quiet, style = Stroke(1.7f * unit, cap = StrokeCap.Round, pathEffect = dashes))
    val y = Way.HORIZON * unit
    drawLine(quiet, Offset(0f, y), Offset(size.width, y), unit)
}

/** The opening of the sky, which plays once each time the app is [opened], not as he comes back from another page. */
@Composable
internal fun skyOpening(opened: Instant): () -> SkyOpening {
    val opening = opened.toEpochMilliseconds()
    val still = LocalReduceMotion.current
    var played by rememberSaveable { mutableStateOf<Long?>(null) }
    val passed = remember(opening) { Animatable(if (still || played == opening) 1f else 0f) }
    LaunchedEffect(passed) {
        played = opening
        if (passed.value < 1) passed.animateTo(1f, playing(SkyOpening.LASTS))
    }
    return { SkyOpening(SkyOpening.LASTS * passed.value.toDouble()) }
}

/** The day or the night, so far into its [opening]: his zmanim as dots, those passed lit, and the sun or the moon. */
internal fun DrawScope.drawArc(
    arc: Arc,
    opening: SkyOpening,
    ring: Float?,
    colors: SkyColors,
    isRtl: Boolean,
) {
    val way = Way(size, isRtl)
    val ink = color(colors.ink)
    val now = arc.stretch.passed
    if (arc.isNight) drawStars(way.unit, opening)
    drawWay(way, ink)
    arc.dots.forEach { drawDot(it, way, ink, lit = if (it.hasPassed) opening.lit(it.place / now) else 0f) }
    if (ring != null) {
        drawCircle(color(SkyLight.SUN), 5.5f * way.unit, way.at(ring), style = Stroke(3 * way.unit))
    }
    val at = way.at(now * opening.way)
    drawGlow(at, way.unit, opening.glow, arc.isNight)
    if (arc.isNight) drawMoon(at, 11 * way.unit, arc.moon) else drawSun(at, way.unit)
}

private fun DrawScope.drawDot(
    dot: ArcDot,
    way: Way,
    ink: Color,
    lit: Float,
) {
    val radius = (if (dot.isNext) 5f else 3.2f) * way.unit
    val at = way.at(dot.place)
    val gold = (lit * 3).coerceAtMost(1f)
    if (gold < 1) {
        drawCircle(color(SkyLight.STAR), radius, at)
        drawCircle(ink, radius, at, style = Stroke(1.6f * way.unit))
    }
    drawCircle(color(SkyLight.SUN), radius * (1 + 2.6f * lit), at, alpha = QUIET * (1 - lit) * gold)
    drawCircle(color(SkyLight.SUN), radius * (1 + 0.7f * swell(lit)), at, alpha = gold)
}

/** Up from nothing and back to it, as [part] goes from 0 to 1. */
private fun swell(part: Float): Float = sin(PI * part).toFloat()

/** The light the sun or the moon sends out as it arrives, spreading and fading as [part] goes from 0 to 1. */
private fun DrawScope.drawGlow(
    at: Offset,
    unit: Float,
    part: Float,
    isNight: Boolean,
) {
    val light = color(if (isNight) SkyLight.MOON else SkyLight.SUN)
    val strong = (if (isNight) 0.5f else 0.85f) * swell(part.pow(0.6f))
    val reach = (44 - 26 * (1 - part).pow(2)) * unit
    val fading = listOf(0f to 1f, 0.35f to 0.7f, 0.7f to 0.2f, 1f to 0f)
    val stops = fading.map { (out, share) -> out to light.copy(alpha = strong * share) }
    drawCircle(Brush.radialGradient(*stops.toTypedArray(), center = at, radius = reach), reach, at)
}

private fun DrawScope.drawSun(
    at: Offset,
    unit: Float,
) {
    drawCircle(color(SkyLight.SUN).copy(alpha = GLOW), 15 * unit, at)
    drawCircle(color(SkyLight.SUN), 9 * unit, at)
    drawCircle(color(SkyLight.STAR), 9 * unit, at, style = Stroke(2 * unit))
}

private fun DrawScope.drawStars(
    unit: Float,
    opening: SkyOpening = SkyOpening(SkyOpening.LASTS),
) = STARS.forEachIndexed { i, (across, down, radius) ->
    val at = Offset(size.width * across, down * unit)
    val out = opening.out(i)
    val twinkling = i - (STARS.size - TWINKLING)
    val shine = if (twinkling < 0) 0f else swell(opening.twinkle(twinkling))
    val alpha = out * (STARLIGHT + (1 - STARLIGHT) * shine)
    drawCircle(color(SkyLight.STAR), radius * unit * (1 + 0.8f * swell(out) + 0.9f * shine), at, alpha)
    listOf(Offset(RAY * unit * shine, 0f), Offset(0f, RAY * unit * shine)).forEach { ray ->
        drawLine(color(SkyLight.STAR), at - ray, at + ray, 0.9f * unit, StrokeCap.Round, alpha = shine)
    }
}

/** The moon at its place in its month, [age], 0 at the molad and a half when full: the lit part over the whole disc. */
private fun DrawScope.drawMoon(
    at: Offset,
    radius: Float,
    age: Float,
    alpha: Float = 1f,
) {
    drawCircle(color(SkyLight.MOON_SHADE), radius, at, alpha)
    val bulge = cos(2 * PI * age).toFloat()
    val disc = Rect(at, radius)
    val edge = Rect(at.x - radius * bulge.absoluteValue, disc.top, at.x + radius * bulge.absoluteValue, disc.bottom)
    val lit =
        Path().apply {
            arcTo(disc, UP, HALF_TURN, forceMoveTo = true)
            arcTo(edge, DOWN, if (bulge > 0) -HALF_TURN else HALF_TURN, forceMoveTo = false)
            close()
        }
    // It grows from the right, and thins from there too.
    scale(if (age <= HALF_MONTH) 1f else -1f, 1f, at) { drawPath(lit, color(SkyLight.MOON), alpha) }
    drawCircle(color(SkyLight.MOON), radius, at, alpha * MOON_EDGE, Stroke(radius / 9))
}

/**
 * The nights of Kiddush Levana, each with its [moons]' moon: [tonight]'s large, those past bright, those to come dim.
 */
internal fun DrawScope.drawNights(
    moons: List<Float>,
    tonight: Int?,
    ink: Color,
    isRtl: Boolean,
) {
    val way = Way(size, isRtl)
    drawStars(way.unit)
    drawWay(way, ink)
    moons.forEachIndexed { i, age ->
        val radius = if (i == tonight) 13f else 5f
        val isPast = tonight != null && i <= tonight
        drawMoon(way.at((i + 0.5f) / moons.size), radius * way.unit, age, if (isPast) 1f else COMING)
    }
}

/** The days from Shabbos to Rosh Chodesh, the moon thinning until the molad, a dark moon in a gold ring. */
internal fun DrawScope.drawToRoshChodesh(
    moons: List<Float>,
    molad: Int?,
    ink: Color,
    isRtl: Boolean,
) {
    val way = Way(size, isRtl)
    drawWay(way, ink)
    moons.forEachIndexed { i, age ->
        val at = way.at((i + 0.5f) / moons.size)
        if (i == molad) {
            drawCircle(color(SkyLight.SUN), 16 * way.unit, at, GLOW)
            drawCircle(color(SkyLight.MOON_SHADE), 11 * way.unit, at)
            drawCircle(color(SkyLight.SUN), 11 * way.unit, at, style = Stroke(2.5f * way.unit))
        } else {
            drawMoon(at, 7 * way.unit, age)
        }
    }
}

/**
 * The candles of [night] of the eight, from the right in every language, and the shamash apart and higher. They burn
 * once it [isLit] time.
 */
internal fun DrawScope.drawMenorah(
    night: Int,
    isLit: Boolean,
    ink: Color,
) {
    val unit = size.height / 100
    val left = size.width / 2 - MENORAH_WIDTH / 2 * unit

    fun candle(
        across: Float,
        top: Float,
        isTonights: Boolean,
    ) {
        val x = left + across * unit
        val body = Offset(x - 3.5f * unit, top * unit)
        val tall = Size(7 * unit, (CANDLE_FOOT - top) * unit)
        if (!isTonights) {
            drawRect(ink, body, tall, COMING, Stroke(1.2f * unit))
            return
        }
        drawRect(ink, body, tall)
        if (isLit) {
            drawFlame(Offset(x, (top - 2) * unit), 12 * unit, color(SkyLight.SUN))
            drawFlame(Offset(x, (top - 2) * unit), 7 * unit, color(SkyLight.FLAME))
        }
    }
    val half = NIGHTS / 2
    repeat(NIGHTS) { i ->
        val place = i + if (i >= half) 1 else 0
        candle(MENORAH_WIDTH - CANDLE_GAP / 2 - place * CANDLE_GAP, 44f, i < night)
    }
    candle(MENORAH_WIDTH / 2, 28f, isTonights = true)
    drawLine(
        ink,
        Offset(left, CANDLE_FOOT * unit),
        Offset(left + MENORAH_WIDTH * unit, CANDLE_FOOT * unit),
        2.4f * unit,
        StrokeCap.Round,
    )
}

/** A flame [tall] over its [foot]. */
private fun DrawScope.drawFlame(
    foot: Offset,
    tall: Float,
    fill: Color,
) {
    val wide = tall / 3
    val flame =
        Path().apply {
            moveTo(foot.x, foot.y - tall)
            cubicTo(foot.x + wide, foot.y - tall / 2, foot.x + wide, foot.y, foot.x, foot.y)
            cubicTo(foot.x - wide, foot.y, foot.x - wide, foot.y - tall / 2, foot.x, foot.y - tall)
        }
    drawPath(flame, fill)
}

private const val WAY_STEPS = 48
private const val QUIET = 0.45f
private const val GLOW = 0.28f
private const val STARLIGHT = 0.7f
private const val MOON_EDGE = 0.6f

/** What is still to come, a night's moon or candle. */
private const val COMING = 0.45f
private const val HALF_MONTH = 0.5f

/** Angles as a canvas has them, from the right and with the clock. */
private const val UP = -90f
private const val DOWN = 90f
private const val HALF_TURN = 180f

private const val NIGHTS = 8
private const val CANDLE_GAP = 30f
private const val CANDLE_FOOT = 74f
private const val MENORAH_WIDTH = (NIGHTS + 1) * CANDLE_GAP

/** A few stars, in the order they come out: how far across the sky, how far down it, and how large. */
private val STARS =
    listOf(
        Triple(0.33f, 34f, 0.9f),
        Triple(0.77f, 52f, 0.9f),
        Triple(0.08f, 20f, 1f),
        Triple(0.95f, 32f, 1f),
        Triple(0.47f, 48f, 1.1f),
        Triple(0.19f, 6f, 1.4f),
        Triple(0.86f, 10f, 1.2f),
        Triple(0.62f, 30f, 1.3f),
    )

/** How many of them twinkle, the last and largest, and how far their light then reaches. */
private const val TWINKLING = 3
private const val RAY = 8f
