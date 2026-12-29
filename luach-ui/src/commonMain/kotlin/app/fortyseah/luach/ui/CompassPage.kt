package app.fortyseah.luach.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.toSize
import app.fortyseah.design.parts.Choices
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.Section
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.color
import app.fortyseah.design.theme.motion
import app.fortyseah.luach.ui.model.Side
import app.fortyseah.luach.ui.model.sideOf
import app.fortyseah.luach.ui.model.turnedTo
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.compass_ahead
import app.fortyseah.luach.ui.res.compass_behind
import app.fortyseah.luach.ui.res.compass_e
import app.fortyseah.luach.ui.res.compass_eretz_yisroel
import app.fortyseah.luach.ui.res.compass_large
import app.fortyseah.luach.ui.res.compass_left
import app.fortyseah.luach.ui.res.compass_line
import app.fortyseah.luach.ui.res.compass_line_map
import app.fortyseah.luach.ui.res.compass_line_map_about
import app.fortyseah.luach.ui.res.compass_line_shortest
import app.fortyseah.luach.ui.res.compass_line_shortest_about
import app.fortyseah.luach.ui.res.compass_n
import app.fortyseah.luach.ui.res.compass_none
import app.fortyseah.luach.ui.res.compass_right
import app.fortyseah.luach.ui.res.compass_rough
import app.fortyseah.luach.ui.res.compass_s
import app.fortyseah.luach.ui.res.compass_w
import app.fortyseah.luach.ui.res.compass_yerushalayim
import app.fortyseah.luach.ui.text.directionText
import app.fortyseah.luach.ui.text.markName
import app.fortyseah.places.Place
import app.fortyseah.zmanim.CompassPoint
import app.fortyseah.zmanim.Facing
import app.fortyseah.zmanim.Line
import app.fortyseah.zmanim.Mark
import app.fortyseah.zmanim.Whereabouts
import app.fortyseah.zmanim.compassPoint
import app.fortyseah.zmanim.facing
import app.fortyseah.zmanim.ui.place.placeName
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Which way he faces for davening at [place] (ADR 0157): the dial, each mark's direction, and what they go by. */
@Composable
internal fun CompassPage(
    model: LuachModel,
    place: Place,
) {
    val choice = remember(model.revision) { model.shitos.facing }
    val facing = remember(place, choice) { place.facing(choice) }
    val compass = model.phone.compass
    Note(placeName(place))
    if (facing.marks.isNotEmpty()) {
        val heading = headingOf(compass, place, model.inFront)
        val isRough by remember(heading) { derivedStateOf { heading.value?.isRough == true } }
        Dial(facing, heading)
        if (compass == null) Note(stringResource(Res.string.compass_none))
        if (isRough) Note(stringResource(Res.string.compass_rough))
        Section(null) {
            facing.marks.forEach { mark ->
                val isLarge = mark == facing.large
                ListRow(markName(mark), value = directionText(facing.degreesOf(mark)), isBold = isLarge) {
                    MarkOfDial(isLarge)
                }
            }
        }
    }
    when (facing.whereabouts) {
        Whereabouts.ABROAD -> {
            Choices(
                Line.entries,
                choice.line,
                { stringResource(LINE_TEXTS.getValue(it).first) },
                title = stringResource(Res.string.compass_line),
                note = { line ->
                    val degrees = remember(place, line) { place.facing(choice.copy(line = line)).yerushalayim }
                    "${directionText(degrees)}\n${stringResource(LINE_TEXTS.getValue(line).second)}"
                },
                onPick = { model.shitos.facingLine = it },
            )
            Choices(
                Mark.entries,
                facing.large,
                { markName(it) },
                title = stringResource(Res.string.compass_large),
                onPick = { model.shitos.facingLarge = it },
            )
        }

        Whereabouts.ERETZ_YISROEL -> {
            Note(stringResource(Res.string.compass_eretz_yisroel))
        }

        Whereabouts.YERUSHALAYIM -> {
            Note(stringResource(Res.string.compass_yerushalayim))
        }
    }
    HelpRow(model, HelpTopic.COMPASS)
}

/** What each way of working out Yerushalayim is called, and who holds by it. */
private val LINE_TEXTS =
    mapOf(
        Line.BY_THE_MAP to (Res.string.compass_line_map to Res.string.compass_line_map_about),
        Line.SHORTEST to (Res.string.compass_line_shortest to Res.string.compass_line_shortest_about),
    )

/** Which way the phone points, read while the app is [inFront] alone; null until it says. */
@Composable
private fun headingOf(
    compass: PhoneCompass?,
    place: Place,
    inFront: Boolean,
): State<Heading?> =
    produceState<Heading?>(null, compass, place, inFront) {
        if (inFront) compass?.headings(place)?.collect { value = it }
    }

/** The dial of [facing], which turns under the phone's [heading]; without one, north stays at the top. */
@Composable
private fun Dial(
    facing: Facing,
    heading: State<Heading?>,
) = Column(Modifier.fillMaxWidth().padding(Space.Large), horizontalAlignment = Alignment.CenterHorizontally) {
    var turn by remember { mutableFloatStateOf(0f) }
    val now = heading.value
    LaunchedEffect(now) { if (now != null) turn = turnedTo(turn, now.degrees) }
    val shown by animateFloatAsState(turn, motion(MaterialTheme.motionScheme.fastSpatialSpec()))
    val measurer = rememberTextMeasurer()
    val letters =
        mapOf(
            CompassPoint.NORTH to Res.string.compass_n,
            CompassPoint.EAST to Res.string.compass_e,
            CompassPoint.SOUTH to Res.string.compass_s,
            CompassPoint.WEST to Res.string.compass_w,
        ).mapValues { (_, letter) -> measurer.measure(stringResource(letter), MaterialTheme.typography.titleMedium) }
    val p = LocalPalette.current
    val at = facing.degreesOf(facing.large)
    // Nothing is said of the drawing: the line under it and the rows say what it shows.
    Canvas(Modifier.widthIn(max = Sizes.Dial).fillMaxWidth().aspectRatio(1f)) {
        val radius = size.minDimension / 2
        drawCircle(color(p.surface))
        drawCircle(color(p.border), radius - Sizes.Mark.toPx() / 2, style = Stroke(Sizes.Mark.toPx()))
        repeat(TICKS) { drawTick(it * FULL_CIRCLE / TICKS - shown, color(p.textMuted)) }
        letters.forEach { (point, letter) ->
            // The large mark's arrow stands in the place of the letter nearest to it.
            if (at == null || compassPoint(at) != point) {
                val ink = if (point == CompassPoint.NORTH) p.problem else p.textMuted
                drawLetter(letter, point.ordinal * FULL_CIRCLE / CompassPoint.entries.size - shown, color(ink))
            }
        }
        (facing.marks - facing.large).forEach { mark ->
            facing.degreesOf(mark)?.let { drawDot(it.toFloat() - shown, color(p.warning)) }
        }
        if (at != null) drawArrow(at.toFloat() - shown, color(p.accent))
        drawNotch(color(p.text))
    }
    if (now != null && at != null) {
        Text(
            sideText(facing.large, sideOf(at, now.degrees)),
            Modifier.padding(top = Space.Small).semantics { liveRegion = LiveRegionMode.Polite },
            color = color(p.text),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

/** What stands for a mark on the dial, beside its name: the head of the arrow, or the dot. */
@Composable
private fun MarkOfDial(isLarge: Boolean) {
    val p = LocalPalette.current
    Canvas(Modifier.size(Sizes.InlineIcon)) {
        if (isLarge) {
            drawHead(tip = center.copy(y = 0f), base = center.copy(y = size.height), color(p.accent))
        } else {
            drawCircle(color(p.warning), Sizes.Dot.toPx() / 2)
        }
    }
}

/** "Mizrach is to your right". */
@Composable
private fun sideText(
    mark: Mark,
    side: Side,
): String =
    stringResource(
        when (side) {
            Side.AHEAD -> Res.string.compass_ahead
            Side.RIGHT -> Res.string.compass_right
            Side.BEHIND -> Res.string.compass_behind
            Side.LEFT -> Res.string.compass_left
        },
        markName(mark),
    )

/** How far from the middle each thing stands, as a part of the dial's radius. */
private const val TICK_FROM = 0.92f
private const val LETTERS_AT = 0.74f
private const val DOT_AT = 0.87f
private const val DOT = 0.06f
private const val ARROW_TIP = 0.78f
private const val ARROW_HEAD = 0.16f
private const val NOTCH = 0.09f

private const val FULL_CIRCLE = 360f
private const val TICKS = 24

/** The point that stands [part] of the way from the middle to the edge, at [degrees] from the top. */
private fun DrawScope.pointAt(
    degrees: Float,
    part: Float,
): Offset {
    val angle = degrees * PI.toFloat() / (FULL_CIRCLE / 2)
    return center + Offset(sin(angle), -cos(angle)) * (part * size.minDimension / 2)
}

private fun DrawScope.drawTick(
    degrees: Float,
    ink: Color,
) = drawLine(ink, pointAt(degrees, TICK_FROM), pointAt(degrees, 1f), Sizes.Line.toPx())

/** Upright, however the dial is turned. */
private fun DrawScope.drawLetter(
    letter: TextLayoutResult,
    degrees: Float,
    ink: Color,
) {
    val half = letter.size.toSize() / 2f
    drawText(letter, ink, pointAt(degrees, LETTERS_AT) - Offset(half.width, half.height))
}

private fun DrawScope.drawDot(
    degrees: Float,
    ink: Color,
) = drawCircle(ink, DOT * size.minDimension / 2, pointAt(degrees, DOT_AT))

/** From the middle out to where he faces. */
private fun DrawScope.drawArrow(
    degrees: Float,
    ink: Color,
) {
    val neck = pointAt(degrees, ARROW_TIP - ARROW_HEAD)
    drawLine(ink, center, neck, Sizes.Handle.height.toPx(), StrokeCap.Round)
    drawHead(pointAt(degrees, ARROW_TIP), neck, ink)
}

/** The mark at the top of the dial, for the way the phone points; it stands still. */
private fun DrawScope.drawNotch(ink: Color) = drawHead(pointAt(0f, 1f - NOTCH), pointAt(0f, 1f), ink)

/** A triangle from the middle of its [base] to its [tip], as wide as it is long. */
private fun DrawScope.drawHead(
    tip: Offset,
    base: Offset,
    ink: Color,
) {
    val along = tip - base
    val across = Offset(-along.y, along.x) / 2f
    val head =
        Path().apply {
            moveTo(tip.x, tip.y)
            (base + across).let { lineTo(it.x, it.y) }
            (base - across).let { lineTo(it.x, it.y) }
            close()
        }
    drawPath(head, ink)
}
