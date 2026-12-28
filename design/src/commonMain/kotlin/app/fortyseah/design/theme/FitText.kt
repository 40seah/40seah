package app.fortyseah.design.theme

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.modifiers.TextAutoSizeLayoutScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em

/**
 * [text] on one line: where it would not fit at [style]'s size it steps down through the theme's sizes, and only
 * where even the smallest is too wide does it wrap, so a long month's name is never cut off.
 */
@Composable
fun OneLine(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) = OneLine(AnnotatedString(text), style, color, modifier)

/** [OneLine] of a text with styles of its own in it. */
@Composable
fun OneLine(
    text: AnnotatedString,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) = Fitted(text, style, color, Fit.ONE_LINE, modifier)

/**
 * Wraps only at spaces and after dashes: where a word would not fit, the whole text steps down through the theme's
 * sizes. Its lines are centered, as on a button, or aligned by [textAlign].
 */
@Composable
fun WholeWords(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Center,
) = Fitted(AnnotatedString(text), style.copy(textAlign = textAlign), color, Fit.WHOLE_WORDS, modifier)

@Composable
private fun Fitted(
    text: AnnotatedString,
    style: TextStyle,
    color: Color,
    fit: Fit,
    modifier: Modifier,
) = BasicText(
    text,
    modifier,
    style.inEms().copy(color = color),
    autoSize = FitToTheme(MaterialTheme.typography.sizesDownFrom(style.fontSize), fit),
)

/**
 * The line height as the style's own share of its size, as Compose draws an sp line height at any font scale, so
 * lines keep their spacing at whatever size the text steps down to.
 */
private fun TextStyle.inEms(): TextStyle =
    if (lineHeight.isSp && fontSize.isSp) copy(lineHeight = (lineHeight.value / fontSize.value).em) else this

/** What it means for text to fit its space. */
internal enum class Fit {
    ONE_LINE,
    WHOLE_WORDS,
    ;

    fun fits(layout: TextLayoutResult): Boolean =
        !layout.didOverflowHeight &&
            when (this) {
                ONE_LINE -> layout.lineCount == 1
                WHOLE_WORDS -> !breaksInsideAWord(layout)
            }
}

/** Whether any line of [layout] ends partway through a word; a dash in the text ends one, a slash does not. */
fun breaksInsideAWord(layout: TextLayoutResult): Boolean {
    val text = layout.layoutInput.text.text
    return (1 until layout.lineCount).any { line ->
        val start = layout.getLineStart(line)
        start in 1 until text.length && !text[start - 1].endsAWord() && !text[start].isWhitespace()
    }
}

private fun Char.endsAWord(): Boolean = isWhitespace() || this in CharCategory.DASH_PUNCTUATION

/**
 * The theme's text sizes from [max] down, largest first: the only sizes fitted text may take, so it never lands
 * on a size of its own (ADR 0018).
 */
internal fun Typography.sizesDownFrom(max: TextUnit): List<TextUnit> =
    listOf(
        displaySmall,
        headlineMedium,
        headlineSmall,
        titleLarge,
        titleMedium,
        titleSmall,
        bodyLarge,
        bodyMedium,
        bodySmall,
        labelLarge,
        labelMedium,
        labelSmall,
    ).map { it.fontSize }
        .plus(numeralSizes)
        .filter { it.value <= max.value }
        .distinct()
        .sortedByDescending { it.value }
        .ifEmpty { listOf(max) }

/** The first of [sizes] at which [layout] [fits][Fit.fits], or the smallest when none does. */
internal fun firstFitting(
    sizes: List<TextUnit>,
    fit: Fit,
    layout: (TextUnit) -> TextLayoutResult,
): TextUnit = sizes.firstOrNull { fit.fits(layout(it)) } ?: sizes.last()

private data class FitToTheme(
    val sizes: List<TextUnit>,
    val fit: Fit,
) : TextAutoSize {
    override fun TextAutoSizeLayoutScope.getFontSize(
        constraints: Constraints,
        text: AnnotatedString,
    ): TextUnit = firstFitting(sizes, fit) { performLayout(constraints, text, it) }
}

/** The height of a line in this style, at the font size of [density]. */
fun TextStyle.lineRoom(density: Density): Dp = with(density) { lineHeight.toDp() }
