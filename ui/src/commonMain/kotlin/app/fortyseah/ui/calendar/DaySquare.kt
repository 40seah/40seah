package app.fortyseah.ui.calendar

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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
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
import app.fortyseah.design.model.Palette
import app.fortyseah.design.parts.drawSoftTint
import app.fortyseah.design.parts.press
import app.fortyseah.design.text.dateLineText
import app.fortyseah.design.text.holidayText
import app.fortyseah.design.text.parshaText
import app.fortyseah.design.text.shortDateText
import app.fortyseah.design.text.timeText
import app.fortyseah.design.theme.CapFontScale
import app.fortyseah.design.theme.Corner
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.LineIconView
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.OneLine
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.color
import app.fortyseah.design.theme.layoutIsRtl
import app.fortyseah.design.theme.lineRoom
import app.fortyseah.ui.model.DayCell
import app.fortyseah.ui.model.DayRoom
import app.fortyseah.ui.model.HolidayLevel
import app.fortyseah.ui.model.TimeFit
import app.fortyseah.ui.model.WeekLines
import app.fortyseah.ui.model.bandEnds
import app.fortyseah.ui.model.status
import app.fortyseah.ui.model.tint
import app.fortyseah.zmanim.RestTime
import app.fortyseah.zmanim.hebrewNumeral
import app.fortyseah.zmanim.ui.model.Zman
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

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
    holidays: HolidayLevel,
    room: DayRoom,
    time: TimeFit?,
    onClick: (() -> Unit)?,
    modifier: Modifier,
) {
    val p = LocalPalette.current
    val type = MaterialTheme.typography
    val rtl = layoutIsRtl()
    val date = shortDateText(cell.date)
    val description = dayDescription(cell, date, holidays)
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
            cell.holiday?.takeIf(room::showsLine)?.let { mark ->
                val gap = Space.Tight.toPx()
                val start = if (mark.first) gap else 0f
                val end = size.width - if (mark.last) gap else 0f
                val y = (if (room.pictures) Space.Tight + Sizes.InlineIcon / 2 else Space.Tight).toPx()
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
                    if (hebrew) hebrewDay else civilDay,
                    style =
                        type.titleMedium.copy(
                            fontWeight = if (cell.isToday) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                    color = if (isSelected) color(p.background) else ink,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            if (otherDates) {
                Text(
                    if (hebrew) civilDay else hebrewDay,
                    style = secondStyle(hebrew),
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

/**
 * The weeks of the calendar, sharing their height evenly, on the [hebrew] grid each over its parsha; with no [onSelect]
 * a picture of them. What they show gives way to that height, all alike, from their [normal] lines (ADR 0113).
 */
@Composable
internal fun Weeks(
    weeks: List<List<DayCell>>,
    modifier: Modifier = Modifier,
    hebrew: Boolean = false,
    otherDates: Boolean = false,
    selected: LocalDate? = null,
    holidays: HolidayLevel = HolidayLevel.OFF,
    normal: WeekLines = weekLines(weeks, hebrew, otherDates, holidays, normalText()),
    onSelect: ((LocalDate) -> Unit)? = null,
) {
    val line = color(LocalPalette.current.border)
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val height = maxHeight.value / weeks.size
        val fitted = normal.fittedTo(height)
        val time = normal.timeIn(dayWidth(maxWidth))
        CapFontScale(fitted.scale) {
            val lines = weekLines(weeks, hebrew, otherDates, holidays, LocalDensity.current)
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
                                    hebrew = hebrew,
                                    otherDates = otherDates,
                                    isSelected = cell.date == selected,
                                    weekStart = i == 0,
                                    weekEnd = i == week.lastIndex,
                                    holidays = holidays,
                                    room = room,
                                    time = time,
                                    onClick = onSelect?.let { { it(cell.date) } },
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
private fun Parsha(week: List<DayCell>) {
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
    weeks: List<List<DayCell>>,
    hebrew: Boolean,
    otherDates: Boolean,
    holidays: HolidayLevel,
    density: Density,
): WeekLines {
    val type = MaterialTheme.typography
    val times = holidays == HolidayLevel.TIMES
    val shown = if (times) weeks.flatten().mapNotNull { it.restTime } else emptyList()
    val widest = shown.map { noteText(it) }.maxByOrNull { it.length }
    val measurer = rememberTextMeasurer()

    fun TextStyle.lineIf(shown: Boolean) = if (shown) lineRoom(density).value else 0f
    return WeekLines(
        number = type.titleMedium.lineRoom(density).value,
        second = secondStyle(hebrew).lineIf(otherDates),
        time = type.labelSmall.lineIf(times),
        parsha = type.labelSmall.lineIf(hebrew),
        timeWidth =
            widest?.let {
                // The theme asks for digits of one width, but a phone's own font may not have them.
                val size = measurer.measure(it.replace(DIGIT, "0"), type.labelSmall, density = density).size
                size.width / density.density
            } ?: 0f,
        holidays = holidays != HolidayLevel.OFF,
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
    cell: DayCell,
    date: String,
    holidays: HolidayLevel,
): String {
    val holiday = if (cell.holiday != null && holidays != HolidayLevel.OFF) holidayText(cell.day) else null
    val time =
        cell.restTime?.takeIf { holidays == HolidayLevel.TIMES }?.let {
            val zman = if (it.begins) Zman.CANDLE_LIGHTING else Zman.HAVDALAH
            dateLineText(stringResource(zman.title), timeText(it.at))
        }
    return dateLineText(listOfNotNull(date, holiday, time))
}
