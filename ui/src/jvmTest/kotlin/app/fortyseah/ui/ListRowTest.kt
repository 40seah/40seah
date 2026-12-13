package app.fortyseah.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.width
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.use
import app.fortyseah.ui.parts.ListRow
import app.fortyseah.ui.theme.FortySeahTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A row's value sits beside its title when both fit on one line, and under it otherwise, so no word breaks. */
@OptIn(ExperimentalComposeUiApi::class)
class ListRowTest {
    /**
     * The size in px of a row in a scene [width] px wide at [fontScale], with or without [value]; [natural] asks the
     * row for its own width. The text is large, so a row is taller than its least height and a second line shows.
     */
    private fun size(
        width: Int,
        value: String?,
        natural: Boolean = false,
        fontScale: Float = 2f,
    ): IntSize {
        var size = IntSize.Zero
        ImageComposeScene(width, 1000, Density(1f, fontScale)) {
            FortySeahTheme(false) {
                Column(if (natural) Modifier.width(IntrinsicSize.Max) else Modifier) {
                    ListRow("Language", Modifier.onSizeChanged { size = it }, value = value, onClick = {})
                }
            }
        }.use { it.render() }
        return size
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
    fun aRowAskedForItsOwnWidthIsAsWideAsTitleAndValue() {
        val titleOnly = size(800, null, natural = true).width
        val both = size(800, "The phone's language", natural = true).width
        assertTrue(titleOnly in 1 until both && both < 800, "$titleOnly, then $both, in 800")
    }
}
