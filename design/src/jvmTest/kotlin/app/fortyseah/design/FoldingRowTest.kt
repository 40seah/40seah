package app.fortyseah.design

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsActions
import app.fortyseah.design.parts.BottomSheet
import app.fortyseah.design.parts.Explained
import app.fortyseah.design.parts.FoldedRows
import app.fortyseah.design.parts.FoldingRow
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.parts.Section
import app.fortyseah.screenkit.FRAME_NANOS
import app.fortyseah.screenkit.SETTLING_FRAMES
import app.fortyseah.screenkit.firstWord
import app.fortyseah.screenkit.nodeShowing
import app.fortyseah.screenkit.nodesThatCan
import app.fortyseah.screenkit.perform
import app.fortyseah.screenkit.pressBack
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.tapAt
import app.fortyseah.screenkit.tapText
import app.fortyseah.screenkit.texts
import app.fortyseah.screenkit.whileComposed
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
            val time = scene.tapText("Why", 0)
            assertTrue("Dusk comes first" in scene.texts(), "open, the text shows: ${scene.texts()}")
            assertEquals(1, scene.nodesThatCan(SemanticsActions.Collapse).size, "open, it can be collapsed")
            scene.tapText("Why", time)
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

    @Test
    fun foldedRowsOpenUnderTheirOwnRowInTheSameCard() =
        whileComposed(
            content = { Section(null) { FoldedRows("Two have passed", "Show", "Hide") { ListRow("Dawn") } } },
        ) { scene ->
            assertTrue("Dawn" !in scene.texts(), "folded: ${scene.texts()}")
            scene.nodesThatCan(SemanticsActions.Expand).single().perform(SemanticsActions.Expand)
            val time = scene.settle(0)
            assertEquals(listOf("Two have passed", "Hide", "Dawn"), scene.texts())
            scene.tapText("Two have passed", time)
            assertTrue("Dawn" !in scene.texts(), "folded again: ${scene.texts()}")
        }
}
