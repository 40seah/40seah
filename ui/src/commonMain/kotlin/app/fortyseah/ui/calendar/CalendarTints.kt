package app.fortyseah.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.dp
import app.fortyseah.calendar.ui.DayDrawing
import app.fortyseah.design.model.Palette
import app.fortyseah.design.parts.drawOutlinedTint
import app.fortyseah.design.parts.drawSoftTint
import app.fortyseah.design.parts.plainTerms
import app.fortyseah.design.theme.Corner
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.color
import app.fortyseah.design.theme.layoutIsRtl
import app.fortyseah.engine.facts.DayTints
import app.fortyseah.ui.model.Tint
import app.fortyseah.ui.model.bandEnds
import app.fortyseah.ui.model.status
import app.fortyseah.ui.model.tint
import org.jetbrains.compose.resources.stringResource

/**
 * A day's tints behind its square, midnight to midnight in the reading direction, rounded where a stretch ends or meets
 * the week's edge; a shailah's wait is hatched, and a day whose bedikah was not clean has its little ring.
 */
@Composable
internal fun rememberTints(): DayDrawing<DayTints> {
    val p = LocalPalette.current
    val rtl = layoutIsRtl()
    return remember(p, rtl) {
        { cell, weekStart, weekEnd, room ->
            fun x(f: Float) = if (rtl) size.width * (1 - f) else size.width * f
            val inset = Sizes.BandInset.toPx()
            val round = CornerRadius(Corner.Small.toPx())
            val (shades, pending, bedikahNotClean) = cell.own
            shades.forEach { shade ->
                val ends = bandEnds(shades, shade, weekStart, weekEnd)
                val left = if (if (rtl) ends.end else ends.start) round else CornerRadius.Zero
                val right = if (if (rtl) ends.start else ends.end) round else CornerRadius.Zero
                val a = x(shade.start)
                val b = x(shade.end)
                val band = Rect(minOf(a, b), inset, maxOf(a, b), size.height - inset)
                drawTint(shade.tint, band, left, right, p)
            }
            pending.forEach { span ->
                val a = x(span.start)
                val b = x(span.endInclusive)
                clipRect(minOf(a, b), inset, maxOf(a, b), size.height - inset) { drawHatch(p) }
            }
            if (bedikahNotClean) {
                // In the end corner, under a holiday's line and clear of today's circle and of the next day.
                val half = Sizes.LittleRing / 2
                val besideCircle = (room.circle.dp / 2 + Sizes.Mark + half).toPx()
                val atTheEnd = size.width / 2 - (Space.Tight + half).toPx()
                val fromMiddle = minOf(besideCircle, atTheEnd)
                val y = (room.line.dp + Sizes.Mark + half).toPx()
                drawNotClean(p, Offset(center.x + if (rtl) -fromMiddle else fromMiddle, y))
            }
        }
    }
}

/** [tint] over [band], in a square and in a key alike: with soft depth, or in its line when it has one. */
private fun DrawScope.drawTint(
    tint: Tint,
    band: Rect,
    left: CornerRadius,
    right: CornerRadius,
    p: Palette,
) {
    val fill = color(tint.rgb(p))
    val outline = tint.outline(p)
    if (outline == null) {
        drawSoftTint(Path().apply { addRoundRect(RoundRect(band, left, right, right, left)) }, fill, p.sheen)
    } else {
        drawOutlinedTint(band, left, right, fill, color(outline))
    }
}

/** The faint slate hatch where a shailah waits for its answer, over the whole of what is drawn on. */
internal fun DrawScope.drawHatch(p: Palette) {
    val step = Sizes.Hatch.toPx()
    var i = -size.height
    while (i < size.width) {
        drawLine(
            color(p.status.shailah).copy(alpha = 0.28f),
            Offset(i, size.height),
            Offset(i + size.height, 0f),
            strokeWidth = Sizes.Line.toPx(),
        )
        i += step
    }
}

/** The little ring of a day whose bedikah was not clean, around [center]. */
internal fun DrawScope.drawNotClean(
    p: Palette,
    center: Offset,
) {
    val line = Sizes.Outline.toPx()
    drawCircle(color(p.status.niddahText), (Sizes.LittleRing.toPx() - line) / 2, center, style = Stroke(line))
}

/** The key: what each tint means, along the foot of the sheet. */
@Composable
internal fun TintKey() {
    val p = LocalPalette.current
    FlowRow(
        Modifier
            .fillMaxWidth()
            .background(color(p.background))
            .padding(horizontal = Space.Small, vertical = Space.Medium),
        horizontalArrangement = Arrangement.spacedBy(Space.Large, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(Space.Tight),
    ) {
        Tint.entries.forEach { tint ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.Tight),
            ) {
                TintSwatch(tint)
                Text(
                    tintName(tint),
                    style = MaterialTheme.typography.labelMedium,
                    color = color(p.textMuted),
                )
            }
        }
    }
}

/** A small sample of what the squares show, for a key: [fill] draws it in the swatch's shape. */
@Composable
internal fun Swatch(fill: @Composable Modifier.(Shape) -> Modifier) =
    Box(Modifier.size(Sizes.Swatch).fill(RoundedCornerShape(Corner.Tiny)))

@Composable
internal fun TintSwatch(tint: Tint) =
    Swatch {
        val p = LocalPalette.current
        drawBehind {
            val round = CornerRadius(Corner.Tiny.toPx())
            drawTint(tint, size.toRect(), round, round, p)
        }
    }

/** What [tint] means, for a key: plain, also where Today's line of the same words marks a term. */
@Composable
internal fun tintName(tint: Tint): String = plainTerms(stringResource(tint.keyName))
