package app.fortyseah.ui.calendar

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.fortyseah.engine.time.HebrewDate
import app.fortyseah.engine.time.HebrewMonth
import app.fortyseah.ui.model.DayCell
import app.fortyseah.ui.model.MonthGrid
import app.fortyseah.ui.model.MonthKey
import app.fortyseah.ui.model.Palette
import app.fortyseah.ui.model.Tint
import app.fortyseah.ui.model.hebrewNumeral
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.adar_one
import app.fortyseah.ui.res.hebrew_month_year
import app.fortyseah.ui.res.hebrew_months
import app.fortyseah.ui.res.hebrew_months_span
import app.fortyseah.ui.res.hebrew_numerals
import app.fortyseah.ui.res.month_year
import app.fortyseah.ui.res.months_full
import app.fortyseah.ui.res.weekdays_narrow
import app.fortyseah.ui.text.shortDateText
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.color
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

/** How many months either side of today the calendar can page to. */
private const val MONTHS_EACH_WAY = 120

/**
 * The calendar: a month grid with only the day number in each square, shaded by actual time. Swiping moves
 * between months. Tapping a day selects it and opens its card.
 */
@Composable
fun CalendarScreen(
    today: LocalDate,
    selected: LocalDate?,
    revision: Any,
    month: (MonthKey) -> MonthGrid?,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val home = MonthKey.of(today)
    val pager = rememberPagerState(initialPage = MONTHS_EACH_WAY) { MONTHS_EACH_WAY * 2 + 1 }
    HorizontalPager(pager, modifier.fillMaxSize(), beyondViewportPageCount = 1) { page ->
        val key = home.plus(page - MONTHS_EACH_WAY)
        val grid = remember(key, revision) { month(key) }
        if (grid != null) MonthPage(grid, selected, onSelect)
    }
}

@Composable
private fun MonthPage(
    grid: MonthGrid,
    selected: LocalDate?,
    onSelect: (LocalDate) -> Unit,
) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 16.dp)) {
            val months = stringArrayResource(Res.array.months_full)
            Text(
                stringResource(Res.string.month_year, months[grid.month.month - 1], grid.month.year.toString()),
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                hebrewSpan(grid.hebrewFirst, grid.hebrewLast),
                style = MaterialTheme.typography.bodyMedium,
                color = color(p.textMuted),
            )
        }
        val narrow = stringArrayResource(Res.array.weekdays_narrow)
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
            // Sunday first: the list is Monday-first, as kotlinx-datetime numbers the days.
            (listOf(narrow[6]) + narrow.take(6)).forEach { d ->
                Text(
                    d,
                    style = MaterialTheme.typography.labelMedium,
                    color = color(p.textMuted),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        grid.weeks.forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { cell ->
                    DaySquare(cell, cell.date == selected, { onSelect(cell.date) }, Modifier.weight(1f))
                }
            }
        }
    }
}

/** "Kislev – Tevet 5787", or one month when the civil month lies inside it. */
@Composable
private fun hebrewSpan(
    first: HebrewDate,
    last: HebrewDate,
): String {
    val numerals = stringResource(Res.string.hebrew_numerals) == "true"
    val year = if (numerals) hebrewNumeral(last.year) else last.year.toString()
    val a = hebrewMonthName(first)
    val b = hebrewMonthName(last)
    return if (a == b) {
        stringResource(Res.string.hebrew_month_year, a, year)
    } else {
        stringResource(Res.string.hebrew_months_span, a, b, year)
    }
}

@Composable
private fun hebrewMonthName(date: HebrewDate): String =
    if (date.month == HebrewMonth.ADAR && date.isLeapYear) {
        stringResource(Res.string.adar_one)
    } else {
        stringArrayResource(Res.array.hebrew_months)[date.month.number - 1]
    }

/**
 * One square: the tints run midnight to midnight in the reading direction, so a shade starts or stops at the
 * moment it does. Today has a thin ring; the selected day a filled circle.
 */
@Composable
private fun DaySquare(
    cell: DayCell,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val p = LocalPalette.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val description = shortDateText(cell.date)
    Box(
        modifier
            .aspectRatio(SQUARE_RATIO)
            .padding(vertical = 2.dp)
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = description
                selected = isSelected
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            fun x(f: Float) = if (rtl) size.width * (1 - f) else size.width * f
            cell.shades.forEach { shade ->
                val a = x(shade.start)
                val b = x(shade.end)
                drawRect(
                    color(tintColor(shade.tint, p)),
                    topLeft = Offset(minOf(a, b), 0f),
                    size = Size(kotlin.math.abs(b - a), size.height),
                )
            }
            // A faint slate hatch where a shailah waits for its answer.
            cell.pending.forEach { span ->
                val a = x(span.start)
                val b = x(span.endInclusive)
                clipRect(minOf(a, b), 0f, maxOf(a, b), size.height) {
                    val step = 6.dp.toPx()
                    var i = -size.height
                    while (i < size.width) {
                        drawLine(
                            color(p.shailah).copy(alpha = 0.28f),
                            Offset(i, size.height),
                            Offset(i + size.height, 0f),
                            strokeWidth = 1.dp.toPx(),
                        )
                        i += step
                    }
                }
            }
        }
        val circle = Modifier.size(34.dp).clip(CircleShape)
        val mark =
            when {
                isSelected -> circle.background(color(p.text), CircleShape)
                cell.isToday -> circle.border(1.5.dp, color(p.text), CircleShape)
                else -> circle
            }
        Box(mark, contentAlignment = Alignment.Center) {
            Text(
                cell.date.day.toString(),
                style =
                    MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (cell.isToday) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                color =
                    when {
                        isSelected -> color(p.background)
                        cell.inMonth -> color(p.text)
                        else -> color(p.textMuted).copy(alpha = 0.6f)
                    },
            )
        }
    }
}

/** The calendar tint for [tint]: the light shade of the entry color that began it. */
fun tintColor(
    tint: Tint,
    p: Palette,
): Int =
    when (tint) {
        Tint.NIDDAH -> p.niddahTint
        Tint.SEVEN_DAYS -> p.sevenDaysTint
        Tint.ONAH -> p.onahTint
    }

private const val SQUARE_RATIO = 0.82f
