package app.fortyseah.zmanim.android.widget

import android.content.Intent
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.DimenRes
import androidx.annotation.IdRes
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.luach.ui.widget.DayFace
import app.fortyseah.luach.ui.widget.DayRow
import app.fortyseah.zmanim.TileGroup
import app.fortyseah.zmanim.android.R

/** The zmanim he picked for Today: a list on a card, under the date on a strip of the sky. */
class DayZmanimWidget : HomeWidget() {
    override fun views(
        drawing: Drawing,
        spot: Spot,
    ): RemoteViews {
        val face = drawing.faces?.day ?: return drawing.message(spot.size)
        return drawing.day(face, spot)
    }

    private fun Drawing.day(
        face: DayFace,
        spot: Spot,
    ): RemoteViews {
        val strip = SizeF(spot.size.width, dp(R.dimen.widget_head))
        val head = layout(R.layout.widget_day_head)
        val (width, height) = setInside(head, strip, R.dimen.widget_head_edge)
        val date = Words(R.id.widget_date, face.date, R.dimen.widget_text_time, isBold = true, lines = 2)
        val hebrewDate = Words(R.id.widget_hebrew_date, face.hebrewDate)
        val beside = width - pixels(R.dimen.widget_arc_width) - pixels(R.dimen.widget_gap)
        val hasArc = listOf(date, hebrewDate).all { wide(it) <= beside }
        val withPlace = hebrewDate.copy(text = face.dateAndPlace)
        val second = withPlace.takeIf { fitsWhole(it, if (hasArc) beside else width) } ?: hebrewDate
        stack(head, listOf(onFewestLines(date, width), second), face.ink.text, width, height, isCentered = true)
        val over = (pixels(R.dimen.widget_head) - pixels(R.dimen.widget_arc_height)) / 2
        val arc = arcAtEnd(strip, over).takeIf { hasArc }

        // Once another zman is next it is a new list, which starts from that one, wherever he had scrolled to.
        val next = face.rows.firstOrNull { it.isNext }?.key
        val card = layout(CARDS[1 + TileGroup.DAY_ZMANIM.indexOfFirst { it.key == next }])
        val list = LISTS[spot.nth % LISTS.size]
        LISTS.forEach { card.setViewVisibility(it, if (it == list) View.VISIBLE else View.GONE) }
        card.setRows(list, spot.id, rows(face, spot.size, width))
        return frame(strip, head, arc, card)
    }

    /**
     * The rows from the next zman on, with those before it that there is still room for in [size]. A home screen shows a
     * new list from its first row, so had it all that passed, the next one would be out of sight.
     */
    internal fun Drawing.rows(
        face: DayFace,
        size: SizeF,
        width: Int,
    ): List<Pair<String, RemoteViews>> {
        val hasChip = showsTimeLeft && size.width >= Drawing.WIDE
        val rows = if (hasChip) face.rows else face.rows.map { it.copy(chip = null) }
        val look = look(rows, width, hasIcon = size.width >= Drawing.SLIM)
        val inside = rows.map { high(it, look, width) }
        // As high as the one with a chip, which would else stand out from the rest.
        val withChip = chipHigh(rows.first().line.time, look, width)
        val high = inside.map { it.coerceAtLeast(withChip) }

        val foot = pixels(R.dimen.widget_gap_small) + pixels(R.dimen.widget_list_foot)
        val room = pixels(size.height) - pixels(R.dimen.widget_head) - foot
        val each = (room - high.sum()) / rows.size / 2
        val edge =
            if (each < pixels(R.dimen.widget_row_least)) {
                pixels(R.dimen.widget_row)
            } else {
                each.coerceAtMost(pixels(R.dimen.widget_row_most))
            }
        val full = rows.indices.firstOrNull { from -> high.drop(from).sumOf { it + 2 * edge } <= room }
        val start = rows.indexOfFirst { it.isNext }.coerceIn(0, full ?: rows.lastIndex)

        val side = (pixels(size.width) - width) / 2
        return rows.indices.drop(start).map { i ->
            val left = face.rows[i].chip.takeIf { showsTimeLeft && !hasChip }
            val views = row(rows[i], look, face.comingDay, left)
            val free = 2 * edge + high[i] - inside[i]
            views.setViewPadding(R.id.widget_row, side, free / 2, side, free - free / 2)
            rows[i].key to views
        }
    }

    /** The list writes a row over another, so what a row does not have is also taken away. */
    private fun Drawing.row(
        row: DayRow,
        look: Look,
        comingDay: String,
        /** How long is left, where only a screen reader says it. */
        left: String?,
    ): RemoteViews {
        val (layout, ground) =
            when {
                row.isOver -> R.layout.widget_day_row_over to R.color.widget_caution
                row.isPassed -> R.layout.widget_day_row_passed to 0
                else -> R.layout.widget_day_row to if (row.isNext) R.color.widget_next_row else 0
            }
        val views = layout(layout)
        // On the row's outermost view: Android looks for it nowhere else.
        val outermost = if (layout == R.layout.widget_day_row) R.id.widget_row else R.id.widget_row_themed
        views.setOnClickFillInIntent(outermost, Intent())
        views.setInt(R.id.widget_row, "setBackgroundResource", ground)
        views.setIcon(R.id.widget_icon, row.line.icon.takeIf { look.hasIcon })
        views.setIcon(R.id.widget_warning, LineIcon.WARNING.takeIf { row.isOver })
        views.setIcon(R.id.widget_coming, LineIcon.COMING_DAY.takeIf { row.isOfAnotherDay })
        views.setContentDescription(R.id.widget_coming, comingDay)

        val spoken = if (look.isUnder) row.line.said else row.line.time
        val said = said(spoken, row.isOver, row.isPassed, left)
        val name = Words(R.id.widget_name, look.text(row), lines = look.lines, said = said.takeIf { look.isUnder })
        val time = Words(R.id.widget_time, struckText(row.line.time, row.isOver), said = said)
        views.writeRow(R.id.widget_name, name, look.size)
        views.writeRow(R.id.widget_time, time.takeIf { !look.isUnder }, look.size)
        views.writeRow(R.id.widget_left, row.chip?.let { Words(R.id.widget_left, it) }, chipSize(look))
        return views
    }

    private fun RemoteViews.writeRow(
        @IdRes view: Int,
        words: Words?,
        size: Int,
    ) {
        setViewVisibility(view, if (words == null) View.GONE else View.VISIBLE)
        if (words == null) return
        write(words.copy(exact = size))
    }

    /** How the rows of a list are written: with text of [size] pixels, and the time under its name or at the end. */
    private class Look(
        val size: Int,
        val isUnder: Boolean,
        val hasIcon: Boolean,
    ) {
        val lines = if (isUnder) 3 else 2

        fun text(row: DayRow): CharSequence =
            when {
                isUnder -> nameAndTime(row.line, row.isOver, gap = '\n')
                row.isNext -> mediumText(row.line.name)
                else -> row.line.name
            }
    }

    /** The largest text with which all [rows] fit in [width]. The time is under the name if it is much larger so. */
    private fun Drawing.look(
        rows: List<DayRow>,
        width: Int,
        hasIcon: Boolean,
    ): Look {
        fun largest(
            isUnder: Boolean,
            @DimenRes least: Int,
        ) = (pixels(R.dimen.widget_text_name) downTo pixels(least) step pixels(R.dimen.widget_text_step))
            .map { Look(it, isUnder, hasIcon) }
            .firstOrNull { look -> rows.all { fits(it, look, width) } }

        val floor = R.dimen.widget_text_floor
        val under = largest(isUnder = true, floor) ?: Look(pixels(floor), isUnder = true, hasIcon)
        val beside = largest(isUnder = false, R.dimen.widget_text_least)
        return beside?.takeIf { it.size >= under.size * Drawing.MUCH_LARGER } ?: under
    }

    private fun Drawing.fits(
        row: DayRow,
        look: Look,
        width: Int,
    ) = fits(look.text(row), look.size, textWidth(row, look, width), look.lines)

    /** How high [row] is, without what is free over and under it. */
    private fun Drawing.high(
        row: DayRow,
        look: Look,
        width: Int,
    ): Int {
        val text = high(look.text(row), look.size, textWidth(row, look, width))
        return maxOf(text, row.chip?.let { chipHigh(it, look, width) } ?: 0)
    }

    /** What the other parts of [row] leave of [width] to its name. */
    private fun Drawing.textWidth(
        row: DayRow,
        look: Look,
        width: Int,
    ): Int {
        val icons = listOf(look.hasIcon, row.isOfAnotherDay, row.isOver).count { it }
        val chip = row.chip?.let { wide(it, chipSize(look)) + 2 * pixels(R.dimen.widget_chip_side) }
        val time = if (look.isUnder) null else wide(row.line.time, look.size)
        val gaps = icons + listOfNotNull(chip, time).size
        val between = icons * pixels(R.dimen.widget_icon) + gaps * pixels(R.dimen.widget_row_gap)
        return width - between - (chip ?: 0) - (time ?: 0)
    }

    private fun Drawing.chipHigh(
        text: String,
        look: Look,
        width: Int,
    ) = high(text, chipSize(look), width) + 2 * pixels(R.dimen.widget_chip_edge)

    private fun Drawing.chipSize(look: Look): Int =
        (look.size * CHIP_SHARE).toInt().coerceAtLeast(minOf(look.size, pixels(R.dimen.widget_text_least)))

    internal companion object {
        /** On Android 12 and older a list has one set of rows for all sizes it is shown in, so each size has its own. */
        private val LISTS = listOf(R.id.widget_list_1, R.id.widget_list_2, R.id.widget_list_3, R.id.widget_list_4)

        /**
         * One layout under many names, for no zman and for each of the [TileGroup.DAY_ZMANIM]. A home screen keeps what it
         * shows, with his scrolling, until the name is another.
         */
        val CARDS =
            listOf(
                R.layout.widget_day,
                R.layout.widget_day_2,
                R.layout.widget_day_3,
                R.layout.widget_day_4,
                R.layout.widget_day_5,
                R.layout.widget_day_6,
                R.layout.widget_day_7,
                R.layout.widget_day_8,
                R.layout.widget_day_9,
                R.layout.widget_day_10,
                R.layout.widget_day_11,
                R.layout.widget_day_12,
                R.layout.widget_day_13,
                R.layout.widget_day_14,
                R.layout.widget_day_15,
                R.layout.widget_day_16,
            )

        /** A chip's text by the row's. */
        private const val CHIP_SHARE = 0.8f
    }
}
