package app.fortyseah.calendar.ui.model

import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space

/**
 * What every week of a month on the calendar shows, in dp at one text size: the heights of its lines and the width of
 * its widest time, each 0 where it shows none. What gives way where the room is short is decided here (ADR 0113).
 */
data class WeekLines(
    val number: Float,
    val second: Float = 0f,
    val time: Float = 0f,
    val parsha: Float = 0f,
    val timeWidth: Float = 0f,
    /** The holidays are marked, over the dates. */
    val holidays: Boolean = false,
) {
    /** The room of a holiday's line, whose height is fixed. */
    private val mark = if (holidays) (Space.Tight + Sizes.Mark).value else 0f

    private val day = number + second + time

    /** The least height with nothing left out. */
    val whole: Float = maxOf(mark + day, LEAST_WEEK) + parsha

    /** For a week [height] high, from the lines at normal text: the parsha goes before text would be smaller. */
    fun fittedTo(height: Float): Fitted {
        val under = if (whole <= height) parsha else 0f
        val scale = (height - mark) / (day + under)
        return Fitted(
            scale = maxOf(1f, if (under > 0f) minOf(scale, (height - LEAST_WEEK) / under) else scale),
            parsha = under > 0f,
        )
    }

    /** How a time goes across a day [width] wide, from the lines at normal text; null where even that does not fit. */
    fun timeIn(width: Float): TimeFit? {
        if (timeWidth == 0f) return null
        val gap = Space.Tight.value
        val beside = (width - Sizes.TimeIcon.value - gap * 2) / timeWidth
        val alone = (width - gap) / timeWidth
        return TimeFit(if (beside >= 1f) beside else alone, icon = beside >= 1f).takeIf { it.scale >= 1f }
    }

    /** Whether a day of these lines, at normal text, fits [width] by [height] at all. */
    fun fit(
        width: Float,
        height: Float,
    ): Boolean = height >= LEAST_WEEK && (timeWidth == 0f || timeIn(width) != null)

    /** The room in a day [height] high for what is around its dates: the circle gives way first, then the picture. */
    fun dayRoom(height: Float): DayRoom {
        val gap = Space.Tight.value
        val free = height - day
        val picture = gap + Sizes.InlineIcon.value
        val pictures = holidays && free >= picture
        val over = if (pictures) picture else mark
        val left = free - over
        val foot = if (time > 0f) left.coerceIn(0f, gap) else 0f
        val most = (number + Space.Small.value).coerceIn(Sizes.DayMark.value, Sizes.Touch.value)
        val room = (number + left - foot).coerceIn(number, most)
        val spare = height - room - second
        return DayRoom(
            holidays,
            pictures,
            foot,
            number = room,
            circle = maxOf(room, number + Sizes.Mark.value),
            top = (over * 2 - spare).coerceAtLeast(0f),
            bottom = ((time + foot) * 2 - spare).coerceAtLeast(0f),
        )
    }

    /** How large the text may grow, and whether the parsha shows. */
    data class Fitted(
        val scale: Float,
        val parsha: Boolean,
    )

    companion object {
        /** The least height of a week: a finger's, which has a holiday's mark, the number and a line under it. */
        val LEAST_WEEK = Sizes.Touch.value
    }
}

/** How large a time's text may grow, and whether it has its candle or stars, which a narrow day leaves out. */
data class TimeFit(
    val scale: Float,
    val icon: Boolean,
)

/** Where a day's dates and marks go in its square, in dp. */
data class DayRoom(
    private val holidays: Boolean,
    /** Room over the dates for a picture; without it, a holiday's first day has the line too. */
    val pictures: Boolean,
    /** Under a time at the foot of its square. */
    val foot: Float,
    /** The room of a day's number, which its circle may pass where the square is short. */
    val number: Float,
    val circle: Float,
    /** What moves the dates off the middle, where the square is too short for what is over or under them. */
    val top: Float,
    val bottom: Float,
) {
    /** How far down a holiday's line is: through the middle of its picture, where there is room for one. */
    val line: Float = (if (pictures) Space.Tight + Sizes.InlineIcon / 2 else Space.Tight).value

    fun shownPicture(mark: HolidayMark): LineIcon? = mark.picture.takeIf { pictures && mark.first }

    fun showsLine(mark: HolidayMark): Boolean = holidays && shownPicture(mark) == null
}
