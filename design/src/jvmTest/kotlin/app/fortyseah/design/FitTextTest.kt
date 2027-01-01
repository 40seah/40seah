package app.fortyseah.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.fortyseah.design.text.largeTimeText
import app.fortyseah.design.theme.Fit
import app.fortyseah.design.theme.OneLine
import app.fortyseah.design.theme.breaksInsideAWord
import app.fortyseah.design.theme.firstFitting
import app.fortyseah.design.theme.sizesDownFrom
import app.fortyseah.screenkit.composed
import app.fortyseah.screenkit.layoutsOf
import app.fortyseah.screenkit.nodesDrawn
import app.fortyseah.screenkit.read
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

/** Text that must fit its space steps down through the theme's own sizes, and never breaks inside a word. */
class FitTextTest {
    /** On iOS and desktop Compose would shrink it twice, were it the first style at its place. */
    @Test
    fun theMarkOfALargeTimeIsTheSameShareOfAnySize() =
        composed(400, 200) { keep ->
            val measurer = rememberTextMeasurer()
            val time = largeTimeText(Instant.parse("2026-12-29T14:02:00Z"), TimeZone.UTC)
            keep(
                listOf(54.sp, 28.sp).map { size ->
                    val style = TextStyle(fontSize = size)
                    val (marked, plain) =
                        listOf(time, AnnotatedString(time.text)).map {
                            measurer.measure(it, style).getBoundingBox(time.text.lastIndex).width
                        }
                    marked / plain
                },
            )
        }.forEach { assertEquals(0.42f, it, 0.03f) }

    /** Lays [text] out at each size [width] px wide, with the theme's sizes from [max] down, and hands back [check]. */
    private fun <T> measuring(
        text: String,
        width: Int,
        check: (sizes: List<TextUnit>, layout: (TextUnit) -> TextLayoutResult) -> T,
    ): T =
        composed(400, 200) { keep ->
            val measurer = rememberTextMeasurer()
            val style = MaterialTheme.typography.labelMedium
            keep(
                check(MaterialTheme.typography.sizesDownFrom(20.sp)) {
                    measurer.measure(text, style.copy(fontSize = it), constraints = Constraints(maxWidth = width))
                },
            )
        }

    @Test
    fun onlyTheThemesSizesAreTried() {
        val sizes = measuring("x", 100) { sizes, _ -> sizes }
        assertEquals(listOf(20f, 18f, 16f, 14f, 12f), sizes.map { it.value })
    }

    @Test
    fun aWordTooWideForItsLineIsCaught() {
        assertTrue(measuring("Sukkos", 30) { _, layout -> breaksInsideAWord(layout(20.sp)) })
        assertFalse(measuring("Sukkos", 300) { _, layout -> breaksInsideAWord(layout(20.sp)) })
        assertFalse(measuring("Rosh Chodesh", 70) { _, layout -> breaksInsideAWord(layout(12.sp)) })
    }

    @Test
    fun aBreakAfterAHyphenOrAMaqafIsNotInsideAWord() {
        // Each of these texts has room for its first word and the mark on a line, but not for both words.
        fun caught(text: String): Boolean =
            measuring(text, 70) { _, layout ->
                val drawn = layout(12.sp)
                assertEquals(listOf(0, text.length / 2 + 1), (0 until drawn.lineCount).map(drawn::getLineStart), text)
                breaksInsideAWord(drawn)
            }
        assertFalse(caught("Sukkos-Sukkos"), "after a hyphen")
        assertFalse(caught("שבועות\u05BEשבועות"), "after a maqaf")
        assertTrue(caught("Sukkos/Sukkos"), "after a slash")
        assertTrue(measuring("Sukkos-Sukkos", 30) { _, layout -> breaksInsideAWord(layout(20.sp)) }, "between letters")
    }

    @Test
    fun wholeWordsStepsDownUntilEachWordFits() {
        val wide = measuring("Sukkos", 300) { sizes, layout -> firstFitting(sizes, Fit.WHOLE_WORDS, layout) }
        val narrow = measuring("Sukkos", 50) { sizes, layout -> firstFitting(sizes, Fit.WHOLE_WORDS, layout) }
        assertEquals(20f, wide.value)
        assertTrue(narrow.value < 20f)
        assertFalse(measuring("Sukkos", 50) { _, layout -> breaksInsideAWord(layout(narrow)) })
    }

    @Test
    fun oneLineStepsDownToFitAndWrapsOnlyPastTheSmallestSize() {
        val headline = read { MaterialTheme.typography.headlineMedium }

        fun lines(width: Int) =
            nodesDrawn(
                content = { Box(Modifier.width(width.dp)) { OneLine("Rosh Chodesh", headline, Color.Unspecified) } },
                read = ::layoutsOf,
            ).single()
        val stepped = lines(120)
        assertEquals(1, stepped.lineCount, "on one line where a smaller size fits")
        // Auto-size keeps the style it was given, so the size it chose shows in the line's height.
        assertTrue(stepped.size.height < headline.lineHeight.value, "stepped down to a smaller size")
        val wrapped = lines(70)
        assertTrue(wrapped.lineCount > 1, "wrapped past the smallest size")
        assertFalse(breaksInsideAWord(wrapped), "wrapped at the space")
        val smallest = read { MaterialTheme.typography.sizesDownFrom(headline.fontSize).last() }
        val share = headline.lineHeight.value / headline.fontSize.value
        val pitch = wrapped.getLineBottom(1) - wrapped.getLineBottom(0)
        assertEquals(share * smallest.value, pitch, 1f, "line spacing follows the size it stepped down to")
    }
}
