package app.fortyseah.zmanim.android.widget

import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.DimenRes
import androidx.annotation.IdRes
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.core.widget.RemoteViewsCompat.setImageViewColorFilter
import androidx.core.widget.RemoteViewsCompat.setTextViewMaxWidth
import app.fortyseah.design.theme.SmallMark
import app.fortyseah.luach.ui.widget.NextFace
import app.fortyseah.zmanim.android.R

/** The next zman: one row at first, and more of the day the larger he makes it. */
class NextZmanWidget : HomeWidget() {
    override fun views(
        drawing: Drawing,
        spot: Spot,
    ): RemoteViews {
        val size = spot.size
        val face = drawing.faces?.next ?: return drawing.message(size)
        return when {
            size.height < Drawing.ONE_ROW -> drawing.row(face, size)
            size.width < Drawing.NARROW -> drawing.square(face, size)
            else -> drawing.large(face, size)
        }
    }

    /** The zman, and in a wide one also the zman after it. */
    private fun Drawing.row(
        face: NextFace,
        size: SizeF,
    ): RemoteViews {
        val views = layout(R.layout.widget_next_row)
        val gap = pixels(R.dimen.widget_gap)
        val (all, height) = setInside(views, size)
        val after = addAfterBeside(views, face, size, height)
        val room = if (after == 0) all else all - after - 2 * gap - pixels(R.dimen.widget_line)

        val isUnder = size.width < CHIP_BESIDE && size.height >= CHIP_UNDER
        val (holder, other) =
            listOf(R.id.widget_chip_under, R.id.widget_chip_beside).run { if (isUnder) this else reversed() }
        views.setViewVisibility(other, View.GONE)
        val texts =
            listOf(
                Words(R.id.widget_name, face.short, lines = NAME_LINES),
                figure(face, R.dimen.widget_figure_row),
            )

        fun beside(chip: Chip?): Pair<List<Words>, Int> =
            when {
                chip == null -> texts to room
                isUnder -> texts + under(chip) to room
                else -> texts to room - chip.width - gap
            }
        val chip = chip(face, if (isUnder) room else room / 2, height, ::beside)
        val (words, width) = beside(chip)
        addChip(views, holder, face, chip)
        stack(views, words, face.ink.text, width, height, isCentered = true)
        return frame(size, views)
    }

    /** The zman after this one at the end of a row. Gives how many pixels wide it is, none without one. */
    private fun Drawing.addAfterBeside(
        views: RemoteViews,
        face: NextFace,
        size: SizeF,
        height: Int,
    ): Int {
        val after = face.after?.takeIf { size.width >= Drawing.WIDE }
        if (after == null) {
            views.setViewVisibility(R.id.widget_after, View.GONE)
            return 0
        }
        val time =
            Words(
                R.id.widget_after_time,
                struckText(after.time, face.afterIsOver),
                R.dimen.widget_text_time,
                isBold = true,
                said = said(after.time, face.afterIsOver),
            )
        val words = listOf(Words(R.id.widget_after_name, after.name, lines = 2), time)
        val width = words.maxOf(::wide).coerceAtMost(pixels(size.width * AFTER_SHARE))
        words.forEach { views.setTextViewMaxWidth(it.view, width) }
        stack(views, words, face.ink.text, width, height, isCentered = true)
        views.setImageViewColorFilter(R.id.widget_divider, face.ink.text)
        return width
    }

    /** The zman with its picture, and at the foot the one after it. */
    private fun Drawing.square(
        face: NextFace,
        size: SizeF,
    ): RemoteViews {
        val views = layout(R.layout.widget_next_square)
        val (width, height) = setInside(views, size)
        views.setIcon(R.id.widget_icon, face.icon, face.ink.text)
        val picture = pixels(R.dimen.widget_icon) + pixels(R.dimen.widget_gap_small)
        val name =
            Words(
                R.id.widget_name,
                face.short,
                R.dimen.widget_text_name,
                lines = NAME_LINES,
                start = if (face.icon == null) 0 else picture,
                beside = listOf(R.id.widget_icon),
            )
        val texts = listOf(name, figure(face, R.dimen.widget_figure_square))
        val after =
            after(face)?.copy(
                lines = 3,
                start = picture,
                more = pixels(R.dimen.widget_gap_small),
                beside = listOf(R.id.widget_after_icon),
            )
        views.setIcon(R.id.widget_after_icon, face.after?.icon, face.ink.text)
        val chip = chip(face, width, height) { listOfNotNull(name, texts.last(), under(it), after) to width }
        addChip(views, R.id.widget_chip_under, face, chip)
        stack(views, texts + listOfNotNull(chip?.let { under(it) }), face.ink.text, width, height, last = after)
        return frame(size, views)
    }

    /** The zman in full, over the one that has passed and the one after it, with the day's arc where it has room. */
    private fun Drawing.large(
        face: NextFace,
        size: SizeF,
    ): RemoteViews {
        val views = layout(R.layout.widget_next_large)
        val (width, height) = setInside(views, size)
        val gap = pixels(R.dimen.widget_gap)
        val name = Words(R.id.widget_name, face.words, R.dimen.widget_text_title, lines = NAME_LINES)
        val foot = addFoot(views, face, size, width)

        fun others(
            chip: Chip?,
            line: Words? = line(face),
            over: Int = 0,
        ) = listOfNotNull(
            figure(face, R.dimen.widget_figure_large)
                .copy(
                    least = R.dimen.widget_figure_least,
                    end = if (chip == null) 0 else chip.width + gap,
                    more = over,
                    beside = listOf(R.id.widget_chip_beside),
                ),
            line,
        )

        fun chipBeside(
            its: Words,
            over: Int = 0,
        ) = chip(face, width / 2, height - foot) { listOf(its) + others(it, over = over) to width }

        fun free(words: List<Words>) = height - foot - words.sumOf { high(it, width) }
        val arc = pixels(R.dimen.widget_arc_height)
        val first = chipBeside(name)
        val isAcross = free(listOf(name) + others(first)) >= arc + gap
        val isBeside = !isAcross && size.width >= ARC_BESIDE && size.height >= Drawing.TALL
        val wide = if (isBeside) pixels(R.dimen.widget_arc_width) else width
        val title = if (isBeside) name.copy(end = wide + gap) else name
        val wanted = if (isBeside) chipBeside(title) else null
        val over = wanted?.let { underArc(it, width, height - foot) { listOf(title) + others(wanted, over = it) } } ?: 0
        // Again, as the figure beside it may have got smaller.
        val chip = if (wanted == null) first else chipBeside(title, over)
        addChip(views, R.id.widget_chip_beside, face, chip)

        fun words(line: Words?) = listOf(title) + others(chip, line, over)
        val line = lineWithPlace(face, width) { free(words(it)) >= if (isAcross) arc + gap else 0 } ?: line(face)
        if (line == null) views.setViewVisibility(R.id.widget_line, View.GONE)
        val words = words(line)
        val free = free(words)
        stack(views, words, face.ink.text, width, height, under = if (isAcross) foot + free else foot)

        val side = pixels(R.dimen.widget_side)
        val top = (pixels(size.height) - height) / 2
        val place =
            when {
                isAcross -> {
                    val high = (free - gap).coerceAtMost(pixels(R.dimen.widget_arc_most))
                    IntRect(IntOffset(side, top + height - foot - (free + high) / 2), IntSize(wide, high))
                }

                isBeside -> {
                    arcAtEnd(size, top)
                }

                else -> {
                    null
                }
            }
        return frame(size, views, place)
    }

    /**
     * How much lower than right under the name the figure has to be, for the [chip] beside it to be under the small arc.
     * [texts] are the two and what is under them when it is so much lower: they may get smaller for it.
     */
    private fun Drawing.underArc(
        chip: Chip,
        width: Int,
        room: Int,
        texts: (Int) -> List<Words>,
    ): Int {
        // The arc's picture has some room under its line already.
        val arc = pixels(R.dimen.widget_arc_height) - pixels(R.dimen.widget_gap_small)
        val pill = high(chip.text, chip.size, chip.width) + 2 * pixels(R.dimen.widget_chip_edge)

        fun lower(than: Int): Int {
            val (name, figure) = stacked(texts(than), width, room).map { high(it, width) }
            return maxOf(than, arc - name - (figure - than - pill) / 2)
        }
        return generateSequence(0, ::lower).zipWithNext().first { (one, next) -> one == next }.first
    }

    private fun line(face: NextFace): Words? = face.line?.let { Words(R.id.widget_line, it, lines = 2) }

    /** The city beside the line under the time, or else under it where it [hasRoom]; null if a text would give way for it. */
    private fun Drawing.lineWithPlace(
        face: NextFace,
        width: Int,
        hasRoom: (Words) -> Boolean,
    ): Words? {
        val line = line(face)
        val beside = Words(R.id.widget_line, face.lineAndPlace)
        val under = line?.copy(text = "${line.text}\n${face.place}", lines = line.lines + 1)
        return beside.takeIf { fitsWhole(it, width) && (line != null || hasRoom(it)) }
            ?: under?.takeIf { fitsWhole(it, width) && hasRoom(it) }
    }

    /**
     * The zman that has passed, where each half of [width] has room, this one's for the word that it has passed too, and
     * the one after it. Gives how high the foot is, with its line.
     */
    private fun Drawing.addFoot(
        views: RemoteViews,
        face: NextFace,
        size: SizeF,
        width: Int,
    ): Int {
        val (text, muted) = face.ink.run { text to muted }
        val picture = pixels(R.dimen.widget_icon) + pixels(R.dimen.widget_gap_small)
        val half = (width - pixels(R.dimen.widget_gap)) / 2 - picture
        val foot = pixels(R.dimen.widget_foot)
        val after = after(face)
        val passed =
            face.passed
                ?.takeIf { size.width >= Drawing.WIDE }
                // That it has passed stays beside its time, on one line.
                ?.let { it.copy(time = it.time.replace(' ', '\u00A0')) }
                ?.let { Words(R.id.widget_passed_name, nameAndTime(it), lines = 2) }
                ?.takeIf { listOfNotNull(it, after).all { one -> fits(one, pixels(one.least), half) } }
        views.setImageViewColorFilter(R.id.widget_divider, text)
        views.setIcon(R.id.widget_passed_icon, face.passed?.icon.takeIf { passed != null }, muted)
        views.setIcon(R.id.widget_after_icon, face.after?.icon, text)
        if (passed == null) views.setViewVisibility(R.id.widget_passed, View.GONE)
        if (after == null) views.setViewVisibility(R.id.widget_after, View.GONE)
        passed?.let { views.write(sized(it, half, foot), muted) }
        after?.let { views.write(sized(it, if (passed == null) width - picture else half, foot), text) }
        return foot + pixels(R.dimen.widget_line)
    }

    private fun Drawing.figure(
        face: NextFace,
        @DimenRes size: Int,
    ) = Words(
        R.id.widget_figure,
        struckText(face.figure, face.isOver),
        size,
        isBold = true,
        mark = SmallMark.fontSize.value,
        said = said(face.figure, face.isOver),
    )

    private fun Drawing.after(face: NextFace): Words? =
        face.after?.let {
            Words(
                R.id.widget_after_name,
                nameAndTime(it, face.afterIsOver),
                lines = 2,
                said = said(it.said, face.afterIsOver),
            )
        }

    /**
     * How long is left, no wider than [most]; null where it does not say. Its text is no larger than the name gets, the
     * first of the texts that stand [beside] it, or with it, in a width and a [height], and no higher than its place.
     */
    private fun Drawing.chip(
        face: NextFace,
        most: Int,
        height: Int,
        beside: (Chip) -> Pair<List<Words>, Int>,
    ): Chip? {
        val text = face.chip?.takeIf { showsTimeLeft } ?: return null
        val wanted = chip(text, most, warns = face.isOver)
        val (texts, width) = beside(wanted)
        // It gives way with the others first.
        val words = texts.map { if (it.isChip) it.copy(exact = null) else it }
        val left = Words(R.id.widget_left, text, more = 2 * pixels(R.dimen.widget_chip_edge))
        val sizes =
            words.zip(shares(words, width, height)).mapNotNull { (one, its) ->
                when {
                    one == words.first() || one.isChip -> {
                        sizeIn(one, width, its)
                    }

                    R.id.widget_chip_beside in one.beside -> {
                        sizeIn(
                            left,
                            width,
                            high(sized(one, width, its), width) - one.more,
                        )
                    }

                    else -> {
                        null
                    }
                }
            }
        val least = pixels(R.dimen.widget_text_least)
        return chip(text, most, warns = face.isOver, size = minOf(wanted.size, sizes.min().coerceAtLeast(least)))
    }

    /** Puts [chip] into [holder], or takes that away without one. */
    private fun Drawing.addChip(
        views: RemoteViews,
        @IdRes holder: Int,
        face: NextFace,
        chip: Chip?,
    ) {
        if (chip == null) views.setViewVisibility(holder, View.GONE) else views.addChip(holder, chip, face.ink)
    }

    /** [chip] as one of the texts under each other. */
    private fun Drawing.under(chip: Chip) =
        Words(
            R.id.widget_chip_under,
            chip.text,
            exact = chip.size,
            more = 3 * pixels(R.dimen.widget_chip_edge),
            isChip = true,
        )

    /** In dp, what a home screen gives a widget: which layout has room for its texts, and for what of them. */
    private companion object {
        const val NAME_LINES = 3

        const val CHIP_UNDER = 70f
        const val CHIP_BESIDE = 330f
        const val AFTER_SHARE = 0.3f
        const val ARC_BESIDE = 340f
    }
}
