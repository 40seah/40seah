package app.fortyseah.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.use
import app.fortyseah.ui.model.Action
import app.fortyseah.ui.text.typeName
import app.fortyseah.ui.theme.Fit
import app.fortyseah.ui.theme.FortySeahTheme
import app.fortyseah.ui.theme.breaksInsideAWord
import app.fortyseah.ui.theme.firstFitting
import app.fortyseah.ui.theme.sizesDownFrom
import app.fortyseah.ui.today.RoundButton
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Text that must fit its space steps down through the theme's own sizes, and never breaks inside a word. */
@OptIn(ExperimentalComposeUiApi::class)
class FitTextTest : ScreenshotTests() {
    /** Lays [text] out at each size [width] px wide, with the theme's sizes from [max] down, and hands back [check]. */
    private fun <T> measuring(
        text: String,
        width: Int,
        check: (sizes: List<TextUnit>, layout: (TextUnit) -> TextLayoutResult) -> T,
    ): T {
        var result: T? = null
        ImageComposeScene(400, 200, Density(1f)) {
            FortySeahTheme(false) {
                val measurer = rememberTextMeasurer()
                val style = MaterialTheme.typography.labelMedium
                val sizes = MaterialTheme.typography.sizesDownFrom(20.sp)
                result =
                    check(sizes) {
                        measurer.measure(text, style.copy(fontSize = it), constraints = Constraints(maxWidth = width))
                    }
            }
        }.use { it.render() }
        @Suppress("UNCHECKED_CAST")
        return result as T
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
        for ((tag, rtl) in listOf("en" to false, "he" to true, "yi" to true)) {
            Locale.setDefault(Locale.forLanguageTag(tag))
            for (scale in listOf(1f, 2f)) {
                render(
                    "round-button-small-$tag-x${scale.toInt()}",
                    width = 360,
                    height = 90,
                    rtl = rtl,
                    fontScale = scale,
                ) {
                    FortySeahTheme(false) {
                        Row {
                            for (action in listOf(Action.SIGHTING, Action.HEFSEK, Action.MIKVAH, Action.SHAILAH)) {
                                val label = typeName(action.type)
                                RoundButton(action, label, label, null, {}, diameter = 72.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}
