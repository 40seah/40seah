package app.fortyseah.ui.calendar

import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import app.fortyseah.ui.extras.LocalReduceMotion
import app.fortyseah.ui.model.MonthGrid
import app.fortyseah.ui.model.Tint
import app.fortyseah.ui.parts.Chip
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.calendar_civil
import app.fortyseah.ui.res.calendar_dates_shown
import app.fortyseah.ui.res.calendar_hebrew
import app.fortyseah.ui.res.calendar_options
import app.fortyseah.ui.res.calendar_state_main
import app.fortyseah.ui.res.calendar_state_off
import app.fortyseah.ui.res.calendar_state_overlay
import app.fortyseah.ui.res.hebrew_month_year
import app.fortyseah.ui.res.hebrew_months_span
import app.fortyseah.ui.res.month_year
import app.fortyseah.ui.res.months_full
import app.fortyseah.ui.res.span_two
import app.fortyseah.ui.res.tab_today
import app.fortyseah.ui.res.weekdays_calendar
import app.fortyseah.ui.text.hebrewMonthName
import app.fortyseah.ui.text.hebrewNumber
import app.fortyseah.ui.theme.CapFontScale
import app.fortyseah.ui.theme.Corner
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.OneLine
import app.fortyseah.ui.theme.Sizes
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.theme.color
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.plus
import kotlinx.datetime.yearMonth
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/** How many months either side of today the calendar can page to. */
private const val MONTHS_EACH_WAY = 120

/**
 * The calendar: one month to a page, printed on a sheet that is the same size every month, with the day number in
 * each square, shaded by actual time. Swiping sideways moves between months, and away from this month a Today
 * button on the sheet comes back to it. It opens [startMonth] months away from this one: the month of a day opened
 * from elsewhere. Tapping a day selects it and opens its card. With [hebrew] the months are Hebrew months, each
 * Shabbos carries its parsha; with [otherDates] each square also shows its date in the other calendar, small,
 * under its number.
 *
 * Pulling the sheet down, or tapping the handle on its top edge, uncovers the quick settings strip behind it
 * (see [QuickStrip]). With [hintStrip] the sheet dips once to show the strip is there, then calls
 * [onStripHinted].
 */
@Composable
fun CalendarScreen(
    today: LocalDate,
    selected: LocalDate?,
    revision: Any,
    month: (YearMonth) -> MonthGrid?,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    hebrew: Boolean = false,
    otherDates: Boolean = false,
    hebrewMonth: (Int) -> MonthGrid? = { null },
    onTapCalendar: (Boolean) -> Unit = {},
    hintStrip: Boolean = false,
    onStripHinted: () -> Unit = {},
    startMonth: Int = 0,
) {
    val home = today.yearMonth
    CapFontScale(GRID_FONT_SCALE) {
        val scope = rememberCoroutineScope()
        val still = LocalReduceMotion.current
        val strip = with(LocalDensity.current) { Sizes.QuickStrip.toPx() }
        // The sheet rests closed (false) or open (true), pulled down by the strip's height. Its offset is how far
        // down it is, in pixels. Let go, it goes the way of a flick, or else to the nearer of the two.
        val sheet =
            remember(strip) {
                AnchoredDraggableState(
                    false,
                    DraggableAnchors {
                        false at 0f
                        true at strip
                    },
                )
            }
        val uncovered by remember(sheet) { derivedStateOf { sheet.offset > 0f } }
        val settling = if (still) snap() else AnchoredDraggableDefaults.SnapAnimationSpec
        if (hintStrip) {
            LaunchedEffect(Unit) {
                if (!still) {
                    delay(STRIP_HINT_MILLIS)
                    sheet.animateTo(true)
                    delay(STRIP_HINT_MILLIS * 2)
                    sheet.animateTo(false)
                }
                onStripHinted()
            }
        }
        Column(
            modifier.fillMaxSize().anchoredDraggable(
                sheet,
                Orientation.Vertical,
                flingBehavior = AnchoredDraggableDefaults.flingBehavior(sheet, animationSpec = settling),
            ),
        ) {
            if (uncovered) {
                QuickStrip(
                    hebrew,
                    otherDates,
                    onTapCalendar,
                    // As tall as the sheet is pulled down, its content riding down with the sheet's top edge.
                    Modifier
                        .layout { measurable, constraints ->
                            val content = measurable.measure(constraints)
                            val height = sheet.offset.roundToInt()
                            layout(content.width, height) { content.place(0, height - content.height) }
                        }.clipToBounds()
                        .graphicsLayer { alpha = sheet.offset / strip },
                )
            }
            key(hebrew) {
                val pager =
                    rememberPagerState(
                        initialPage = MONTHS_EACH_WAY + startMonth.coerceIn(-MONTHS_EACH_WAY, MONTHS_EACH_WAY),
                    ) { MONTHS_EACH_WAY * 2 + 1 }
                HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth(), beyondViewportPageCount = 1) { page ->
                    val offset = page - MONTHS_EACH_WAY
                    val grid =
                        remember(offset, hebrew, revision) {
                            if (hebrew) hebrewMonth(offset) else month(home.plus(offset, DateTimeUnit.MONTH))
                        }
                    if (grid != null) {
                        val toToday: (() -> Unit)? =
                            if (offset == 0) null else ({ scope.launch { pager.animateScrollToPage(MONTHS_EACH_WAY) } })
                        MonthSheet(
                            grid,
                            selected,
                            otherDates,
                            onSelect,
                            toToday,
                            onHandle = { scope.launch { sheet.animateTo(sheet.offset < strip / 2, settling) } },
                        )
                    }
                }
            }
        }
    }
}

/**
 * The quick settings behind the sheet, out of sight until the sheet is pulled down, so the calendar itself stays
 * clear. For now it holds the two calendar icons (see [CalendarIcons]); a later quick setting goes here too.
 */
@Composable
private fun QuickStrip(
    hebrew: Boolean,
    otherDates: Boolean,
    onTapCalendar: (Boolean) -> Unit,
    modifier: Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .height(Sizes.QuickStrip)
            .padding(start = Space.Section, end = Space.Medium, top = Space.Small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.Medium),
    ) {
        OneLine(
            stringResource(Res.string.calendar_dates_shown),
            MaterialTheme.typography.labelLarge,
            color(LocalPalette.current.textMuted),
            Modifier.weight(1f),
        )
        CalendarIcons(hebrew, otherDates, onTapCalendar)
    }
}

/**
 * One month, as a page of a wall calendar: a handle, the heading, the weekdays, the weeks and the key. The sheet
 * fills the page whatever the month, and its weeks share the height between them, so a month of five weeks and
 * one of six end at the same place. [toToday] is null on the month that holds today, where there is nowhere to go
 * back to; [onHandle] opens or closes the quick settings strip.
 */
@Composable
private fun MonthSheet(
    grid: MonthGrid,
    selected: LocalDate?,
    otherDates: Boolean,
    onSelect: (LocalDate) -> Unit,
    toToday: (() -> Unit)?,
    onHandle: () -> Unit,
) {
    val p = LocalPalette.current
    val type = MaterialTheme.typography
    val shape = RoundedCornerShape(Corner.Sheet)
    Column(
        Modifier
            .fillMaxSize()
            .padding(start = Space.Small, end = Space.Small, top = Space.Small, bottom = Space.Tight)
            // The edges of two more sheets under this one: a calendar to page through.
            .drawBehind {
                // Each sheet underneath shows this far below the one on top.
                val edge = Sizes.SheetEdge.toPx()
                listOf(2 to p.border, 1 to p.surfaceMuted).forEach { (depth, rgb) ->
                    val inset = edge * depth * 1.2f
                    drawRoundRect(
                        color(rgb),
                        topLeft = Offset(inset, size.height / 2),
                        size = Size(size.width - inset * 2, size.height / 2 - edge * (2 - depth)),
                        cornerRadius = CornerRadius(Corner.Sheet.toPx()),
                    )
                }
            }.padding(bottom = Sizes.SheetEdge * 2)
            .clip(shape)
            .background(color(p.surface))
            .border(Sizes.Line, color(p.border), shape),
    ) {
        val options = stringResource(Res.string.calendar_options)
        Box(
            Modifier
                .fillMaxWidth()
                .height(Sizes.HandleArea)
                .clickable(role = Role.Button, onClick = onHandle)
                .semantics { contentDescription = options },
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(Sizes.Handle).background(color(p.border), CircleShape))
        }
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = Sizes.Row)
                .padding(start = Space.Large, end = Space.Medium, bottom = Space.Medium),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.Medium),
        ) {
            Column(Modifier.weight(1f)) {
                OneLine(
                    if (grid.hebrew) hebrewMonthYear(grid.hebrewFirst) else civilMonthYear(grid.first),
                    type.headlineMedium,
                    color(p.text),
                )
                OneLine(
                    if (grid.hebrew) {
                        civilSpan(
                            grid.first,
                            grid.last,
                        )
                    } else {
                        hebrewSpan(grid.hebrewFirst, grid.hebrewLast)
                    },
                    type.bodyMedium,
                    color(p.textMuted),
                )
            }
            if (toToday != null) Chip(stringResource(Res.string.tab_today), toToday, filled = true)
        }
        Row(
            Modifier
                .fillMaxWidth()
                .background(
                    color(p.background),
                ).padding(horizontal = Space.Tight, vertical = Space.Small),
        ) {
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
        val circle =
            with(LocalDensity.current) {
                (type.titleMedium.lineHeight.toDp() + Space.Small).coerceIn(Sizes.DayMark, Sizes.Touch)
            }
        val secondLine = with(LocalDensity.current) { type.labelMedium.lineHeight.toDp() }
        val smallestRow = maxOf(Sizes.WeekRow, circle + secondLine + Space.Medium)
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(horizontal = Space.Tight)) {
            // The weeks share the sheet. Only where they cannot all fit at their smallest do they scroll.
            val rowHeight = maxOf(smallestRow, maxHeight / grid.weeks.size)
            val line = color(p.border)
            Column(Modifier.verticalScroll(rememberScrollState(), enabled = rowHeight * grid.weeks.size > maxHeight)) {
                grid.weeks.forEachIndexed { w, week ->
                    val ruled = w < grid.weeks.lastIndex
                    Row(
                        Modifier.fillMaxWidth().drawBehind {
                            if (ruled) drawLine(line, Offset(0f, size.height), Offset(size.width, size.height))
                        },
                    ) {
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
            }
        }
        // The key: what each tint means, in one quiet line along the foot of the sheet.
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
                    Box(Modifier.size(Sizes.Swatch).background(color(tint.rgb(p)), RoundedCornerShape(Corner.Tiny)))
                    Text(stringResource(tint.keyName), style = type.labelMedium, color = color(p.textMuted))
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
        Modifier.clip(RoundedCornerShape(Corner.Card)).background(color(p.surfaceMuted)).padding(Space.Tight),
        horizontalArrangement = Arrangement.spacedBy(Space.Tight),
    ) {
        listOf(false, true).forEach { isHebrew ->
            val main = isHebrew == hebrew
            val shape = RoundedCornerShape(Corner.Small)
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
                    .size(Sizes.Touch)
                    .clip(shape)
                    .then(
                        when {
                            main -> Modifier.background(color(p.text), shape)
                            otherDates -> Modifier.border(Sizes.Outline, color(p.text), shape)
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
private fun hebrewMonthYear(date: HebrewLocalDate): String =
    stringResource(Res.string.hebrew_month_year, hebrewMonthName(date), hebrewNumber(date.year.toInt()))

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

/** "Kislev – Tevet 5787", or one month when the civil month lies inside it. */
@Composable
private fun hebrewSpan(
    first: HebrewLocalDate,
    last: HebrewLocalDate,
): String {
    val a = hebrewMonthName(first)
    val b = hebrewMonthName(last)
    return if (a == b) {
        hebrewMonthYear(last)
    } else {
        stringResource(Res.string.hebrew_months_span, a, b, hebrewNumber(last.year.toInt()))
    }
}

/** The most the phone's font-size setting enlarges the month: beyond it two digits no longer fit a square. */
private const val GRID_FONT_SCALE = 1.5f

/** The pause before the sheet dips to show the strip the first time; it stays down twice as long. */
private const val STRIP_HINT_MILLIS = 600L
