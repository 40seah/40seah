package app.fortyseah.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import app.fortyseah.engine.time.hebrewDate
import app.fortyseah.ui.model.DayCell
import app.fortyseah.ui.model.MonthGrid
import app.fortyseah.ui.model.Tint
import app.fortyseah.ui.model.monthAt
import app.fortyseah.ui.model.monthsBetween
import app.fortyseah.ui.parts.FillOrScroll
import app.fortyseah.ui.parts.GoToDate
import app.fortyseah.ui.parts.HomePager
import app.fortyseah.ui.parts.PagerHeading
import app.fortyseah.ui.parts.PullDown
import app.fortyseah.ui.parts.PullDownHandle
import app.fortyseah.ui.parts.press
import app.fortyseah.ui.parts.raised
import app.fortyseah.ui.parts.rememberHomePager
import app.fortyseah.ui.parts.softTint
import app.fortyseah.ui.parts.sunken
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.calendar_civil
import app.fortyseah.ui.res.calendar_dates_shown
import app.fortyseah.ui.res.calendar_hebrew
import app.fortyseah.ui.res.calendar_options
import app.fortyseah.ui.res.calendar_state_main
import app.fortyseah.ui.res.calendar_state_off
import app.fortyseah.ui.res.calendar_state_overlay
import app.fortyseah.ui.res.parshiyos
import app.fortyseah.ui.res.weekdays_calendar
import app.fortyseah.ui.text.civilMonthYear
import app.fortyseah.ui.text.civilSpan
import app.fortyseah.ui.text.hebrewMonthYear
import app.fortyseah.ui.text.hebrewSpan
import app.fortyseah.ui.theme.CapFontScale
import app.fortyseah.ui.theme.Corner
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.OneLine
import app.fortyseah.ui.theme.Sizes
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.theme.color
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

/** How many months either side of today the calendar can page to. */
private const val MONTHS_EACH_WAY = 120

/**
 * A month a page from [selected]'s; [month] gives the month an offset from today's, worked out again when [revision]
 * changes. Its pull-down holds the date picker and the 12 and א icons, dipping once while [onStripHinted] is given.
 */
@Composable
fun CalendarScreen(
    today: LocalDate,
    selected: LocalDate?,
    revision: Any,
    month: (offset: Int) -> MonthGrid?,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    hebrew: Boolean = false,
    otherDates: Boolean = false,
    onTapCalendar: (Boolean) -> Unit = {},
    onStripHinted: (() -> Unit)? = null,
) {
    fun days(offset: Int) = monthAt(today, offset, hebrew, LocalDate::hebrewDate)

    fun offsetOf(date: LocalDate) = monthsBetween(today, date, hebrew, LocalDate::hebrewDate)
    val pager = key(hebrew) { rememberHomePager(remember { selected?.let(::offsetOf) ?: 0 }, MONTHS_EACH_WAY) }
    var settled by remember(pager) { mutableStateOf<Int?>(null) }
    CapFontScale(GRID_FONT_SCALE) {
        PullDown(
            strip = {
                OneLine(
                    stringResource(Res.string.calendar_dates_shown),
                    MaterialTheme.typography.labelLarge,
                    color(LocalPalette.current.textMuted),
                    Modifier.weight(1f),
                )
                GoToDate(
                    { selected },
                    { days(pager.shown) },
                    { days(-MONTHS_EACH_WAY).start..days(MONTHS_EACH_WAY).endInclusive },
                ) { date ->
                    onSelect(date)
                    pager.go(offsetOf(date))
                }
                CalendarIcons(hebrew, otherDates, onTapCalendar)
            },
            modifier,
            onStripHinted,
        ) { toggle ->
            HomePager(pager, Modifier.weight(1f).fillMaxWidth(), onShown = { settled = it }) { offset ->
                val grid = remember(offset, hebrew, revision) { month(offset) }
                if (grid != null) {
                    MonthSheet(
                        grid,
                        selected,
                        otherDates,
                        onSelect,
                        pager.toToday(offset),
                        toggle,
                    ) { settled == offset }
                }
            }
        }
    }
}

/**
 * One scroll level: the weeks share the height the heading and key leave, down to the week floor, and the whole sheet
 * scrolls below it. [toToday] is null on today's month; once [settled] there, today's week is scrolled into view.
 */
@Composable
private fun MonthSheet(
    grid: MonthGrid,
    selected: LocalDate?,
    otherDates: Boolean,
    onSelect: (LocalDate) -> Unit,
    toToday: (() -> Unit)?,
    onHandle: () -> Unit,
    settled: () -> Boolean,
) {
    val p = LocalPalette.current
    val type = MaterialTheme.typography
    val shape = RoundedCornerShape(Corner.Sheet)
    val (circle, weekFloor) =
        with(LocalDensity.current) {
            val circle = (type.titleMedium.lineHeight.toDp() + Space.Small).coerceIn(Sizes.DayMark, Sizes.Touch)
            // The taller of a day's two second-line styles, so every month's weeks have the same floor; on the
            // Hebrew grid, a line more for the week's parsha.
            val day = maxOf(Sizes.Touch, circle + type.labelMedium.lineHeight.toDp())
            circle to if (grid.hebrew) day + type.labelSmall.lineHeight.toDp() else day
        }
    val todayRow = remember { BringIntoViewRequester() }
    val todayWeek = grid.weeks.indexOfFirst { week -> week.any { it.isToday } }
    if (todayWeek >= 0) {
        LaunchedEffect(Unit) {
            // Only once the month first settles: a neighbour's request would move the pager, and a later one could
            // scroll back past the top and open the strip. A request before the row is placed is dropped.
            snapshotFlow(settled).first { it }
            withFrameNanos {}
            todayRow.bringIntoView()
        }
    }
    FillOrScroll(
        floor = weekFloor * grid.weeks.size,
        above = {
            PullDownHandle(onHandle, stringResource(Res.string.calendar_options))
            PagerHeading(
                if (grid.hebrew) hebrewMonthYear(grid.hebrewFirst) else civilMonthYear(grid.first),
                if (grid.hebrew) civilSpan(grid.first, grid.last) else hebrewSpan(grid.hebrewFirst, grid.hebrewLast),
                toToday,
                Modifier.padding(start = Space.Large, end = Space.Medium, bottom = Space.Medium),
            )
            Weekdays()
        },
        below = { Key() },
        modifier =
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
                .raised(shape),
    ) {
        val line = color(p.border)
        Column(Modifier.fillMaxSize().padding(horizontal = Space.Tight)) {
            grid.weeks.forEachIndexed { w, week ->
                val ruled = w < grid.weeks.lastIndex
                Column(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .then(if (w == todayWeek) Modifier.bringIntoViewRequester(todayRow) else Modifier)
                        .drawBehind {
                            if (ruled) drawLine(line, Offset(0f, size.height), Offset(size.width, size.height))
                        },
                ) {
                    Row(Modifier.fillMaxWidth().weight(1f)) {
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
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                    }
                    if (grid.hebrew) Parsha(week)
                }
            }
        }
    }
}

/**
 * The week's parsha on a line of its own under its days, at Shabbos's end: a day's square is too narrow for names such
 * as Mishpatim. Blank, keeping its line, in a week with none.
 */
@Composable
private fun Parsha(week: List<DayCell>) {
    // The library's list starts with NONE, which a parsha here never is.
    val name = week.firstNotNullOfOrNull { it.parsha }?.let { stringArrayResource(Res.array.parshiyos)[it.ordinal - 1] }
    OneLine(
        name.orEmpty(),
        MaterialTheme.typography.labelSmall.copy(textAlign = TextAlign.End),
        color(LocalPalette.current.textMuted),
        Modifier.fillMaxWidth().padding(horizontal = Space.Small),
    )
}

/** The days' names over the weeks, Sunday first. */
@Composable
private fun Weekdays() {
    val p = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .background(color(p.background))
            .padding(horizontal = Space.Tight, vertical = Space.Small),
    ) {
        // Sunday first: the list is Monday-first, as kotlinx-datetime numbers the days.
        val names = stringArrayResource(Res.array.weekdays_calendar)
        (listOf(names[6]) + names.take(6)).forEach { d ->
            Text(
                d,
                style = MaterialTheme.typography.labelSmall,
                color = color(p.textMuted),
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** The key: what each tint means, in one quiet line along the foot of the sheet. */
@Composable
private fun Key() {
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
                Box(Modifier.size(Sizes.Swatch).softTint(color(tint.rgb(p)), RoundedCornerShape(Corner.Tiny)))
                Text(
                    stringResource(tint.keyName),
                    style = MaterialTheme.typography.labelMedium,
                    color = color(p.textMuted),
                )
            }
        }
    }
}

/** Main filled, overlay outlined, off plain: the state reads by shape, not colour. */
@Composable
private fun CalendarIcons(
    hebrew: Boolean,
    otherDates: Boolean,
    onTap: (Boolean) -> Unit,
) {
    val p = LocalPalette.current
    Row(
        Modifier.sunken().padding(Space.Tight),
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
                    ).press({ onTap(isHebrew) }, description = "$name, $state"),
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

/** The most the phone's font-size setting enlarges the month: beyond it two digits no longer fit a square. */
private const val GRID_FONT_SCALE = 1.5f
