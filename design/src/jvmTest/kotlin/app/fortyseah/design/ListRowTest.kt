package app.fortyseah.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.fortyseah.design.model.Palette
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.theme.breaksInsideAWord
import app.fortyseah.design.theme.color
import app.fortyseah.screenkit.FRAME_NANOS
import app.fortyseah.screenkit.LARGEST_FONT
import app.fortyseah.screenkit.boundsOf
import app.fortyseah.screenkit.composed
import app.fortyseah.screenkit.layoutsOf
import app.fortyseah.screenkit.nodeShowing
import app.fortyseah.screenkit.nodesDrawn
import app.fortyseah.screenkit.textsOf
import app.fortyseah.screenkit.usePixels
import app.fortyseah.screenkit.whileComposed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** A row's value sits beside its title when both fit on one line, and under it otherwise, so no word breaks. */
class ListRowTest {
    /**
     * The size in px of a row in a scene [width] px wide at [fontScale], with or without [value]; [natural] asks the
     * row for its own width. The text is large, so a row is taller than its least height and a second line shows.
     */
    private fun size(
        width: Int,
        value: String?,
        natural: Boolean = false,
        detail: String? = null,
        fontScale: Float = LARGEST_FONT,
    ): IntSize =
        composed(width, 1000, Density(1f, fontScale)) { keep ->
            Column(if (natural) Modifier.width(IntrinsicSize.Max) else Modifier) {
                ListRow("Language", Modifier.onSizeChanged(keep), value = value, detail = detail, onClick = {})
            }
        }

    @Test
    fun aValueThatFitsSitsBesideTheTitle() {
        assertEquals(size(800, null).height, size(800, "The phone's language").height)
    }

    @Test
    fun aValueThatWouldSqueezeTheTitleGoesUnderIt() {
        val beside = size(800, "The phone's language").height
        val under = size(300, "The phone's language").height
        assertTrue(under > beside, "$under should hold the value on a line under the title, taller than $beside")
    }

    @Test
    fun aLongDetailWrapsAndLeavesTheValueBesideTheTitle() {
        val detail = "The language of the texts, the dates and the reminders, whatever the phone's own is"
        assertEquals(size(800, null, detail = detail).height, size(800, "English", detail = detail).height)
    }

    @Test
    fun aScreenReaderHearsThatAValuePassed() {
        fun said(isOver: Boolean) =
            nodesDrawn(content = { ListRow("Shema", value = "9:02", isOver = isOver) }) {
                listOfNotNull(it.config.getOrNull(SemanticsProperties.StateDescription))
            }
        assertEquals(listOf("Passed"), said(isOver = true))
        assertEquals(emptyList(), said(isOver = false))
    }

    @Test
    fun aTitleThatFitsAloneIsNotWrappedToMakeRoomForTheValue() {
        val title =
            nodesDrawn(
                content = {
                    Box(
                        Modifier.width(320.dp),
                    ) { ListRow("Earliest time to sanctify the moon", value = "Off") }
                },
                read = ::layoutsOf,
            ).first()
        assertEquals(1, title.lineCount)
    }

    @Test
    fun aTitleTooWideForItsRowKeepsItsWordWhole() {
        val title =
            nodesDrawn(
                fontScale = LARGEST_FONT,
                content = { Box(Modifier.width(240.dp)) { ListRow("Notifications") } },
                read = ::layoutsOf,
            ).single()
        assertFalse(breaksInsideAWord(title))
    }

    @Test
    fun aRowAskedForItsOwnWidthIsAsWideAsTitleAndValue() {
        val titleOnly = size(800, null, natural = true).width
        val both = size(800, "The phone's language", natural = true).width
        assertTrue(titleOnly in 1 until both && both < 800, "$titleOnly, then $both, in 800")
    }

    @Test
    fun aMarkIsUnderTheValueAndOnlyItsRowIsTinted() =
        whileComposed(
            content = {
                Column {
                    ListRow("Sunset", value = "4:29 PM", strong = true, mark = "in 52 min")
                    ListRow("Nightfall", value = "5:13 PM")
                }
            },
        ) { scene ->
            val bounds = { text: String -> scene.nodeShowing(text).boundsInRoot }
            assertTrue(bounds("in 52 min").top >= bounds("4:29 PM").bottom)
            val tint = color(Palette.of(dark = false).picture)
            scene.render(FRAME_NANOS).usePixels { pixels ->
                val edge = { text: String -> Color(pixels.getColor(1, bounds(text).center.y.toInt())) }
                assertEquals(tint, edge("Sunset"))
                assertNotEquals(tint, edge("Nightfall"))
            }
        }

    @Test
    fun aMarkLinesUpWithItsValueOnTheSideTheyAreOn() {
        val row = @Composable { ListRow("Sof zman Krias Shema", value = "9:31 AM", mark = "in 5 hours 19 minutes") }

        /** How far apart the left edges of the two are, and their right ones, in a row [width] wide. */
        fun apart(
            width: Int,
            rtl: Boolean,
        ): Pair<Float, Float> {
            val content = @Composable { Box(Modifier.width(width.dp)) { row() } }
            val (value, mark) =
                listOf("9:31 AM", "in 5 hours 19 minutes").map { text ->
                    boundsOf(rtl, content) { text in textsOf(it) }
                }
            return value.left - mark.left to mark.right - value.right
        }
        // The mark has a margin inside it, which the text is told from by its own bounds.
        for (rtl in listOf(false, true)) {
            val (besideLeft, besideRight) = apart(400, rtl)
            val (underLeft, underRight) = apart(260, rtl)
            assertTrue(if (rtl) besideLeft < besideRight else besideRight < besideLeft, "beside, $rtl")
            assertTrue(if (rtl) underRight < underLeft else underLeft < underRight, "under, $rtl")
        }
    }
}
