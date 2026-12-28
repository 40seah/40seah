package app.fortyseah.calendar.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.fortyseah.calendar.ui.model.CalendarView
import app.fortyseah.calendar.ui.model.DayCell
import app.fortyseah.calendar.ui.model.DayRoom
import app.fortyseah.calendar.ui.model.HolidayLevel
import app.fortyseah.calendar.ui.model.TimeFit
import app.fortyseah.calendar.ui.model.WeekLines
import app.fortyseah.design.parts.press
import app.fortyseah.design.text.dateLineText
import app.fortyseah.design.text.holidayText
import app.fortyseah.design.text.parshaText
import app.fortyseah.design.text.shortDateText
import app.fortyseah.design.text.timeText
import app.fortyseah.design.text.title
import app.fortyseah.design.theme.CapFontScale
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.LineIconView
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.OneLine
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.color
import app.fortyseah.design.theme.layoutIsRtl
import app.fortyseah.design.theme.lineRoom
import app.fortyseah.zmanim.RestTime
import app.fortyseah.zmanim.hebrewNumeral
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/**
 * What an app draws behind a day of the calendar, over its whole square, knowing where the week starts and ends and
 * the room the day's own marks take.
 */
typealias DayDrawing<T> = DrawScope.(cell: DayCell<T>, weekStart: Boolean, weekEnd: Boolean, room: DayRoom) -> Unit

/** A day over what the app draws [behind] it. With no [onClick] it is a picture of a day. */
@Composable
private fun <T> DaySquare(
    cell: DayCell<T>,
    view: CalendarView,
    isSelected: Boolean,
    weekStart: Boolean,
    weekEnd: Boolean,
    room: DayRoom,
    time: TimeFit?,
    onClick: (() -> Unit)?,
    behind: DayDrawing<T>,
    modifier: Modifier,
) {
    val p = LocalPalette.current
    val type = MaterialTheme.typography
    val rtl = layoutIsRtl()
    val date = shortDateText(cell.date)
    val description = dayDescription(cell, date, view.holidaysShown)
    val ink = color(if (cell.inMonth) p.text else p.textMuted)
    Box(
        modifier
            // Around the press, whose description it takes over: the tour finds a day by its date alone.
            .semantics {
                selected = isSelected
                contentDescription = description
            }.press(onClick, description = date),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            behind(cell, weekStart, weekEnd, room)
            cell.holiday?.takeIf(room::showsLine)?.let { mark ->
                val gap = Space.Tight.toPx()
                val start = if (mark.first) gap else 0f
                val end = size.width - if (mark.last) gap else 0f
                val y = room.line.dp.toPx()
                drawLine(
                    ink,
                    Offset(if (rtl) size.width - start else start, y),
                    Offset(if (rtl) size.width - end else end, y),
                    strokeWidth = (if (mark.isYomTov) Sizes.Mark else Sizes.Line).toPx(),
                )
            }
        }
        cell.holiday?.let(room::shownPicture)?.let {
            LineIconView(it, ink, Modifier.align(Alignment.TopCenter).padding(top = Space.Tight), Sizes.InlineIcon)
        }
        if (cell.restTime != null && time != null) {
            TimeNote(cell.restTime, ink, time, Modifier.align(Alignment.BottomCenter).padding(bottom = room.foot.dp))
        }
        val ring = Modifier.height(room.number.dp).requiredSize(room.circle.dp)
        val mark =
            when {
                isSelected -> ring.background(color(p.text), CircleShape)
                cell.isToday -> ring.border(Sizes.Mark, color(p.text), CircleShape)
                else -> ring
            }
        // As printed calendars show it, with no geresh marks, in every language.
        val hebrewDay = hebrewNumeral(cell.day.hebrewDate.dayOfMonth, marks = false)
        val civilDay = cell.date.day.toString()
        Column(
            Modifier.padding(top = room.top.dp, bottom = room.bottom.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(mark, contentAlignment = Alignment.Center) {
                Text(
                    if (view.hebrew) hebrewDay else civilDay,
                    style =
                        type.titleMedium.copy(
                            fontWeight = if (cell.isToday) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                    color = if (isSelected) color(p.background) else ink,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            if (view.otherDates) {
                Text(
                    if (view.hebrew) civilDay else hebrewDay,
                    style = secondStyle(view.hebrew),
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
 * The weeks of the calendar, sharing their height evenly, on the Hebrew grid each over its parsha; with no [onSelect] a
 * picture of them. What they show gives way to that height, all alike, from their [normal] lines (ADR 0113).
 */
@Composable
fun <T> Weeks(
    weeks: List<List<DayCell<T>>>,
    view: CalendarView,
    modifier: Modifier = Modifier,
    selected: LocalDate? = null,
    normal: WeekLines = weekLines(weeks, view, normalText()),
    onSelect: ((LocalDate) -> Unit)? = null,
    behind: DayDrawing<T>,
) {
    val line = color(LocalPalette.current.border)
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val height = maxHeight.value / weeks.size
        val fitted = normal.fittedTo(height)
        val time = normal.timeIn(dayWidth(maxWidth))
        CapFontScale(fitted.scale) {
            val lines = weekLines(weeks, view, LocalDensity.current)
            val room = lines.dayRoom(if (fitted.parsha) height - lines.parsha else height)
            Column(Modifier.padding(horizontal = WeeksSide)) {
                weeks.forEachIndexed { w, week ->
                    Column(
                        Modifier.weight(1f).drawBehind {
                            if (w == weeks.lastIndex) return@drawBehind
                            drawLine(line, Offset(0f, size.height), Offset(size.width, size.height))
                        },
                    ) {
                        Row(Modifier.weight(1f)) {
                            week.forEachIndexed { i, cell ->
                                DaySquare(
                                    cell = cell,
                                    view = view,
                                    isSelected = cell.date == selected,
                                    weekStart = i == 0,
                                    weekEnd = i == week.lastIndex,
                                    room = room,
                                    time = time,
                                    onClick = onSelect?.let { { it(cell.date) } },
                                    behind = behind,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                )
                            }
                        }
                        if (fitted.parsha) Parsha(week)
                    }
                }
            }
        }
    }
}

/** Either side of the weeks, and of their days' names. */
internal val WeeksSide = Space.Tight

/** How wide a day is, in dp, where the weeks have [width]. */
internal fun dayWidth(width: Dp): Float = ((width - WeeksSide * 2) / DayOfWeek.entries.size).value

/**
 * The week's parsha on a line of its own under its days, at Shabbos's end: a day's square is too narrow for names such
 * as Mishpatim. Blank, keeping its line, in a week with none.
 */
@Composable
private fun Parsha(week: List<DayCell<*>>) {
    val name = week.firstNotNullOfOrNull { it.day.parsha }?.let { parshaText(it) }
    OneLine(
        name.orEmpty(),
        MaterialTheme.typography.labelSmall.copy(textAlign = TextAlign.End),
        color(LocalPalette.current.textMuted),
        Modifier.fillMaxWidth().padding(horizontal = Space.Small),
    )
}

/** The screen at the phone's normal text size. */
@Composable
internal fun normalText(): Density = Density(LocalDensity.current.density)

/** The lines [weeks] have when they show all they were asked to, at the text size of [density]. */
@Composable
internal fun weekLines(
    weeks: List<List<DayCell<*>>>,
    view: CalendarView,
    density: Density,
): WeekLines {
    val type = MaterialTheme.typography
    val times = view.holidaysShown == HolidayLevel.TIMES
    val shown = if (times) weeks.flatten().mapNotNull { it.restTime } else emptyList()
    val widest = shown.map { noteText(it) }.maxByOrNull { it.length }
    val measurer = rememberTextMeasurer()

    fun TextStyle.lineIf(shown: Boolean) = if (shown) lineRoom(density).value else 0f
    return WeekLines(
        number = type.titleMedium.lineRoom(density).value,
        second = secondStyle(view.hebrew).lineIf(view.otherDates),
        time = type.labelSmall.lineIf(times),
        parsha = type.labelSmall.lineIf(view.hebrew),
        timeWidth =
            widest?.let {
                // The theme asks for digits of one width, but a phone's own font may not have them.
                val size = measurer.measure(it.replace(DIGIT, "0"), type.labelSmall, density = density).size
                size.width / density.density
            } ?: 0f,
        holidays = view.holidaysShown != HolidayLevel.OFF,
    )
}

private val DIGIT = Regex("\\d")

/** The other calendar's date: Hebrew letters run a size larger than digits, as ה and ח look alike when small. */
@Composable
private fun secondStyle(hebrew: Boolean): TextStyle =
    if (hebrew) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium

@Composable
private fun noteText(time: RestTime): String = timeText(time.at, marked = false)

/** Candle lighting, or when Shabbos or Yom Tov ends, small, as large as [fit] has it. */
@Composable
private fun TimeNote(
    time: RestTime,
    ink: Color,
    fit: TimeFit,
    modifier: Modifier,
) = Row(modifier, Arrangement.spacedBy(Space.Tight), Alignment.CenterVertically) {
    if (fit.icon) LineIconView(if (time.begins) LineIcon.CANDLE else LineIcon.STARS, ink, size = Sizes.TimeIcon)
    CapFontScale(fit.scale) {
        Text(noteText(time), style = MaterialTheme.typography.labelSmall, color = ink, maxLines = 1)
    }
}

/** What a screen reader says of a day: its date, then the holiday and the time its marks stand for. */
@Composable
private fun dayDescription(
    cell: DayCell<*>,
    date: String,
    holidays: HolidayLevel,
): String {
    val holiday = if (cell.holiday != null && holidays != HolidayLevel.OFF) holidayText(cell.day) else null
    val time =
        cell.restTime?.takeIf { holidays == HolidayLevel.TIMES }?.let {
            dateLineText(stringResource(it.title), timeText(it.at))
        }
    return dateLineText(listOfNotNull(date, holiday, time))
}
