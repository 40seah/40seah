package app.fortyseah.zmanim.android.widget

import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.IdRes
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.SmallMark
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

    /** The two times under each other or, in a wide widget, beside each other, and the title over them or before them. */
    private fun Drawing.rest(
        face: RestFace,
        size: SizeF,
    ): RemoteViews {
        val views = layout(R.layout.widget_rest)
        val (width, height) = setInside(views, size)
        val isWide = size.width >= Drawing.NARROW
        val isLow = size.height < TITLE_OVER
        val hasTitle = if (isLow) size.width >= TITLE_BESIDE else isWide || size.height >= Drawing.ONE_ROW
        val isBeside = hasTitle && isLow
        val hasIcons = size.width >= Drawing.SLIM && (hasTitle || !isLow)
        val isLarge = isWide && size.height >= Drawing.ONE_ROW

        val gap = pixels(R.dimen.widget_gap)
        val columns = (if (isWide) 2 else 1) + (if (isBeside) 1 else 0)
        val column = (width - (columns - 1) * gap) / columns
        val title = Words(R.id.widget_title, face.title, R.dimen.widget_text_title, isBold = true, lines = 2)
        val under = pixels(R.dimen.widget_gap_small)

        fun over(least: Boolean) = if (hasTitle && !isBeside) high(title, width, least) + under else 0

        val times = times(face, column, isLarge, hasIcons)
        val rows = if (isWide) listOf(level(times, column, height - over(least = true))) else times.map(::listOf)

        fun heights(least: Boolean) = listOf(over(least)) + rows.map { row -> row.maxOf { high(it, column, least) } }

        val ink = face.ink.text
        val high = shares(heights(least = false), heights(least = true), height)
        when {
            !hasTitle -> views.setViewVisibility(title.view, View.GONE)
            isBeside -> stack(views, listOf(title.copy(end = width - column)), ink, width, height, isCentered = true)
            else -> stack(views, listOf(title), ink, width, height, under = height - high.first() + under)
        }
        val more = (height - high.sum()).coerceAtLeast(0) / rows.size
        var top = high.first()
        for ((row, its) in rows.zip(high.drop(1))) {
            val room = its + more
            row.forEachIndexed { i, time ->
                val start = (columns - row.size + i) * (column + gap)
                val line = layout(R.layout.widget_rest_row)
                stack(line, time.words, ink, column, room, isCentered = true)
                line.setIcon(R.id.widget_icon, time.icon, ink, R.dimen.widget_icon_large)
                views.addView(time.holder, line)
                views.place(time.holder, start, top, width - start - column, height - top - room, isRtl)
            }
            top += room
        }
        return frame(size, views, today = null)
    }

    /** Candle lighting or the end, with its picture, in the place that [holder] is. */
    private data class Time(
        @param:IdRes val holder: Int,
        val icon: LineIcon?,
        val words: List<Words>,
    )

    private fun Drawing.high(
        time: Time,
        width: Int,
        least: Boolean,
    ): Int = time.words.sumOf { high(it, width, least) }

    /** [times] at one height beside each other, though one name takes more lines, as far as [room] has it to spare. */
    private fun Drawing.level(
        times: List<Time>,
        width: Int,
        room: Int,
    ): List<Time> {
        val spare = (room - times.maxOf { high(it, width, least = true) }).coerceAtLeast(0)
        val tallest = times.maxOf { high(it.words.first(), width) }
        return times.map { time ->
            val name = time.words.first()
            val more = (tallest - high(name, width)).coerceAtMost(spare)
            time.copy(words = listOf(name.copy(more = more)) + time.words.drop(1))
        }
    }

    private fun Drawing.times(
        face: RestFace,
        width: Int,
        isLarge: Boolean,
        hasIcons: Boolean,
    ): List<Time> {
        val start = if (hasIcons) pixels(R.dimen.widget_icon_large) + pixels(R.dimen.widget_row_gap) else 0
        val figure = if (isLarge) R.dimen.widget_figure_row else R.dimen.widget_figure_rest
        val small = if (isLarge) SmallMark.fontSize.value else SMALL
        val lines = listOf(face.candles, face.ends)
        val isPassed = listOf(face.candlesAreOver, false)
        val holders = listOf(if (isPassed[0]) R.id.widget_candles_passed else R.id.widget_candles, R.id.widget_ends)
        return lines.mapIndexed { i, line ->
            val name = onOneLine(Words(R.id.widget_name, line.name, lines = 2, start = start), width)
            val time =
                Words(
                    R.id.widget_time,
                    figureText(line.time, isOver = false, small),
                    figure,
                    isBold = true,
                    start = start,
                    said = said(line.time, isPassed = isPassed[i]),
                )
            Time(holders[i], line.icon.takeIf { hasIcons }, listOf(name, time))
        }
    }

    private companion object {
        /** In dp: from how high the title has room over the times, and in a lower one, from how wide before them. */
        const val TITLE_OVER = 70f
        const val TITLE_BESIDE = 330f

        /** A day or PM beside the smaller time, as large as the name over it. */
        const val SMALL = 0.62f
    }
}
