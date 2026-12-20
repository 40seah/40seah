package app.fortyseah.ui

import androidx.compose.runtime.Composable
import app.fortyseah.ui.parts.ChipsBlock
import app.fortyseah.ui.parts.RowsCard
import app.fortyseah.ui.theme.Space
import kotlin.test.Test
import kotlin.test.assertTrue

/** Titled blocks of chips as a card's rows. */
class ChipsBlockTest {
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
}
