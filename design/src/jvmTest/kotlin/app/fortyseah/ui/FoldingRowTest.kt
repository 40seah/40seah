package app.fortyseah.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsActions
import app.fortyseah.ui.parts.BottomSheet
import app.fortyseah.ui.parts.Explained
import app.fortyseah.ui.parts.FoldingRow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A folding row opens more text in place under it and folds it again, with [duskGlossary]. */
class FoldingRowTest {
    private var opened = 0
    private val folding = @Composable { FoldingRow("Night", "6 PM to 6 AM", "Why", "[Dusk](dusk) comes first") }
    private val row = @Composable { Explained(duskGlossary, { opened++ }) { Column { folding() } } }

    /** Opens the row as a screen reader would at [time], then taps the term its text starts with; hands back the time. */
    private fun ImageComposeScene.openAndTapTheTerm(time: Long): Long {
        nodesThatCan(SemanticsActions.Expand).single().perform(SemanticsActions.Expand)
        val shown = settle(time)
        return settle(tapAt(nodeShowing("Dusk comes first").boundsInRoot.firstWord(), shown))
    }

    @Test
    fun tappingWhyOpensTheTextInPlaceAndTappingAgainFoldsIt() =
        whileComposed(content = row) { scene ->
            assertTrue("Dusk comes first" !in scene.texts(), "folded, only the row shows: ${scene.texts()}")
            assertEquals(1, scene.nodesThatCan(SemanticsActions.Expand).size, "folded, it can be expanded")
            val time = scene.settle(scene.tapOn(scene.nodeShowing("Why"), 0))
            assertTrue("Dusk comes first" in scene.texts(), "open, the text shows: ${scene.texts()}")
            assertEquals(1, scene.nodesThatCan(SemanticsActions.Collapse).size, "open, it can be collapsed")
            scene.settle(scene.tapOn(scene.nodeShowing("Why"), time))
            assertTrue("Dusk comes first" !in scene.texts(), "folded again: ${scene.texts()}")
        }

    @Test
    fun aTermInTheOpenTextOpensItsPageAndLeavesTheRowOpen() =
        whileComposed(content = row) { scene ->
            scene.openAndTapTheTerm(0)
            assertEquals(1, opened, "the term opens its page")
            assertTrue("Dusk comes first" in scene.texts(), "the row stays open: ${scene.texts()}")
        }

    @Test
    fun inABottomCardTheRowIsStillOpenAfterBackFromATermPage() =
        whileComposed(
            frames = SETTLING_FRAMES,
            content = { Explained(duskGlossary, {}) { BottomSheet({}) { folding() } } },
        ) { scene ->
            val time = scene.openAndTapTheTerm(SETTLING_FRAMES * FRAME_NANOS)
            assertTrue("Dusk comes first" !in scene.texts(), "the page shows in place of the card: ${scene.texts()}")
            scene.pressBack(time)
            assertTrue("Dusk comes first" in scene.texts(), "Back comes back to the row, open: ${scene.texts()}")
        }

    @Test
    fun aRowWithNothingMoreHasNothingToOpen() =
        whileComposed(content = { FoldingRow("Night", "6 PM to 6 AM", "Why", "") }) { scene ->
            assertTrue("Why" !in scene.texts(), "no word to tap: ${scene.texts()}")
            assertTrue(scene.nodesThatCan(SemanticsActions.Expand).isEmpty(), "nothing to expand")
        }
}
