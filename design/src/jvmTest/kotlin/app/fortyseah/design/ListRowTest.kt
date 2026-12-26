package app.fortyseah.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.theme.breaksInsideAWord
import app.fortyseah.screenkit.LARGEST_FONT
import app.fortyseah.screenkit.composed
import app.fortyseah.screenkit.layoutsOf
import app.fortyseah.screenkit.nodesDrawn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
        fontScale: Float = LARGEST_FONT,
    ): IntSize =
        composed(width, 1000, Density(1f, fontScale)) { keep ->
            Column(if (natural) Modifier.width(IntrinsicSize.Max) else Modifier) {
                ListRow("Language", Modifier.onSizeChanged(keep), value = value, onClick = {})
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
}
