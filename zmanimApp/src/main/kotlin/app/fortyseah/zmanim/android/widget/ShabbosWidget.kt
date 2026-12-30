package app.fortyseah.zmanim.android.widget

import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.DimenRes
import androidx.annotation.IdRes
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.SmallMark
import app.fortyseah.luach.ui.widget.FaceRest
import app.fortyseah.luach.ui.widget.RestFace
import app.fortyseah.zmanim.android.R

/** The Shabbos or Yom Tov that is on or comes next: its name, candle lighting and its end, on the sky of sunset. */
class ShabbosWidget : HomeWidget() {
    override fun views(
        drawing: Drawing,
        spot: Spot,
    ): RemoteViews {
        val face = drawing.faces?.rest ?: return drawing.message(spot.size)
        return drawing.rest(face, spot.size)
    }

    private fun Drawing.rest(
        face: RestFace,
        size: SizeF,
    ): RemoteViews {
        val views = layout(R.layout.widget_rest)
        val (width, height) = setInside(views, size)
        val all = looks(size).map { content(face, it, width) }
        val content = all.firstNotNullOfOrNull { fitted(it, height) } ?: smallest(all.last())

        val ink = face.ink.text
        if (content.title == null) views.setViewVisibility(R.id.widget_title, View.GONE)
        val place = place(face, content, size, height)
        if (place == null) views.setViewVisibility(R.id.widget_place, View.GONE)
        val isBeside = content.look.title == TitleAt.BEFORE
        stack(views, listOfNotNull(content.title, place), ink, width, height, isCentered = isBeside)

        val over = over(content) + (place?.let { high(it, width) } ?: 0)
        val rows = content.rows
        val gap = pixels(R.dimen.widget_gap)
        val high = rows.map { high(it) }
        val more = (height - over - high.sum()).coerceAtLeast(0) / rows.size
        var top = over
        for ((row, its) in rows.zip(high)) {
            val room = its + more
            row.forEachIndexed { i, time ->
                val after = row.drop(i + 1).sumOf { it.width + gap }
                val line = layout(R.layout.widget_rest_row)
                val color = if (time.isPassed) face.ink.muted else ink
                stack(line, listOf(time.name, time.time), color, time.width, room, isCentered = true)
                line.setIcon(R.id.widget_icon, time.icon, color, R.dimen.widget_icon_large)
                views.addView(time.holder, line)
                views.place(time.holder, width - after - time.width, top, after, height - top - room, isRtl)
            }
            top += room
        }
        return frame(size, views, today = null)
    }

    /** The city under the title of a large widget, where nothing gets smaller for it; else null. */
    private fun Drawing.place(
        face: RestFace,
        content: Content,
        size: SizeF,
        height: Int,
    ): Words? =
        Words(R.id.widget_place, face.place).takeIf {
            val isLarge = size.width >= Drawing.NARROW && size.height >= Drawing.ONE_ROW
            isLarge && content.look.title == TitleAt.OVER && fitsWhole(it, content.width) &&
                high(content) + high(it, content.width) <= height
        }

    private enum class TitleAt { OVER, BEFORE, NOWHERE }

    /** Where the day of a Yom Tov's time is; the last is for a room too low for a name of two lines. */
    private enum class DayAt { BEFORE_TIME, AFTER_NAME, SMALL_BEFORE_TIME }

    /** How the parts are laid out: the two times beside each other in a [isWide] widget, else under each other. */
    private data class Look(
        val title: TitleAt,
        val day: DayAt,
        val isWide: Boolean,
        val hasIcons: Boolean,
        @param:DimenRes val figure: Int,
    ) {
        val columns = (if (isWide) 2 else 1) + (if (title == TitleAt.BEFORE) 1 else 0)
    }

    /** What a widget of [size] may look like, the best first. Its title gives way before the day of a time does. */
    private fun looks(size: SizeF): List<Look> {
        val isWide = size.width >= Drawing.NARROW
        val isLow = size.height < TITLE_OVER
        val isOneRow = size.height < Drawing.ONE_ROW
        val title =
            when {
                isLow -> if (size.width >= TITLE_BESIDE) TitleAt.BEFORE else TitleAt.NOWHERE
                isWide || !isOneRow -> TitleAt.OVER
                else -> TitleAt.NOWHERE
            }
        val hasIcons = size.width >= Drawing.SLIM && (title != TitleAt.NOWHERE || !isLow)
        val figure = if (isWide && !isOneRow) R.dimen.widget_figure_row else R.dimen.widget_figure_rest
        val titles = listOf(title, TitleAt.NOWHERE).distinct()
        return titles.flatMap { at -> DayAt.entries.map { Look(at, it, isWide, hasIcons, figure) } }
    }

    /** Candle lighting or the end, with its picture, in the place that [holder] is. */
    private data class Time(
        @param:IdRes val holder: Int,
        val icon: LineIcon?,
        val name: Words,
        val time: Words,
        /** In pixels, of the row. */
        val width: Int,
        val isPassed: Boolean,
    )

    /** All that is written, in a [width]. */
    private data class Content(
        val look: Look,
        val width: Int,
        val title: Words?,
        val times: List<Time>,
    ) {
        val rows get() = if (look.isWide) listOf(times) else times.map(::listOf)
    }

    private fun Drawing.content(
        face: RestFace,
        look: Look,
        width: Int,
    ): Content {
        val column = (width - (look.columns - 1) * pixels(R.dimen.widget_gap)) / look.columns
        val title =
            Words(
                R.id.widget_title,
                face.title,
                R.dimen.widget_text_title,
                isBold = true,
                lines = 2,
                end = if (look.title == TitleAt.BEFORE) width - column else 0,
            )
        val candles = time(R.id.widget_candles, face.candles, look, column, isPassed = face.candlesAreOver)
        val times = listOf(candles, time(R.id.widget_ends, face.ends, look, column))
        if (look.title != TitleAt.NOWHERE) return Content(look, width, title, times)
        return Content(look, width, title = null, if (look.isWide) withRoom(times) else times)
    }

    /** One of the two [times] that is too long for its half takes what it needs from the other's. */
    private fun Drawing.withRoom(times: List<Time>): List<Time> {
        val least = pixels(R.dimen.widget_text_least)
        val more = times.map { time -> (0..time.width).firstOrNull { fits(time.time, least, time.width + it) } ?: 0 }
        return times.zip(more) { time, its -> time.copy(width = time.width + 2 * its - more.sum()) }
    }

    private fun Drawing.time(
        @IdRes holder: Int,
        rest: FaceRest,
        look: Look,
        width: Int,
        isPassed: Boolean = false,
    ): Time {
        val line = rest.line
        val start = if (look.hasIcons) pixels(R.dimen.widget_icon_large) + pixels(R.dimen.widget_row_gap) else 0
        val isAfterName = look.day == DayAt.AFTER_NAME
        // A day is one word: its two parts stay together.
        val name = listOfNotNull(line.name, rest.day?.replace(' ', '\u00A0').takeIf { isAfterName }).joinToString(" ")
        val time = if (isAfterName) rest.time else line.time
        val isSmall = look.day == DayAt.SMALL_BEFORE_TIME
        val mark = if (isSmall || look.figure == R.dimen.widget_figure_row) SmallMark.fontSize.value else MARK
        val day =
            when {
                isAfterName || rest.day == null -> null
                isSmall -> pixels(R.dimen.widget_text_least)
                else -> most(R.dimen.widget_text)
            }
        return Time(
            holder,
            line.icon.takeIf { look.hasIcons },
            onFewestLines(Words(R.id.widget_name, name, lines = 3, start = start), width),
            Words(
                R.id.widget_time,
                day?.let { dayText(time, it) } ?: time,
                look.figure,
                isBold = true,
                mark = mark,
                start = start,
                said = said(time, isPassed = isPassed),
            ),
            width,
            isPassed,
        )
    }

    /** [content] in the largest sizes that fit in [height], one for both names and one for both times; null if none do. */
    private fun Drawing.fitted(
        content: Content,
        height: Int,
    ): Content? {
        val least = pixels(R.dimen.widget_text_least)
        val figure = pixels(content.look.figure)
        val leastTime = if (content.look.day == DayAt.BEFORE_TIME) (figure * Drawing.MUCH_LARGER).toInt() else least
        val title = content.title?.let { largest(it, least, content.width) ?: return null } ?: least
        val name = content.times.minOf { largest(it.name, least, it.width) ?: return null }
        val time = content.times.minOf { largest(it.time, leastTime, it.width) ?: return null }
        return (STEPS downTo 0).firstNotNullOfOrNull { step ->
            fun size(
                least: Int,
                most: Int,
            ) = least + (most - least) * step / STEPS
            sized(content, size(least, title), size(least, name), size(leastTime, time)).takeIf { high(it) <= height }
        }
    }

    /** For a room lower than any in Android's own table of them: as small as any text is. */
    private fun Drawing.smallest(content: Content): Content =
        pixels(R.dimen.widget_text_floor).let { sized(content, it, it, it) }

    /** [content] in so many pixels, and times beside each other at one height, though one name takes more lines. */
    private fun Drawing.sized(
        content: Content,
        title: Int,
        name: Int,
        time: Int,
    ): Content {
        val times = content.times.map { it.copy(name = it.name.copy(exact = name), time = it.time.copy(exact = time)) }
        val names = times.map { high(it.name, it.width) }
        val level = times.zip(names) { one, its -> one.copy(name = one.name.copy(more = names.max() - its)) }
        return content.copy(
            title = content.title?.copy(exact = title),
            times = if (content.look.isWide) level else times,
        )
    }

    private fun Drawing.high(row: List<Time>): Int = row.maxOf { high(it.name, it.width) + high(it.time, it.width) }

    /** How much of the height the title takes from the times. */
    private fun Drawing.over(content: Content): Int =
        content.title
            ?.takeIf { content.look.title == TitleAt.OVER }
            ?.let { high(it, content.width) + pixels(R.dimen.widget_gap_small) }
            ?: 0

    private fun Drawing.high(content: Content): Int {
        val times = over(content) + content.rows.sumOf { high(it) }
        return maxOf(times, content.title?.let { high(it, content.width) } ?: 0)
    }

    private companion object {
        /** In dp: from how high the title has room over the times, and in a lower one, from how wide before them. */
        const val TITLE_OVER = 70f
        const val TITLE_BESIDE = 330f

        /** AM or PM beside the smaller time, about as large as the name over it. */
        const val MARK = 0.62f

        /** In how many steps all texts get smaller together. */
        const val STEPS = 10
    }
}
