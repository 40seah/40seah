package app.fortyseah.ui.calendar

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.fortyseah.engine.time.HebrewDate
import app.fortyseah.engine.time.HebrewMonth
import app.fortyseah.ui.model.DayCell
import app.fortyseah.ui.model.MonthGrid
import app.fortyseah.ui.model.MonthKey
import app.fortyseah.ui.model.Palette
import app.fortyseah.ui.model.Tint
import app.fortyseah.ui.model.bandEnds
import app.fortyseah.ui.model.hebrewNumeral
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.adar_one
import app.fortyseah.ui.res.calendar_civil
import app.fortyseah.ui.res.calendar_hebrew
import app.fortyseah.ui.res.calendar_key_niddah
import app.fortyseah.ui.res.calendar_key_onah
import app.fortyseah.ui.res.calendar_key_seven_days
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
import app.fortyseah.ui.res.tab_today
import app.fortyseah.ui.res.weekdays_calendar
import app.fortyseah.ui.text.shortDateText
import app.fortyseah.ui.theme.CapFontScale
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.color
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

/** How many months either side of today the calendar can page to. */
private const val MONTHS_EACH_WAY = 120

/**
 * The calendar: a month grid with the day number in each square, shaded by actual time. Swiping moves between
 * months, and away from this month a Today button comes back to it. Tapping a day selects it and opens its card.
 * With [hebrew] the months are Hebrew months, each Shabbos carries its parsha; with [otherDates] each square also
 * shows its date in the other calendar, small, under its number. Two icons in the header set both (see
 * [CalendarIcons]).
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
        val scope = rememberCoroutineScope()
        HorizontalPager(pager, modifier.fillMaxSize(), beyondViewportPageCount = 1) { page ->
            val offset = page - MONTHS_EACH_WAY
            val grid =
                remember(offset, hebrew, revision) {
                    if (hebrew) hebrewMonth(offset) else month(home.plus(offset))
                }
            if (grid != null) {
                val toToday: (() -> Unit)? =
                    if (offset == 0) null else ({ scope.launch { pager.animateScrollToPage(MONTHS_EACH_WAY) } })
                CapFontScale(
                    GRID_FONT_SCALE,
                ) { MonthPage(grid, selected, otherDates, onSelect, onTapCalendar, toToday) }
            }
        }
    }
}

/** One month. [toToday] is null on the month that holds today, where there is nowhere to go back to. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthPage(
    grid: MonthGrid,
    selected: LocalDate?,
    otherDates: Boolean,
    onSelect: (LocalDate) -> Unit,
    onTapCalendar: (Boolean) -> Unit,
    toToday: (() -> Unit)?,
) {
    val p = LocalPalette.current
    val type = MaterialTheme.typography
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 24.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (grid.hebrew) hebrewMonthYear(grid.hebrewFirst) else civilMonthYear(grid.first),
                    style = type.headlineMedium,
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
                    style = type.bodyMedium,
                    color = color(p.textMuted),
                )
            }
            if (toToday != null) {
                Text(
                    stringResource(Res.string.tab_today),
                    style = type.labelMedium,
                    color = color(p.text),
                    modifier =
                        Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(color(p.surfaceMuted))
                            .clickable(role = Role.Button, onClick = toToday)
                            .heightIn(min = 44.dp)
                            .padding(horizontal = 14.dp)
                            .wrapContentHeight(),
                )
            }
            CalendarIcons(grid.hebrew, otherDates, onTapCalendar)
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
            // Sunday first: the list is Monday-first, as kotlinx-datetime numbers the days.
            val names = stringArrayResource(Res.array.weekdays_calendar)
            (listOf(names[6]) + names.take(6)).forEach { d ->
                Text(
                    d,
                    style = type.labelSmall,
                    color = color(p.textMuted),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        // Rows grow with the phone's font size (up to GRID_FONT_SCALE), so larger text is never cut off.
        val circle = with(LocalDensity.current) { (type.titleMedium.lineHeight.toDp() + 8.dp).coerceIn(36.dp, 48.dp) }
        val secondLine = with(LocalDensity.current) { type.labelMedium.lineHeight.toDp() }
        val rowHeight = maxOf(72.dp, circle + secondLine + 14.dp)
        grid.weeks.forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEachIndexed { i, cell ->
                    DaySquare(
                        cell = cell,
                        hebrew = grid.hebrew,
                        otherDates = otherDates,
                        isSelected = cell.date == selected,
                        weekStart = i == 0,
                        weekEnd = i == week.lastIndex,
                        circle = circle,
                        onClick = { onSelect(cell.date) },
                        modifier = Modifier.weight(1f).height(rowHeight),
                    )
                }
            }
        }
        // The key: what each tint means, in one quiet line.
        FlowRow(
            Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            TINT_NAMES.forEach { (tint, name) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(Modifier.size(18.dp, 12.dp).background(color(tintColor(tint, p)), RoundedCornerShape(4.dp)))
                    Text(stringResource(name), style = type.labelMedium, color = color(p.textMuted))
                }
            }
        }
    }
}

/** The tints in the order they happen, each with its name for the key. */
private val TINT_NAMES =
    listOf(
        Tint.NIDDAH to Res.string.calendar_key_niddah,
        Tint.SEVEN_DAYS to Res.string.calendar_key_seven_days,
        Tint.ONAH to Res.string.calendar_key_onah,
    )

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
                        with(MaterialTheme.typography) { if (isHebrew) titleLarge else labelLarge }
                            .copy(fontWeight = FontWeight.SemiBold),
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

/**
 * A day of the Hebrew month for a square: Hebrew letters without the geresh marks, in every language, as printed
 * calendars show it. Beside a civil date in digits, letters cannot be taken for the other calendar's number.
 */
private fun hebrewDayText(day: Int): String = if (day <= 0) "" else hebrewNumeral(day).filter { it != '׳' && it != '״' }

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
 * moment it does, as a band rounded where its stretch begins, ends or meets the edge of the week. Today has a
 * ring; the selected day a filled circle. Under the number, small: the parsha on a Shabbos of a Hebrew month,
 * otherwise the other calendar's date when [otherDates] is on.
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
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val p = LocalPalette.current
    val type = MaterialTheme.typography
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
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
            val round = CornerRadius(BAND_RADIUS.toPx())
            cell.shades.forEach { shade ->
                val ends = bandEnds(cell.shades, shade, weekStart, weekEnd)
                val left = if (if (rtl) ends.end else ends.start) round else CornerRadius.Zero
                val right = if (if (rtl) ends.start else ends.end) round else CornerRadius.Zero
                val a = x(shade.start)
                val b = x(shade.end)
                val band = Rect(minOf(a, b), inset, maxOf(a, b), size.height - inset)
                drawPath(
                    Path().apply { addRoundRect(RoundRect(band, left, right, right, left)) },
                    color(tintColor(shade.tint, p)),
                )
            }
            // A faint slate hatch where a shailah waits for its answer.
            cell.pending.forEach { span ->
                val a = x(span.start)
                val b = x(span.endInclusive)
                clipRect(minOf(a, b), inset, maxOf(a, b), size.height - inset) {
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
        val ring = Modifier.size(circle)
        val mark =
            when {
                isSelected -> ring.background(color(p.text), CircleShape)
                cell.isToday -> ring.border(2.dp, color(p.text), CircleShape)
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

/** The most the phone's font-size setting enlarges the month: beyond it two digits no longer fit a square. */
private const val GRID_FONT_SCALE = 1.5f

private val BAND_INSET = 3.dp
private val BAND_RADIUS = 10.dp
