package app.fortyseah.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.fortyseah.ui.model.Action
import app.fortyseah.ui.parts.RoundButton
import app.fortyseah.ui.text.typeName
import app.fortyseah.ui.theme.Fit
import app.fortyseah.ui.theme.OneLine
import app.fortyseah.ui.theme.Sizes
import app.fortyseah.ui.theme.breaksInsideAWord
import app.fortyseah.ui.theme.firstFitting
import app.fortyseah.ui.theme.sizesDownFrom
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Text that must fit its space steps down through the theme's own sizes, and never breaks inside a word. */
class FitTextTest : ScreenshotTests() {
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
        assertTrue(measuring("Mikvah", 30) { _, layout -> breaksInsideAWord(layout(20.sp)) })
        assertFalse(measuring("Mikvah", 300) { _, layout -> breaksInsideAWord(layout(20.sp)) })
        assertFalse(measuring("Hefsek tahara", 70) { _, layout -> breaksInsideAWord(layout(12.sp)) })
    }

    @Test
    fun wholeWordsStepsDownUntilEachWordFits() {
        val wide = measuring("Mikvah", 300) { sizes, layout -> firstFitting(sizes, Fit.WHOLE_WORDS, layout) }
        val narrow = measuring("Mikvah", 50) { sizes, layout -> firstFitting(sizes, Fit.WHOLE_WORDS, layout) }
        assertEquals(20f, wide.value)
        assertTrue(narrow.value < 20f)
        assertFalse(measuring("Mikvah", 50) { _, layout -> breaksInsideAWord(layout(narrow)) })
    }

    /** The day card's small button with each action's label, in each language and at the largest font setting. */
    @Test
    fun smallRoundButtonLabels() {
        inEveryLanguage { suffix, rtl ->
            for (scale in listOf(1f, 2f)) {
                themed(
                    "round-button-small-$suffix-x${scale.toInt()}",
                    rtl,
                    width = 360,
                    height = 90,
                    fontScale = scale,
                ) {
                    Row {
                        for (action in Action.entries) {
                            val label = typeName(action.type)
                            RoundButton(action, label, null, {}, diameter = Sizes.SmallRoundButton)
                        }
                    }
                }
            }
        }
    }

    @Test
    fun oneLineStepsDownToFitAndWrapsOnlyPastTheSmallestSize() {
        val headline = composed { it(MaterialTheme.typography.headlineMedium) }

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
        val smallest = composed { it(MaterialTheme.typography.sizesDownFrom(headline.fontSize).last()) }
        val share = headline.lineHeight.value / headline.fontSize.value
        val pitch = wrapped.getLineBottom(1) - wrapped.getLineBottom(0)
        assertEquals(share * smallest.value, pitch, 1f, "line spacing follows the size it stepped down to")
    }
}
