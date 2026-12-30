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
import android.text.style.AbsoluteSizeSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StrikethroughSpan
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import android.util.TypedValue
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
    /** In pixels, the size it is written in whatever room it has, by a [view] that does not make it fit by itself. */
    val exact: Int? = null,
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

private fun paint(
    size: Int,
    isBold: Boolean = false,
) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
    textSize = size.toFloat()
    typeface = Typeface.create("sans-serif-medium", if (isBold) Typeface.BOLD else Typeface.NORMAL)
}

/** How wide [words] are on one line, in pixels, with all the room they want or with the [least] they need. */
internal fun Drawing.wide(
    words: Words,
    least: Boolean = false,
): Int = wide(words.text, paint(pixels(if (least) words.least else words.size), words.isBold))

/** [words] on no more lines than their least size needs: a place for more would leave a gap under them. */
internal fun Drawing.onFewestLines(
    words: Words,
    width: Int,
): Words {
    val least = pixels(words.least)
    return (1..words.lines).map { words.copy(lines = it) }.firstOrNull { fits(it, least, width) } ?: words
}

/** The size in pixels that a text of [size] has where it has room: with the phone's smallest text, the least there is. */
internal fun Drawing.most(
    @DimenRes size: Int,
): Int = maxOf(pixels(size), pixels(R.dimen.widget_text_least))

/** The largest size in pixels, from [least] up, in which [words] fit in [width]; null if none does. */
internal fun Drawing.largest(
    words: Words,
    least: Int,
    width: Int,
): Int? = (most(words.size) downTo least).firstOrNull { fits(words, it, width) }

private fun fits(
    words: Words,
    size: Int,
    width: Int,
): Boolean = fits(words.text, size, (width - words.start - words.end).coerceAtLeast(1), words.lines, words.isBold)

/** How wide [text] of [size] pixels is on one line. */
internal fun wide(
    text: CharSequence,
    size: Int,
): Int = wide(text, paint(size))

private fun wide(
    text: CharSequence,
    paint: TextPaint,
): Int = ceil(Layout.getDesiredWidth(text, paint)).toInt()

/** The width of the longest word, which a text view breaks in a narrower place before it makes the text smaller. */
private fun longestWord(
    text: CharSequence,
    paint: TextPaint,
): Float = WORD.findAll(text).maxOf { Layout.getDesiredWidth(text, it.range.first, it.range.last + 1, paint) }

private fun written(
    text: CharSequence,
    paint: TextPaint,
    width: Int,
): StaticLayout =
    StaticLayout.Builder
        .obtain(text, 0, text.length, paint, width)
        .setIncludePad(false)
        // As a text view has it: Hebrew letters are higher than the font's own.
        .apply { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) setUseLineSpacingFromFallbacks(true) }
        .build()

/** [text] of [size] pixels takes no more than [lines] in [width], and none of its words is broken. */
internal fun fits(
    text: CharSequence,
    size: Int,
    width: Int,
    lines: Int,
    isBold: Boolean = false,
): Boolean {
    val paint = paint(size, isBold)
    return longestWord(text, paint) <= width && written(text, paint, width).lineCount <= lines
}

/** How high [text] of [size] pixels is in [width]. */
internal fun high(
    text: CharSequence,
    size: Int,
    width: Int,
): Int = written(text, paint(size), width.coerceAtLeast(1)).height

/** How high the place of [words] is in [width] pixels, with all the room they want or with the [least] they need. */
internal fun Drawing.high(
    words: Words,
    width: Int,
    least: Boolean = false,
): Int {
    val inside = (width - words.start - words.end).coerceAtLeast(1)
    val wanted = pixels(words.size)
    val longest = longestWord(words.text, paint(wanted, words.isBold))
    val most = if (longest <= inside) wanted else (wanted * inside / longest).toInt() - 1
    val size = words.exact ?: if (least) most.coerceAtMost(pixels(words.least)) else most
    val written = written(words.text, paint(size, words.isBold), inside)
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

/** Puts [words] where [over] and [under] pixels are left free. */
private fun RemoteViews.place(
    words: Words,
    over: Int,
    under: Int,
    color: Int,
    isRtl: Boolean,
) {
    place(words.view, words.start, over, words.end, under, isRtl)
    words.beside.forEach { setViewPadding(it, 0, over, 0, under) }
    if (!words.isChip) write(words, color)
}

/** Leaves so many pixels free around what [view] shows, by padding: Android 11 lets us set nothing else. */
internal fun RemoteViews.place(
    @IdRes view: Int,
    start: Int,
    over: Int,
    end: Int,
    under: Int,
    isRtl: Boolean,
) {
    val (left, right) = if (isRtl) end to start else start to end
    setViewPadding(view, left, over, right, under)
}

/**
 * Writes [words] where the layout has them, in no more lines than would break a word to fill them. Without a [color]
 * they keep the layout's own, which turns dark with the phone.
 */
internal fun RemoteViews.write(
    words: Words,
    color: Int? = null,
) {
    setTextViewText(words.view, words.text)
    color?.let { setTextColor(words.view, it) }
    words.exact?.let { setTextViewTextSize(words.view, TypedValue.COMPLEX_UNIT_PX, it.toFloat()) }
    setTextViewMaxLines(words.view, words.lines.coerceAtMost(WORD.findAll(words.text).count()))
    // Also none, as a row of a list is written over another.
    setContentDescription(words.view, words.said)
}

/**
 * [figure] with its AM or PM, a [mark] of so large a share, beside it if it is a time, struck through where it [isOver].
 * The [day] before a time has so many pixels however small the time gets.
 */
internal fun figureText(
    figure: String,
    isOver: Boolean,
    mark: Float = SmallMark.fontSize.value,
    day: Int? = null,
): CharSequence =
    SpannableString(figure).apply {
        CLOCK.find(figure)?.range?.let { time ->
            val before = day?.let { AbsoluteSizeSpan(it) } ?: RelativeSizeSpan(mark)
            if (time.first > 0) style(before, to = time.first)
            if (time.last + 1 < length) style(RelativeSizeSpan(mark), time.last + 1)
        }
        if (isOver) style(StrikethroughSpan())
    }

/** [time], struck through where it [isOver]. */
internal fun struckText(
    time: String,
    isOver: Boolean,
): CharSequence = SpannableString(time).apply { if (isOver) style(StrikethroughSpan()) }

/** What a screen reader says of a name and its time. */
internal val ZmanLine.said: String get() = "$name $time"

/** The name of [zman] and its time, which stands out, and is struck through where it [isOver]. */
internal fun zmanText(
    zman: ZmanLine,
    isOver: Boolean = false,
    /** What is between the two. */
    gap: Char = ' ',
): CharSequence {
    val name = "${zman.name}$gap"
    return SpannableString(name + zman.time).apply {
        style(StyleSpan(Typeface.BOLD), name.length)
        if (isOver) style(StrikethroughSpan(), name.length)
    }
}

/** [text] in the weight that stands out a little beside the regular one. */
internal fun mediumText(text: String): CharSequence =
    SpannableString(text).apply { style(TypefaceSpan("sans-serif-medium")) }

private fun Spannable.style(
    span: Any,
    from: Int = 0,
    to: Int = length,
) = setSpan(span, from, to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

private val WORD = Regex("[^ \\n]+")
private val CLOCK = Regex("""\d+:\d\d""")
