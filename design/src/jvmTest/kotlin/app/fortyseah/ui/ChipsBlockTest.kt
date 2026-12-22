package app.fortyseah.ui

import androidx.compose.runtime.Composable
import app.fortyseah.ui.parts.Chip
import app.fortyseah.ui.parts.ChipsBlock
import app.fortyseah.ui.parts.RowsCard
import app.fortyseah.ui.theme.Space
import org.jetbrains.skia.Bitmap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Titled blocks of chips as a card's rows. */
class ChipsBlockTest : ScreenshotTests() {
    @Test
    fun aTitleKeepsARowsGapFromTheCardsEdgeAndTheHairlineAbove() {
        val card = @Composable {
            RowsCard {
                ChipsBlock("Day 2", choices = false) {}
                ChipsBlock("Day 1", choices = false) {}
            }
        }
        val first = boundsOf(content = card) { textsOf(it) == listOf("Day 2") }
        val second = boundsOf(content = card) { textsOf(it) == listOf("Day 1") }
        assertTrue(first.top >= Space.Small.value, "the first title is ${first.top} px from the card's top")
        // A block's own padding under the first, the hairline, and the second title's gap above it.
        assertTrue(second.top - first.bottom > 2 * Space.Small.value, "the second title is clear of the hairline")
    }

    @Test
    fun aChipOfManyLinesKeepsEveryLineInsideItsShape() {
        val text = List(40) { "word" }.joinToString(" ")
        val chip = @Composable { Chip(text, {}, filled = true) }
        val lines = boundsOf(content = chip) { textsOf(it) == listOf(text) }
        val image = Bitmap.makeFromImage(themed("chip-many-lines", content = chip))
        val corners = with(lines.deflate(1f)) { listOf(topLeft, topRight, bottomLeft, bottomRight) }
        val outside = corners.filter { image.getColor((it.x * SCALE).toInt(), (it.y * SCALE).toInt()) ushr 24 < OPAQUE }
        assertEquals(emptyList(), outside, "the text's corners outside the chip")
    }

    private companion object {
        /** The alpha of a pixel the chip's fill or its text covers. */
        const val OPAQUE = 255
    }
}
