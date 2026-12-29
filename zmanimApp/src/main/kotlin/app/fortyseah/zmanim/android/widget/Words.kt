package app.fortyseah.zmanim.android.widget

import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.text.Layout
import android.text.Spannable
import android.text.SpannableString
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.RelativeSizeSpan
import android.text.style.StrikethroughSpan
import android.text.style.StyleSpan
import android.widget.RemoteViews
import androidx.annotation.DimenRes
import androidx.annotation.IdRes
import androidx.core.widget.RemoteViewsCompat.setTextViewMaxLines
import app.fortyseah.design.theme.SmallMark
import app.fortyseah.luach.ui.widget.ZmanLine
import app.fortyseah.zmanim.android.R
import kotlin.math.ceil

/** A text of a widget. Its [view] fills what it is in, and [stack] keeps it to a place of its own there. */
internal data class Words(
    /** The text's own, or what holds a chip with it, at the foot of its place. */
    @param:IdRes val view: Int,
    val text: CharSequence,
    /** Its size where it has room, as the style of [view] has it, and the least that its place is made for. */
    @param:DimenRes val size: Int = R.dimen.widget_text,
    @param:DimenRes val least: Int = R.dimen.widget_text_least,
    val isBold: Boolean = false,
    val lines: Int = 1,
    /** What is left free before and after it, and over it, or in all by a chip, in pixels. */
    val start: Int = 0,
    val end: Int = 0,
    val more: Int = 0,
    /** Others in the same place, such as its picture. */
    val beside: List<Int> = emptyList(),
    /** What a screen reader says in place of it. */
    val said: String? = null,
    val isChip: Boolean = false,
)

private fun Words.paint(size: Int) =
    TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size.toFloat()
        typeface = Typeface.create("sans-serif-medium", if (isBold) Typeface.BOLD else Typeface.NORMAL)
    }

/** How wide [words] are on one line, in pixels, with all the room they want or with the [least] they need. */
internal fun Drawing.wide(
    words: Words,
    least: Boolean = false,
): Int = ceil(Layout.getDesiredWidth(words.text, words.paint(pixels(if (least) words.least else words.size)))).toInt()

/** How high the place of [words] is in [width] pixels, with all the room they want or with the [least] they need. */
internal fun Drawing.high(
    words: Words,
    width: Int,
    least: Boolean = false,
): Int {
    val inside = (width - words.start - words.end).coerceAtLeast(1)
    val wanted = pixels(words.size)
    // Any larger, and the longest word would be broken, which a text view does before it gets smaller.
    val longest =
        WORD.findAll(words.text).maxOf { word ->
            Layout.getDesiredWidth(words.text, word.range.first, word.range.last + 1, words.paint(wanted))
        }
    val most = if (longest <= inside) wanted else (wanted * inside / longest).toInt() - 1
    val size = if (least) most.coerceAtMost(pixels(words.least)) else most
    val written =
        StaticLayout.Builder
            .obtain(words.text, 0, words.text.length, words.paint(size), inside)
            .setIncludePad(false)
            // As a text view has it: Hebrew letters are higher than the font's own.
            .apply { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) setUseLineSpacingFromFallbacks(true) }
            .build()
    return written.getLineTop(written.lineCount.coerceAtMost(words.lines)) + words.more
}

/**
 * Writes [all] under each other, from the top or in the middle, and [last] over the lowest [under] pixels. What is short
 * of room takes from each a share of what it has over its least, and each text gets smaller until it fits its place.
 */
internal fun Drawing.stack(
    views: RemoteViews,
    all: List<Words>,
    color: Int,
    width: Int,
    height: Int,
    isCentered: Boolean = false,
    last: Words? = null,
    under: Int = 0,
) {
    val words = all + listOfNotNull(last)
    val most = words.map { high(it, width) }
    val least = words.map { high(it, width, least = true) }
    val room = height - under
    val share = (room - least.sum()).toFloat() / (most.sum() - least.sum()).coerceAtLeast(1)
    val high = most.zip(least) { a, b -> b + ((a - b) * share.coerceIn(0f, 1f)).toInt() }
    var top = if (isCentered) ((room - high.sum()) / 2).coerceAtLeast(0) else 0
    for ((one, its) in words.zip(high)) {
        if (one == last) top = room - its
        views.place(one, if (one.isChip) top else top + one.more, height - top - its, color, isRtl)
        top += its
    }
}

/** Puts [words] where [over] and [under] pixels are left free, by padding: Android 11 lets us set nothing else. */
private fun RemoteViews.place(
    words: Words,
    over: Int,
    under: Int,
    color: Int,
    isRtl: Boolean,
) {
    val (left, right) = if (isRtl) words.end to words.start else words.start to words.end
    setViewPadding(words.view, left, over, right, under)
    words.beside.forEach { setViewPadding(it, 0, over, 0, under) }
    if (!words.isChip) write(words, color)
}

/** Writes [words] where the layout has them, in no more lines than would break a word to fill them. */
internal fun RemoteViews.write(
    words: Words,
    color: Int,
) {
    setTextViewText(words.view, words.text)
    setTextColor(words.view, color)
    setTextViewMaxLines(words.view, words.lines.coerceAtMost(words.text.count { it == ' ' } + 1))
    words.said?.let { setContentDescription(words.view, it) }
}

/** [figure] with its AM or PM small beside it if it is a time, struck through where it [isOver]. */
internal fun figureText(
    figure: String,
    isOver: Boolean,
): CharSequence =
    SpannableString(figure).apply {
        CLOCK.find(figure)?.let { time ->
            val marks = listOf(0 to time.range.first, time.range.last + 1 to length)
            for ((from, to) in marks) if (from < to) style(RelativeSizeSpan(SmallMark.fontSize.value), from, to)
        }
        if (isOver) style(StrikethroughSpan())
    }

/** [time], struck through where it [isOver]. */
internal fun struckText(
    time: String,
    isOver: Boolean,
): CharSequence = SpannableString(time).apply { if (isOver) style(StrikethroughSpan()) }

/** The name of [zman] and its time, which stands out, and is struck through where it [isOver]. */
internal fun zmanText(
    zman: ZmanLine,
    isOver: Boolean = false,
): CharSequence {
    val name = "${zman.name} "
    return SpannableString(name + zman.time).apply {
        style(StyleSpan(Typeface.BOLD), name.length)
        if (isOver) style(StrikethroughSpan(), name.length)
    }
}

private fun Spannable.style(
    span: Any,
    from: Int = 0,
    to: Int = length,
) = setSpan(span, from, to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

private val WORD = Regex("[^ ]+")
private val CLOCK = Regex("""\d+:\d\d""")
