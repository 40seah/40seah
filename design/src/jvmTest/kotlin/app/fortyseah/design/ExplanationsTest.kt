package app.fortyseah.design

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.LinkAnnotation
import app.fortyseah.design.parts.BottomSheet
import app.fortyseah.design.parts.Explained
import app.fortyseah.design.parts.Explainer
import app.fortyseah.design.parts.LocalExplainer
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.TermPage
import app.fortyseah.design.parts.markedTerms
import app.fortyseah.design.parts.plainTerms
import app.fortyseah.screenkit.FRAME_NANOS
import app.fortyseah.screenkit.SETTLING_FRAMES
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.boundsOf
import app.fortyseah.screenkit.firstWord
import app.fortyseah.screenkit.nodesDrawn
import app.fortyseah.screenkit.placedNodes
import app.fortyseah.screenkit.pressBack
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.texts
import app.fortyseah.screenkit.textsDrawn
import app.fortyseah.screenkit.textsOf
import app.fortyseah.screenkit.whileComposed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Marked terms in the shared text pieces, with [duskGlossary]. */
class ExplanationsTest : ScreenshotTests() {
    /** The terms [node]'s texts underline, by key. */
    private fun linksOf(node: SemanticsNode): List<String> =
        node.config
            .getOrNull(SemanticsProperties.Text)
            .orEmpty()
            .flatMap { text ->
                text.getLinkAnnotations(0, text.length).map { (it.item as LinkAnnotation.Clickable).tag }
            }

    /** The terms [content] underlines, by key, as the texts it draws carry them. */
    private fun linksDrawn(content: @Composable () -> Unit): List<String> =
        nodesDrawn(content = { Explained(duskGlossary, {}, content) }, read = ::linksOf)

    @Test
    fun aMarkShowsOnlyItsWords() {
        assertEquals("Wait for dusk here", plainTerms("Wait for [dusk](dusk) here"))
        assertEquals(listOf("dusk", "night"), markedTerms("[Dusk](dusk) then [night](night)"))
        assertTrue(
            "Wait for dusk here" in textsDrawn { Explained(duskGlossary, {}) { Note("Wait for [dusk](dusk) here") } },
        )
    }

    @Test
    fun aTermIsUnderlinedOnlyWhereItFirstAppearsAndOnlyWhenKnown() {
        assertEquals(
            listOf("dusk"),
            linksDrawn {
                Column {
                    Note("[Dusk](dusk) and [night](night), then [dusk](dusk)")
                    Note("Again [dusk](dusk)")
                }
            },
        )
    }

    @Test
    fun tappingATermOpensItsPage() {
        var opened = 0
        val note = @Composable { Explained(duskGlossary, { opened++ }) { Note("[Dusk](dusk) comes before night") } }
        val word = boundsOf(content = note) { textsOf(it) == listOf("Dusk comes before night") }
        themed("explanation-open", tap = word.firstWord(), content = note)
        assertEquals(1, opened)
    }

    @Test
    fun aPageOfItsOwnUnderlinesATermAgain() {
        assertEquals(
            listOf("dusk", "dusk"),
            linksDrawn {
                Column {
                    Note("[Dusk](dusk) under")
                    TermPage { Note("[Dusk](dusk) over") }
                }
            },
        )
    }

    @Test
    fun whenTheTextThatUnderlinedATermLeavesTheNextOneUnderlinesIt() {
        var first by mutableStateOf(true)
        val notes =
            @Composable {
                Explained(duskGlossary, {}) {
                    Column {
                        if (first) Note("[Dusk](dusk) first")
                        Note("[Dusk](dusk) second")
                    }
                }
            }
        whileComposed(content = notes) { scene ->
            first = false
            scene.settle(0)
            assertEquals(
                listOf("Dusk second"),
                scene.placedNodes().filter { linksOf(it).isNotEmpty() }.flatMap(::textsOf),
            )
        }
    }

    @Test
    fun aTermInABottomCardOpensInItsPlaceAndBackComesBackToTheCard() {
        var opened = 0
        lateinit var inTheCard: Explainer
        val card =
            @Composable {
                Explained(duskGlossary, { opened++ }) {
                    BottomSheet({}) {
                        inTheCard = assertNotNull(LocalExplainer.current)
                        Note("[Dusk](dusk) soon")
                    }
                }
            }
        whileComposed(frames = SETTLING_FRAMES, content = card) { scene ->
            inTheCard.open(assertNotNull(duskGlossary.page("dusk")))
            val time = scene.settle(SETTLING_FRAMES * FRAME_NANOS)
            assertTrue(
                "After sunset, before night. Dusk is short." in scene.texts(),
                "the page shows: ${scene.texts()}",
            )
            assertTrue("Dusk soon" !in scene.texts(), "the page shows in place of the card's content, not over it")
            assertEquals(1, opened, "the app is told the page opened")
            scene.pressBack(time)
            assertTrue("Dusk soon" in scene.texts(), "Back comes back to the card: ${scene.texts()}")
        }
    }
}
