package app.fortyseah.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import app.fortyseah.design.parts.GoToDate
import app.fortyseah.design.parts.HomePager
import app.fortyseah.design.parts.LevelIcon
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.PagerHeading
import app.fortyseah.design.parts.PullDown
import app.fortyseah.design.parts.PullDownHandle
import app.fortyseah.design.parts.raised
import app.fortyseah.design.parts.rememberHomePager
import app.fortyseah.design.parts.softTint
import app.fortyseah.design.parts.sunken
import app.fortyseah.design.text.civilMonthYear
import app.fortyseah.design.text.civilSpan
import app.fortyseah.design.text.hebrewMonthYear
import app.fortyseah.design.text.hebrewSpan
import app.fortyseah.design.theme.CapFontScale
import app.fortyseah.design.theme.Corner
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.LineIconView
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.color
import app.fortyseah.ui.model.HolidayLevel
import app.fortyseah.ui.model.MonthGrid
import app.fortyseah.ui.model.Tint
import app.fortyseah.ui.model.WeekLines
import app.fortyseah.ui.model.monthAt
import app.fortyseah.ui.model.monthsBetween
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.calendar_civil
import app.fortyseah.ui.res.calendar_hebrew
import app.fortyseah.ui.res.calendar_holidays
import app.fortyseah.ui.res.calendar_no_room
import app.fortyseah.ui.res.calendar_options
import app.fortyseah.ui.res.calendar_state_main
import app.fortyseah.ui.res.calendar_state_off
import app.fortyseah.ui.res.calendar_state_overlay
import app.fortyseah.ui.res.weekdays_calendar
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

/** How many months either side of today the calendar can page to. */
private const val MONTHS_EACH_WAY = 120

/**
 * A month a page from [selected]'s; [month] gives the month an offset from today's, worked out again when [revision]
 * changes. Its pull-down holds the date picker and [CalendarIcons], dipping once while [onStripHinted] is given.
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
    holidays: HolidayLevel = HolidayLevel.PICTURES,
    onTapHolidays: () -> Unit = {},
    onStripHinted: (() -> Unit)? = null,
) {
    fun days(offset: Int) = monthAt(today, offset, hebrew)

    fun offsetOf(date: LocalDate) = monthsBetween(today, date, hebrew)
    val pager = key(hebrew) { rememberHomePager(remember { selected?.let(::offsetOf) ?: 0 }, MONTHS_EACH_WAY) }
    CapFontScale(GRID_FONT_SCALE) {
        PullDown(
            strip = {
                GoToDate(
                    { selected },
                    { days(pager.shown) },
                    { days(-MONTHS_EACH_WAY).start..days(MONTHS_EACH_WAY).endInclusive },
                ) { date ->
                    onSelect(date)
                    pager.go(offsetOf(date))
                }
                Spacer(Modifier.weight(1f))
                CalendarIcons(hebrew, otherDates, onTapCalendar, holidays, onTapHolidays)
            },
            modifier,
            onStripHinted,
        ) { toggle, pulled ->
            HomePager(pager, Modifier.weight(1f).fillMaxWidth()) { offset ->
                val grid = remember(offset, hebrew, revision) { month(offset) }
                if (grid != null) {
                    MonthSheet(
                        grid,
                        selected,
                        otherDates,
                        holidays,
                        onSelect,
                        pager.toToday(offset),
                        toggle,
                        pulled,
                    )
                }
            }
        }
    }
}

/** A whole month on one sheet that never scrolls (ADR 0113). [toToday] is null on today's month. */
@Composable
private fun MonthSheet(
    grid: MonthGrid,
    selected: LocalDate?,
    otherDates: Boolean,
    holidays: HolidayLevel,
    onSelect: (LocalDate) -> Unit,
    toToday: (() -> Unit)?,
    onHandle: () -> Unit,
    pulled: () -> Int,
) {
    val p = LocalPalette.current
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
            .raised(shape),
    ) {
        PullDownHandle(onHandle, stringResource(Res.string.calendar_options))
        val lines = weekLines(grid.weeks, grid.hebrew, otherDates, holidays, normalText())
        WholeWeeks(
            weeks = grid.weeks.size,
            lines = lines,
            pulled,
            modifier = Modifier.weight(1f),
            heading = {
                PagerHeading(
                    if (grid.hebrew) hebrewMonthYear(grid.hebrewFirst) else civilMonthYear(grid.first),
                    with(grid) { if (hebrew) civilSpan(first, last) else hebrewSpan(hebrewFirst, hebrewLast) },
                    toToday,
                    Modifier.padding(start = Space.Large, end = Space.Medium, bottom = Space.Medium),
                )
            },
        ) { Weeks(grid.weeks, Modifier, grid.hebrew, otherDates, selected, holidays, lines, onSelect) }
    }
}

/**
 * The [weeks] of [lines] under their [heading], with the key, a smaller heading or only a note as there is room; while
 * [pulled] down they may pass its foot. Its own layout, as a column cannot choose what to show by the height left.
 */
@Composable
private fun WholeWeeks(
    weeks: Int,
    lines: WeekLines,
    pulled: () -> Int,
    modifier: Modifier,
    heading: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val top = @Composable {
        Column {
            heading()
            Weekdays()
        }
    }
    val tops = @Composable {
        top()
        CapFontScale(1f) { top() }
    }
    val note = @Composable {
        Column {
            heading()
            Note(stringResource(Res.string.calendar_no_room))
        }
    }
    Layout(listOf(tops, content, { Key() }, note), modifier) { (heads, months, keys, notes), constraints ->
        val loose = Constraints(maxWidth = constraints.maxWidth)

        fun weekHeight(room: Int) = room.toDp().value / weeks
        val day = dayWidth(constraints.maxWidth.toDp())
        val head =
            heads.map { it.measure(loose) }.firstOrNull {
                lines.fit(day, weekHeight(constraints.maxHeight + pulled() - it.height))
            }
        val placed =
            if (head == null) {
                listOf(notes.single().measure(loose))
            } else {
                val room = constraints.maxHeight - head.height
                val key = keys.single().measure(loose).takeIf { weekHeight(room - it.height) >= lines.whole }
                val least = (WeekLines.LEAST_WEEK.dp * weeks).roundToPx()
                val month = Constraints.fixed(constraints.maxWidth, maxOf(room - (key?.height ?: 0), least))
                listOfNotNull(head, months.single().measure(month), key)
            }
        layout(constraints.maxWidth, constraints.maxHeight) {
            var y = 0
            placed.forEach {
                it.place(0, y)
                y += it.height
            }
        }
    }
}

/** The days' names over the weeks, Sunday first. */
@Composable
internal fun Weekdays() {
    val p = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .background(color(p.background))
            .padding(horizontal = WeeksSide, vertical = Space.Small),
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
                TintSwatch(tint)
                Text(
                    stringResource(tint.keyName),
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
internal fun TintSwatch(tint: Tint) = Swatch { softTint(color(tint.rgb(LocalPalette.current)), it) }

/** The strip's switches: the 12 and א of the two calendars, and the candles of the holidays and their times. */
@Composable
private fun CalendarIcons(
    hebrew: Boolean,
    otherDates: Boolean,
    onTapCalendar: (Boolean) -> Unit,
    holidays: HolidayLevel,
    onTapHolidays: () -> Unit,
) = Row(
    Modifier.sunken().padding(Space.Tight),
    horizontalArrangement = Arrangement.spacedBy(Space.Tight),
) {
    listOf(false, true).forEach { isHebrew ->
        val main = isHebrew == hebrew
        LevelIcon(
            stringResource(if (isHebrew) Res.string.calendar_hebrew else Res.string.calendar_civil),
            stringResource(
                when {
                    main -> Res.string.calendar_state_main
                    otherDates -> Res.string.calendar_state_overlay
                    else -> Res.string.calendar_state_off
                },
            ),
            filled = main,
            outlined = otherDates,
            { onTapCalendar(isHebrew) },
        ) { ink ->
            Text(
                if (isHebrew) "א" else "12",
                style =
                    with(MaterialTheme.typography) { if (isHebrew) titleLarge else labelLarge }
                        .copy(fontWeight = FontWeight.SemiBold),
                color = ink,
            )
        }
    }
    LevelIcon(
        stringResource(Res.string.calendar_holidays),
        stringResource(holidays.stateName),
        filled = holidays == HolidayLevel.TIMES,
        outlined = holidays == HolidayLevel.PICTURES,
        onTapHolidays,
    ) { ink -> LineIconView(LineIcon.CANDLES, ink, size = Sizes.ToolbarIcon) }
}

/** The most the phone's font-size setting enlarges the month: beyond it two digits no longer fit a square. */
internal const val GRID_FONT_SCALE = 1.5f
