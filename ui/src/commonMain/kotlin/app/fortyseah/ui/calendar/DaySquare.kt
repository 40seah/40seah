package app.fortyseah.ui.calendar

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.fortyseah.ui.model.DayCell
import app.fortyseah.ui.model.bandEnds
import app.fortyseah.ui.model.hebrewNumeral
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.parshiyos
import app.fortyseah.ui.text.shortDateText
import app.fortyseah.ui.theme.Corner
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Sizes
import app.fortyseah.ui.theme.color
import app.fortyseah.ui.theme.layoutIsRtl
import org.jetbrains.compose.resources.stringArrayResource

/**
 * One square: the tints run midnight to midnight in the reading direction, so a shade starts or stops at the
 * moment it does, as a band rounded where its stretch begins, ends or meets the edge of the week. Today has a
 * ring; the selected day a filled circle. Under the number, small: the parsha on a Shabbos of a Hebrew month,
 * otherwise the other calendar's date when [otherDates] is on.
 */
@Composable
internal fun DaySquare(
    cell: DayCell,
    hebrew: Boolean,
    otherDates: Boolean,
    isSelected: Boolean,
    weekStart: Boolean,
    weekEnd: Boolean,
    circle: Dp,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val p = LocalPalette.current
    val type = MaterialTheme.typography
    val rtl = layoutIsRtl()
    val description = shortDateText(cell.date)
    Box(
        modifier
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = description
                selected = isSelected
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            fun x(f: Float) = if (rtl) size.width * (1 - f) else size.width * f
            val inset = BAND_INSET.toPx()
            val round = CornerRadius(Corner.Small.toPx())
            cell.shades.forEach { shade ->
                val ends = bandEnds(cell.shades, shade, weekStart, weekEnd)
                val left = if (if (rtl) ends.end else ends.start) round else CornerRadius.Zero
                val right = if (if (rtl) ends.start else ends.end) round else CornerRadius.Zero
                val a = x(shade.start)
                val b = x(shade.end)
                val band = Rect(minOf(a, b), inset, maxOf(a, b), size.height - inset)
                drawPath(
                    Path().apply { addRoundRect(RoundRect(band, left, right, right, left)) },
                    color(shade.tint.rgb(p)),
                )
            }
            // A faint slate hatch where a shailah waits for its answer.
            cell.pending.forEach { span ->
                val a = x(span.start)
                val b = x(span.endInclusive)
                clipRect(minOf(a, b), inset, maxOf(a, b), size.height - inset) {
                    val step = HATCH_STEP.toPx()
                    var i = -size.height
                    while (i < size.width) {
                        drawLine(
                            color(p.shailah).copy(alpha = 0.28f),
                            Offset(i, size.height),
                            Offset(i + size.height, 0f),
                            strokeWidth = Sizes.Line.toPx(),
                        )
                        i += step
                    }
                }
            }
        }
        val ring = Modifier.size(circle)
        val mark =
            when {
                isSelected -> ring.background(color(p.text), CircleShape)
                cell.isToday -> ring.border(Sizes.Mark, color(p.text), CircleShape)
                else -> ring
            }
        val hebrewDay = hebrewDayText(cell.hebrewDay)
        val civilDay = cell.date.day.toString()
        val parsha = cell.parsha
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(mark, contentAlignment = Alignment.Center) {
                Text(
                    if (hebrew) hebrewDay else civilDay,
                    style =
                        type.titleMedium.copy(
                            fontWeight = if (cell.isToday) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                    color =
                        color(
                            if (isSelected) {
                                p.background
                            } else if (cell.inMonth) {
                                p.text
                            } else {
                                p.textMuted
                            },
                        ),
                    maxLines = 1,
                    softWrap = false,
                )
            }
            // Hebrew letters run a size larger than digits: several look alike when small (ה and ח, ו and ז).
            val (second, style) =
                when {
                    hebrew && parsha != null -> {
                        stringArrayResource(Res.array.parshiyos)[parsha.ordinal] to
                            type.labelSmall
                    }

                    !otherDates -> {
                        null to type.labelSmall
                    }

                    hebrew -> {
                        civilDay to type.labelSmall
                    }

                    else -> {
                        hebrewDay to type.labelMedium
                    }
                }
            if (second != null) {
                Text(
                    second,
                    style = style,
                    color = color(p.textMuted),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/**
 * A day of the Hebrew month for a square: Hebrew letters without the geresh marks, in every language, as printed
 * calendars show it. Beside a civil date in digits, letters cannot be taken for the other calendar's number.
 */
private fun hebrewDayText(day: Int): String = if (day <= 0) "" else hebrewNumeral(day).filter { it != '׳' && it != '״' }

/** How far the tints stop short of a square's top and bottom, so the weeks read as rows. */
private val BAND_INSET = 3.dp

/** The hatch over a pending shailah: the gap between its lines. */
private val HATCH_STEP = 6.dp
