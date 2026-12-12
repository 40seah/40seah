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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import app.fortyseah.ui.res.calendar_civil
import app.fortyseah.ui.res.calendar_hebrew
import app.fortyseah.ui.res.calendar_state_main
import app.fortyseah.ui.res.calendar_state_off
import app.fortyseah.ui.res.calendar_state_overlay
import app.fortyseah.ui.res.hebrew_month_year
import app.fortyseah.ui.res.hebrew_months
import app.fortyseah.ui.res.hebrew_months_span
import app.fortyseah.ui.res.hebrew_numerals
import app.fortyseah.ui.res.month_year
import app.fortyseah.ui.res.months_full
import app.fortyseah.ui.res.parshiyos
import app.fortyseah.ui.res.span_two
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
 * between months. Tapping a day selects it and opens its card. With [hebrew] the months are Hebrew months, each
 * Shabbos carries its parsha; with [otherDates] each square also shows its date in the other calendar, small.
 * Two icons in the header set both (see [CalendarIcons]).
 */
@Composable
fun CalendarScreen(
    today: LocalDate,
    selected: LocalDate?,
    revision: Any,
    month: (MonthKey) -> MonthGrid?,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    hebrew: Boolean = false,
    otherDates: Boolean = false,
    hebrewMonth: (Int) -> MonthGrid? = { null },
    onTapCalendar: (Boolean) -> Unit = {},
) {
    val home = MonthKey.of(today)
    key(hebrew) {
        val pager = rememberPagerState(initialPage = MONTHS_EACH_WAY) { MONTHS_EACH_WAY * 2 + 1 }
        HorizontalPager(pager, modifier.fillMaxSize(), beyondViewportPageCount = 1) { page ->
            val offset = page - MONTHS_EACH_WAY
            val grid =
                remember(offset, hebrew, revision) {
                    if (hebrew) hebrewMonth(offset) else month(home.plus(offset))
                }
            if (grid != null) MonthPage(grid, selected, otherDates, onSelect, onTapCalendar)
        }
    }
}

@Composable
private fun MonthPage(
    grid: MonthGrid,
    selected: LocalDate?,
    otherDates: Boolean,
    onSelect: (LocalDate) -> Unit,
    onTapCalendar: (Boolean) -> Unit,
) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 24.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (grid.hebrew) hebrewMonthYear(grid.hebrewFirst) else civilMonthYear(grid.first),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    if (grid.hebrew) {
                        civilSpan(
                            grid.first,
                            grid.last,
                        )
                    } else {
                        hebrewSpan(grid.hebrewFirst, grid.hebrewLast)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = color(p.textMuted),
                )
            }
            CalendarIcons(grid.hebrew, otherDates, onTapCalendar)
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
                    DaySquare(
                        cell,
                        grid.hebrew,
                        otherDates,
                        cell.date == selected,
                        { onSelect(cell.date) },
                        Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/**
 * The two calendar icons, side by side in a pill: "12" for the Gregorian calendar and א for the Hebrew one. The
 * main calendar's icon is filled, the overlay's outlined, and an icon that is off plain, so the state reads by
 * shape, not by colour.
 */
@Composable
private fun CalendarIcons(
    hebrew: Boolean,
    otherDates: Boolean,
    onTap: (Boolean) -> Unit,
) {
    val p = LocalPalette.current
    Row(
        Modifier.clip(RoundedCornerShape(16.dp)).background(color(p.surfaceMuted)).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        listOf(false, true).forEach { isHebrew ->
            val main = isHebrew == hebrew
            val shape = RoundedCornerShape(12.dp)
            val state =
                stringResource(
                    when {
                        main -> Res.string.calendar_state_main
                        otherDates -> Res.string.calendar_state_overlay
                        else -> Res.string.calendar_state_off
                    },
                )
            val name = stringResource(if (isHebrew) Res.string.calendar_hebrew else Res.string.calendar_civil)
            Box(
                Modifier
                    .size(44.dp)
                    .clip(shape)
                    .then(
                        when {
                            main -> Modifier.background(color(p.text), shape)
                            otherDates -> Modifier.border(2.dp, color(p.text), shape)
                            else -> Modifier
                        },
                    ).clickable(role = Role.Button) { onTap(isHebrew) }
                    .semantics { contentDescription = "$name, $state" },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (isHebrew) "א" else "12",
                    style =
                        MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = if (isHebrew) 19.sp else 15.sp,
                        ),
                    color =
                        when {
                            main -> color(p.background)
                            otherDates -> color(p.text)
                            else -> color(p.textMuted)
                        },
                )
            }
        }
    }
}

/** "December 2026". */
@Composable
private fun civilMonthYear(date: LocalDate): String =
    stringResource(
        Res.string.month_year,
        stringArrayResource(Res.array.months_full)[date.month.ordinal],
        date.year.toString(),
    )

/** "Tevet 5787". */
@Composable
private fun hebrewMonthYear(date: HebrewDate): String {
    val numerals = stringResource(Res.string.hebrew_numerals) == "true"
    val year = if (numerals) hebrewNumeral(date.year) else date.year.toString()
    return stringResource(Res.string.hebrew_month_year, hebrewMonthName(date), year)
}

/** "November – December 2026", or "December 2026 – January 2027" across a new year. */
@Composable
private fun civilSpan(
    first: LocalDate,
    last: LocalDate,
): String {
    val months = stringArrayResource(Res.array.months_full)
    return when {
        first.month == last.month && first.year == last.year -> {
            civilMonthYear(first)
        }

        first.year == last.year -> {
            stringResource(
                Res.string.hebrew_months_span,
                months[first.month.ordinal],
                months[last.month.ordinal],
                last.year.toString(),
            )
        }

        else -> {
            stringResource(Res.string.span_two, civilMonthYear(first), civilMonthYear(last))
        }
    }
}

/** A day of the month for a square: digits, or Hebrew letters without the geresh marks in Hebrew and Yiddish. */
@Composable
private fun hebrewDayText(day: Int): String =
    if (day <= 0) {
        ""
    } else if (stringResource(Res.string.hebrew_numerals) == "true") {
        hebrewNumeral(day).filter { it != '׳' && it != '״' }
    } else {
        day.toString()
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
    hebrew: Boolean,
    otherDates: Boolean,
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
        val hebrewDay = hebrewDayText(cell.hebrewDay)
        if (otherDates) {
            // The other calendar's date, small in the top corner.
            Text(
                if (hebrew) cell.date.day.toString() else hebrewDay,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = color(p.textMuted).copy(alpha = if (cell.inMonth) 1f else 0.6f),
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 2.dp, end = 4.dp),
            )
        }
        val parsha = cell.parsha
        if (hebrew && parsha != null) {
            Text(
                stringArrayResource(Res.array.parshiyos)[parsha.ordinal],
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = color(p.textMuted),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier =
                    Modifier
                        .align(
                            Alignment.BottomCenter,
                        ).fillMaxWidth()
                        .padding(bottom = 2.dp, start = 2.dp, end = 2.dp),
            )
        }
        Box(mark, contentAlignment = Alignment.Center) {
            Text(
                if (hebrew) hebrewDay else cell.date.day.toString(),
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
