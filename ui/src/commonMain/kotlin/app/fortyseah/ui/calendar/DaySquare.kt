package app.fortyseah.ui.calendar

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import app.fortyseah.design.model.Palette
import app.fortyseah.design.parts.drawSoftTint
import app.fortyseah.design.parts.press
import app.fortyseah.design.text.shortDateText
import app.fortyseah.design.theme.Corner
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.color
import app.fortyseah.design.theme.layoutIsRtl
import app.fortyseah.ui.model.DayCell
import app.fortyseah.ui.model.bandEnds
import app.fortyseah.ui.model.status
import app.fortyseah.ui.model.tint
import app.fortyseah.zmanim.hebrewNumeral
import kotlinx.datetime.LocalDate

/**
 * The tints run midnight to midnight in the reading direction, so a shade starts and stops at the moment it does,
 * rounded where its stretch ends or meets the week's edge. With no [onClick] it is a picture of a day.
 */
@Composable
private fun DaySquare(
    cell: DayCell,
    hebrew: Boolean,
    otherDates: Boolean,
    isSelected: Boolean,
    weekStart: Boolean,
    weekEnd: Boolean,
    circle: Dp,
    onClick: (() -> Unit)?,
    modifier: Modifier,
) {
    val p = LocalPalette.current
    val type = MaterialTheme.typography
    val rtl = layoutIsRtl()
    val description = shortDateText(cell.date)
    Box(
        modifier
            .press(onClick, description = description)
            .semantics { selected = isSelected },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            fun x(f: Float) = if (rtl) size.width * (1 - f) else size.width * f
            val inset = Sizes.BandInset.toPx()
            val round = CornerRadius(Corner.Small.toPx())
            cell.shades.forEach { shade ->
                val ends = bandEnds(cell.shades, shade, weekStart, weekEnd)
                val left = if (if (rtl) ends.end else ends.start) round else CornerRadius.Zero
                val right = if (if (rtl) ends.start else ends.end) round else CornerRadius.Zero
                val a = x(shade.start)
                val b = x(shade.end)
                val band = Rect(minOf(a, b), inset, maxOf(a, b), size.height - inset)
                drawSoftTint(
                    Path().apply { addRoundRect(RoundRect(band, left, right, right, left)) },
                    color(shade.tint.rgb(p)),
                    p.sheen,
                )
            }
            cell.pending.forEach { span ->
                val a = x(span.start)
                val b = x(span.endInclusive)
                clipRect(minOf(a, b), inset, maxOf(a, b), size.height - inset) { drawHatch(p) }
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

/** A week's squares side by side, in the calendar's own; with no [onSelect] a picture of a week. */
@Composable
internal fun WeekRow(
    week: List<DayCell>,
    modifier: Modifier = Modifier,
    hebrew: Boolean = false,
    otherDates: Boolean = false,
    selected: LocalDate? = null,
    onSelect: ((LocalDate) -> Unit)? = null,
) {
    val circle = dayCircle()
    Row(modifier.fillMaxWidth()) {
        week.forEachIndexed { i, cell ->
            DaySquare(
                cell = cell,
                hebrew = hebrew,
                otherDates = otherDates,
                isSelected = cell.date == selected,
                weekStart = i == 0,
                weekEnd = i == week.lastIndex,
                circle = circle,
                onClick = onSelect?.let { { it(cell.date) } },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
    }
}

/** The circle around a day's number, which grows with the phone's font size. */
@Composable
internal fun dayCircle(): Dp =
    with(LocalDensity.current) {
        (
            MaterialTheme.typography.titleMedium.lineHeight
                .toDp() + Space.Small
        ).coerceIn(Sizes.DayMark, Sizes.Touch)
    }

/**
 * A day of the Hebrew month for a square: Hebrew letters without the geresh marks, in every language, as printed
 * calendars show it. Beside a civil date in digits, letters cannot be taken for the other calendar's number.
 */
private fun hebrewDayText(day: Int): String = if (day <= 0) "" else hebrewNumeral(day, marks = false)
