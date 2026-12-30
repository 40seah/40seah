package app.fortyseah.luach.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.center
import androidx.compose.ui.unit.toOffset
import app.fortyseah.design.parts.BesideOrUnder
import app.fortyseah.design.parts.BottomSheet
import app.fortyseah.design.parts.Choices
import app.fortyseah.design.parts.IconAction
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.Section
import app.fortyseah.design.parts.inView
import app.fortyseah.design.parts.sayChanges
import app.fortyseah.design.parts.wholeSquare
import app.fortyseah.design.text.named
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.LineIconView
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.color
import app.fortyseah.design.theme.motion
import app.fortyseah.luach.ui.model.Side
import app.fortyseah.luach.ui.model.sideOf
import app.fortyseah.luach.ui.model.steadyDegrees
import app.fortyseah.luach.ui.model.turnedTo
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.allStringResources
import app.fortyseah.luach.ui.res.compass
import app.fortyseah.luach.ui.res.compass_e
import app.fortyseah.luach.ui.res.compass_eretz_yisroel
import app.fortyseah.luach.ui.res.compass_large
import app.fortyseah.luach.ui.res.compass_large_by_place
import app.fortyseah.luach.ui.res.compass_line
import app.fortyseah.luach.ui.res.compass_looks_off
import app.fortyseah.luach.ui.res.compass_looks_right
import app.fortyseah.luach.ui.res.compass_n
import app.fortyseah.luach.ui.res.compass_none
import app.fortyseah.luach.ui.res.compass_rough
import app.fortyseah.luach.ui.res.compass_s
import app.fortyseah.luach.ui.res.compass_w
import app.fortyseah.luach.ui.res.compass_waiting
import app.fortyseah.luach.ui.res.compass_yerushalayim
import app.fortyseah.luach.ui.res.help_compass_phone
import app.fortyseah.luach.ui.res.help_compass_phone_title
import app.fortyseah.luach.ui.text.degreesText
import app.fortyseah.luach.ui.text.directionText
import app.fortyseah.luach.ui.text.markName
import app.fortyseah.places.Place
import app.fortyseah.zmanim.CompassPoint
import app.fortyseah.zmanim.FULL_CIRCLE
import app.fortyseah.zmanim.Facing
import app.fortyseah.zmanim.FacingChoice
import app.fortyseah.zmanim.Line
import app.fortyseah.zmanim.Mark
import app.fortyseah.zmanim.Whereabouts
import app.fortyseah.zmanim.compassPoint
import app.fortyseah.zmanim.facing
import app.fortyseah.zmanim.ui.place.placeName
import kotlinx.coroutines.flow.emptyFlow
import org.jetbrains.compose.resources.stringResource

/** Which way he faces for davening at [place] (ADR 0157): the dial, each mark's direction, and what they go by. */
@Composable
internal fun CompassPage(
    model: LuachModel,
    place: Place,
) {
    val choice = remember(model.revision) { model.shitos.facing }
    val facing = remember(place, choice) { place.facing(choice) }
    val hasMarks = facing.marks.isNotEmpty()
    val compass = model.phone.compass
    val heading = headingOf(compass.takeIf { hasMarks }, place, model.inFront)
    val isRough by remember(heading) { derivedStateOf { heading.value?.isRough == true } }
    BesideOrUnder(
        Modifier.fillMaxWidth(),
        trailing = { if (hasMarks && compass != null) HeadingOfPhone(heading, isRough) },
    ) { Note(placeName(place)) }
    if (hasMarks) {
        Dial(facing, heading, hasCompass = compass != null)
        if (compass == null) Note(stringResource(Res.string.compass_none))
        if (isRough) Note(stringResource(Res.string.compass_rough), Modifier.sayChanges())
        Section(null) {
            facing.marks.forEach { mark ->
                val isLarge = mark == facing.large
                ListRow(markName(mark), value = directionText(facing, mark), isBold = isLarge) { MarkOfDial(isLarge) }
            }
        }
    }
    when (facing.whereabouts) {
        Whereabouts.ABROAD -> {
            Choices(
                Line.entries,
                choice.line,
                { lineText(it) },
                title = stringResource(Res.string.compass_line),
                note = { line ->
                    val byIt = remember(place, line) { place.facing(choice.copy(line = line)) }
                    "${directionText(byIt, Mark.YERUSHALAYIM)}\n${lineText(line, "_about")}"
                },
                onPick = { model.shitos.facingLine = it },
            )
            Choices(
                listOf(null) + Mark.entries,
                choice.large,
                { if (it == null) stringResource(Res.string.compass_large_by_place) else markName(it) },
                title = stringResource(Res.string.compass_large),
                note = { mark ->
                    if (mark == null) markName(remember(place) { place.facing(FacingChoice()).large }) else null
                },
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

/** What a way of working out Yerushalayim's direction is called, or with "_about", who holds by it. */
@Composable
private fun lineText(
    line: Line,
    part: String = "",
): String = stringResource(Res.allStringResources.named("compass_line_${line.key}$part"))

/** Which way the phone points, read while the app is [inFront] alone; null until it says. */
@Composable
private fun headingOf(
    compass: PhoneCompass?,
    place: Place,
    inFront: Boolean,
): State<Heading?> =
    remember(compass, place, inFront) { compass?.headings(place).takeIf { inFront } ?: emptyFlow() }
        .collectAsState(null)

/**
 * The dial of [facing], which turns under the phone's [heading]; without one, north stays at the top. The line under it
 * says on which side the large mark is, or that a phone which [hasCompass] has not said yet.
 */
@Composable
private fun Dial(
    facing: Facing,
    heading: State<Heading?>,
    hasCompass: Boolean,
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
    val marks = facing.marks.mapNotNull { mark -> facing.degreesOf(mark)?.let { mark to it } }.toMap()
    // Nothing is said of the drawing: the line under it and the rows say what it shows.
    Canvas(Modifier.inView().wholeSquare(Sizes.Dial, under = Sizes.Touch + Space.Large)) {
        drawCircle(color(p.surface))
        drawCircle(color(p.border), size.minDimension / 2 - Sizes.Mark.toPx() / 2, style = Stroke(Sizes.Mark.toPx()))
        rotate(-shown) {
            repeat(TICKS) { tick ->
                rotate(tick * FULL_CIRCLE.toFloat() / TICKS) {
                    drawLine(color(p.textMuted), up(TICK_FROM), up(1f), Sizes.Line.toPx())
                }
            }
            // A mark stands in the place of the letter nearest to it.
            (letters - marks.values.map(::compassPoint)).forEach { (point, letter) ->
                val turned = point.degrees.toFloat()
                val ink = color(if (point == CompassPoint.NORTH) p.problem else p.textMuted)
                rotate(turned) { rotate(shown - turned, up(LETTERS_AT)) { drawLetter(letter, ink) } }
            }
            // The large mark's arrow is over the other's dot.
            marks.entries.sortedBy { it.key == facing.large }.forEach { (mark, degrees) ->
                rotate(degrees.toFloat()) {
                    if (mark == facing.large) drawArrow(color(p.accent)) else drawDot(color(p.warning))
                }
            }
        }
        drawHead(tip = up(1f - NOTCH), base = up(1f), color(p.text))
    }
    val at = marks[facing.large]
    val line =
        when {
            now != null && at != null -> sideText(facing.large, sideOf(at, now.degrees))
            now == null && hasCompass -> stringResource(Res.string.compass_waiting)
            else -> return@Column
        }
    Text(
        line,
        Modifier.padding(top = Space.Small).sayChanges(),
        color = color(p.text),
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.titleMedium,
    )
}

/**
 * The degrees of the phone's [heading], after a mark of whether its compass seems right or [isRough], and a question mark
 * that opens why. It is as wide before the phone says and at any number, so that nothing moves as he turns.
 */
@Composable
private fun HeadingOfPhone(
    heading: State<Heading?>,
    isRough: Boolean,
) = Row(Modifier.padding(end = Space.Small), verticalAlignment = Alignment.CenterVertically) {
    val degrees by remember(heading) {
        var told: Int? = null
        derivedStateOf { heading.value?.let { steadyDegrees(told, it.degrees) }.also { told = it } }
    }
    var asksWhy by rememberSaveable { mutableStateOf(false) }
    val p = LocalPalette.current
    val style = MaterialTheme.typography.titleLarge
    val widest = rememberTextMeasurer().measure(degreesText(WIDEST), style).size.width
    val compass = stringResource(Res.string.compass)
    val why = stringResource(Res.string.help_compass_phone_title)
    val number = degrees?.let { degreesText(it) }
    val (mark, ink, words) =
        if (isRough) {
            Triple(LineIcon.WARNING, p.warning, stringResource(Res.string.compass_looks_off))
        } else {
            Triple(LineIcon.CHECK, p.textMuted, stringResource(Res.string.compass_looks_right))
        }
    Row(
        Modifier.clearAndSetSemantics { if (number != null) contentDescription = "$compass, $number, $words" },
        horizontalArrangement = Arrangement.spacedBy(Space.Small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (number == null) Spacer(Modifier.size(Sizes.Icon)) else LineIconView(mark, color(ink))
        Text(
            number.orEmpty(),
            Modifier.widthIn(min = with(LocalDensity.current) { widest.toDp() }),
            color = color(p.text),
            style = style,
        )
    }
    IconAction(LineIcon.QUESTION, why, { asksWhy = true })
    if (asksWhy) BottomSheet({ asksWhy = false }, why) { Note(stringResource(Res.string.help_compass_phone)) }
}

private const val WIDEST = 359

/** What stands for a mark on the dial, beside its name: the head of the arrow, or the dot. */
@Composable
private fun MarkOfDial(isLarge: Boolean) {
    val p = LocalPalette.current
    Canvas(Modifier.size(Sizes.InlineIcon)) {
        if (isLarge) {
            drawHead(tip = up(1f), base = up(-1f), color(p.accent))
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
): String = stringResource(Res.allStringResources.named("compass_${side.name.lowercase()}"), markName(mark))

/** How far from the middle each thing stands, as a part of the dial's radius. */
private const val TICK_FROM = 0.92f
private const val LETTERS_AT = 0.7f
private const val DOT_AT = 0.87f
private const val DOT = 0.06f
private const val ARROW_TIP = 0.78f
private const val ARROW_HEAD = 0.16f
private const val NOTCH = 0.09f

private const val TICKS = 24

/** The point straight up from the middle, [part] of the way to the edge. */
private fun DrawScope.up(part: Float): Offset = center.copy(y = center.y * (1 - part))

private fun DrawScope.drawLetter(
    letter: TextLayoutResult,
    ink: Color,
) = drawText(letter, ink, up(LETTERS_AT) - letter.size.center.toOffset())

private fun DrawScope.drawDot(ink: Color) = drawCircle(ink, DOT * size.minDimension / 2, up(DOT_AT))

/** From the middle out to where he faces. */
private fun DrawScope.drawArrow(ink: Color) {
    val neck = up(ARROW_TIP - ARROW_HEAD)
    drawLine(ink, center, neck, Sizes.Needle.toPx(), StrokeCap.Round)
    drawHead(tip = up(ARROW_TIP), base = neck, ink)
}

/** A triangle up or down from the middle of its [base] to its [tip], as wide as it is long. */
private fun DrawScope.drawHead(
    tip: Offset,
    base: Offset,
    ink: Color,
) {
    val half = (base.y - tip.y) / 2
    val head =
        Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(base.x - half, base.y)
            lineTo(base.x + half, base.y)
            close()
        }
    drawPath(head, ink)
}
