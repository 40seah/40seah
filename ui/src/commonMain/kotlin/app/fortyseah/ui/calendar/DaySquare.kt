package app.fortyseah.ui.calendar

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import app.fortyseah.design.model.Palette
import app.fortyseah.design.parts.drawSoftTint
import app.fortyseah.design.parts.press
import app.fortyseah.design.text.dateLineText
import app.fortyseah.design.text.holidayText
import app.fortyseah.design.text.shortDateText
import app.fortyseah.design.text.timeText
import app.fortyseah.design.theme.Corner
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.LineIconView
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.color
import app.fortyseah.design.theme.layoutIsRtl
import app.fortyseah.ui.model.DayCell
import app.fortyseah.ui.model.HolidayLevel
import app.fortyseah.ui.model.HolidayMark
import app.fortyseah.ui.model.bandEnds
import app.fortyseah.ui.model.status
import app.fortyseah.ui.model.tint
import app.fortyseah.zmanim.CalendarTime
import app.fortyseah.zmanim.RestTime
import app.fortyseah.zmanim.hebrewNumeral
import app.fortyseah.zmanim.ui.model.title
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
    room: SquareRoom,
    onClick: (() -> Unit)?,
    modifier: Modifier,
) {
    val p = LocalPalette.current
    val type = MaterialTheme.typography
    val rtl = layoutIsRtl()
    val date = shortDateText(cell.date)
    val notes = dayNotes(cell, room.holidays)?.let { dateLineText(date, it) }
    val ink = color(if (cell.inMonth) p.text else p.textMuted)
    Box(
        modifier
            // Around the press, whose description it takes over: the tour finds a day by its date alone.
            .semantics {
                selected = isSelected
                if (notes != null) contentDescription = notes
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
        cell.restTime?.takeIf { room.times }?.let {
            TimeNote(it, ink, Modifier.align(Alignment.BottomCenter).padding(bottom = Space.Tight))
        }
        val ring = Modifier.size(room.circle)
        val mark =
            when {
                isSelected -> ring.background(color(p.text), CircleShape)
                cell.isToday -> ring.border(Sizes.Mark, color(p.text), CircleShape)
                else -> ring
            }
        // As printed calendars show it, with no geresh marks, in every language.
        val hebrewDay = hebrewNumeral(cell.day.hebrewDate.dayOfMonth, marks = false)
        val civilDay = cell.date.day.toString()
        Column(Modifier.padding(room.shift), horizontalAlignment = Alignment.CenterHorizontally) {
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
    holidays: HolidayLevel = HolidayLevel.OFF,
    onSelect: ((LocalDate) -> Unit)? = null,
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val room = squareRoom(DpSize(maxWidth / week.size, maxHeight), holidays, datesHeight(otherDates))
        Row {
            week.forEachIndexed { i, cell ->
                DaySquare(
                    cell = cell,
                    hebrew = hebrew,
                    otherDates = otherDates,
                    isSelected = cell.date == selected,
                    weekStart = i == 0,
                    weekEnd = i == week.lastIndex,
                    room = room,
                    onClick = onSelect?.let { { it(cell.date) } },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        }
    }
}

/** What a month's squares have room for beside their dates, the same in each. */
private class SquareRoom(
    val holidays: HolidayLevel,
    /** Room over the dates for a picture; without it, a holiday's first day has the line too. */
    val pictures: Boolean,
    val times: Boolean,
    val circle: Dp,
    /** Moves the dates off the middle where the square is too short for what is over or under them. */
    val shift: PaddingValues,
) {
    fun shownPicture(mark: HolidayMark): LineIcon? = mark.picture.takeIf { pictures && mark.first }

    fun showsLine(mark: HolidayMark): Boolean = holidays != HolidayLevel.OFF && shownPicture(mark) == null
}

/** The room in a [square] whose dates are [dates] high. */
@Composable
private fun squareRoom(
    square: DpSize,
    holidays: HolidayLevel,
    dates: Dp,
): SquareRoom {
    val style = MaterialTheme.typography.labelSmall
    val measurer = rememberTextMeasurer()
    return with(LocalDensity.current) {
        val spare = square.height - dates
        val picture = Space.Tight + Sizes.InlineIcon
        val time = style.lineHeight.toDp() + Space.Tight
        val timeWidth =
            measurer
                .measure(WIDEST_TIME, style)
                .size.width
                .toDp() + Sizes.TimeIcon + Space.Tight
        val pictures = holidays != HolidayLevel.OFF && spare >= picture
        val times = holidays == HolidayLevel.TIMES && spare >= picture + time && timeWidth <= square.width
        val over = if (pictures) picture else holidayLineRoom(holidays)
        val under = if (times) time else Space.None
        SquareRoom(
            holidays,
            pictures,
            times,
            dayCircle(),
            PaddingValues(
                top = (over * 2 - spare).coerceAtLeast(Space.None),
                bottom = (under * 2 - spare).coerceAtLeast(Space.None),
            ),
        )
    }
}

/** Every digit is as wide as the next, so no time is wider. */
private const val WIDEST_TIME = "00:00"

/** The room over the dates that a holiday's line needs in the shortest square. */
internal fun holidayLineRoom(holidays: HolidayLevel): Dp = if (holidays == HolidayLevel.OFF) Space.None else Space.Small

/** Candle lighting, or when Shabbos or Yom Tov ends, small at the foot of its day. */
@Composable
private fun TimeNote(
    time: RestTime,
    ink: Color,
    modifier: Modifier,
) = Row(modifier, Arrangement.spacedBy(Space.Tight), Alignment.CenterVertically) {
    LineIconView(if (time.begins) LineIcon.CANDLE else LineIcon.STARS, ink, size = Sizes.TimeIcon)
    Text(timeText(time.at, marked = false), style = MaterialTheme.typography.labelSmall, color = ink, maxLines = 1)
}

/** The holiday and the time that a day's picture, line and time stand for, for a screen reader. */
@Composable
private fun dayNotes(
    cell: DayCell,
    holidays: HolidayLevel,
): String? {
    val holiday = if (cell.holiday != null && holidays != HolidayLevel.OFF) holidayText(cell.day) else null
    val time =
        cell.restTime?.takeIf { holidays == HolidayLevel.TIMES }?.let {
            val zman = if (it.begins) CalendarTime.CANDLE_LIGHTING else CalendarTime.NIGHTFALL
            dateLineText(stringResource(zman.title), timeText(it.at))
        }
    return listOfNotNull(holiday, time).reduceOrNull { a, b -> dateLineText(a, b) }
}

/** How high a day's dates are: its number in its circle, and with [otherDates] the taller of the second line's styles. */
@Composable
internal fun datesHeight(otherDates: Boolean): Dp {
    val number = dayCircle()
    if (!otherDates) return number
    return number +
        with(LocalDensity.current) {
            MaterialTheme.typography.labelMedium.lineHeight
                .toDp()
        }
}

/** The circle around a day's number, which grows with the phone's font size. */
@Composable
private fun dayCircle(): Dp =
    with(LocalDensity.current) {
        (
            MaterialTheme.typography.titleMedium.lineHeight
                .toDp() + Space.Small
        ).coerceIn(Sizes.DayMark, Sizes.Touch)
    }
