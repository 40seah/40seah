package app.fortyseah.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import app.fortyseah.design.res.Res
import app.fortyseah.design.res.back
import app.fortyseah.ui.parts.BottomSheet
import app.fortyseah.ui.parts.ExplainPage
import app.fortyseah.ui.parts.Explained
import app.fortyseah.ui.parts.Explainer
import app.fortyseah.ui.parts.Explanation
import app.fortyseah.ui.parts.Glossary
import app.fortyseah.ui.parts.LocalExplainer
import app.fortyseah.ui.parts.Note
import app.fortyseah.ui.parts.TermPage
import app.fortyseah.ui.parts.markedTerms
import app.fortyseah.ui.parts.plainTerms
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Marked terms in the shared text pieces, with a synthetic glossary of one term. */
class ExplanationsTest : ScreenshotTests() {
    private val glossary =
        Glossary { key ->
            ExplainPage(key) { Explanation("Dusk", "After sunset, before [night](night). [Dusk](dusk) is short.") }
                .takeIf { key == "dusk" }
        }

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
        nodesDrawn(content = { Explained(glossary, {}, content) }, read = ::linksOf)

    @Test
    fun aMarkShowsOnlyItsWords() {
        assertEquals("Wait for dusk here", plainTerms("Wait for [dusk](dusk) here"))
        assertEquals(listOf("dusk", "night"), markedTerms("[Dusk](dusk) then [night](night)"))
        assertTrue(
            "Wait for dusk here" in textsDrawn { Explained(glossary, {}) { Note("Wait for [dusk](dusk) here") } },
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
        val note = @Composable { Explained(glossary, { opened++ }) { Note("[Dusk](dusk) comes before night") } }
        val word =
            nodesDrawn(content = note) { node ->
                listOfNotNull(node.boundsInRoot.takeIf { textsOf(node) == listOf("Dusk comes before night") })
            }.single()
        themed("explanation-open", tap = DpOffset((word.left + 8).dp, word.center.y.dp), content = note)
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
        val phone = TestWindow.PHONE
        val notes =
            @Composable {
                Explained(glossary, {}) {
                    Column {
                        if (first) Note("[Dusk](dusk) first")
                        Note("[Dusk](dusk) second")
                    }
                }
            }
        whileComposed(phone.width, phone.height, content = notes) { scene ->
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
        val phone = TestWindow.PHONE
        val card =
            @Composable {
                Explained(glossary, { opened++ }) {
                    BottomSheet({}) {
                        inTheCard = assertNotNull(LocalExplainer.current)
                        Note("[Dusk](dusk) soon")
                    }
                }
            }
        whileComposed(phone.width, phone.height, frames = SETTLING_FRAMES, content = card) { scene ->
            val texts = { scene.placedNodes().flatMap(::textsOf) }
            inTheCard.open(assertNotNull(glossary.page("dusk")))
            val time = scene.settle(SETTLING_FRAMES * FRAME_NANOS)
            assertTrue("After sunset, before night. Dusk is short." in texts(), "the page shows: ${texts()}")
            assertTrue("Dusk soon" !in texts(), "the page shows in place of the card's content, not over it")
            assertEquals(1, opened, "the app is told the page opened")
            val back = scene.placedNodes().single { descriptionsOf(it) == listOf(string(Res.string.back)) }
            assertNotNull(back.config[SemanticsActions.OnClick].action).invoke()
            scene.settle(time)
            assertTrue("Dusk soon" in texts(), "Back comes back to the card: ${texts()}")
        }
    }
}
