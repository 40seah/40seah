package app.fortyseah.design

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsActions
import app.fortyseah.design.parts.LineField
import app.fortyseah.design.res.Res
import app.fortyseah.design.res.go_to_date
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.middleOf
import app.fortyseah.screenkit.string
import org.jetbrains.skia.Bitmap
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** A field while one types in it, its colors clear on a dark card; a text of design's stands in for its label. */
class FieldColorsTest : ScreenshotTests() {
    @Test
    fun aFieldInUseIsInTheAccentForTextAndNotTheDimOne() {
        val label = string(Res.string.go_to_date)
        val field = @Composable { LineField("", label) {} }
        val middle = middleOf(content = field) { SemanticsActions.SetText in it.config }
        lightAndDark("field-in-use", tap = middle, content = field, read = { palette, image ->
            assertTrue(image.has(palette.accentText), "the accent for text")
            assertFalse(image.has(palette.accent) && palette.accent != palette.accentText, "the dim accent")
        })
    }

    private fun Bitmap.has(color: Int): Boolean =
        (0 until height).any { y -> (0 until width).any { x -> getColor(x, y) and 0xFFFFFF == color } }
}
