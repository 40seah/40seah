package app.fortyseah.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.width
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.fortyseah.ui.parts.ListRow
import app.fortyseah.ui.theme.FortySeahTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A row's value sits beside its title when both fit on one line, and under it otherwise, so no word breaks. */
@OptIn(ExperimentalComposeUiApi::class)
class ListRowTest {
    /** The height in px of a row [width] px wide at [fontScale], with or without [value]. */
    private fun height(
        width: Int,
        fontScale: Float,
        value: String?,
    ): Int {
        var height = 0
        ImageComposeScene(width, 1000, Density(1f, fontScale)) {
            FortySeahTheme(false) {
                ListRow("Language", Modifier.onSizeChanged { height = it.height }, value = value, onClick = {})
            }
        }.use { it.render() }
        return height
    }

    @Test
    fun aValueThatFitsSitsBesideTheTitle() {
        assertEquals(height(400, 1f, null), height(400, 1f, "The phone's language"))
    }

    @Test
    fun aValueThatWouldSqueezeTheTitleGoesUnderIt() {
        assertTrue(height(300, 1.5f, "The phone's language") > height(300, 1.5f, null))
    }

    @Test
    fun aRowCanBeAskedItsNaturalWidth() {
        ImageComposeScene(400, 400, Density(1f)) {
            FortySeahTheme(false) {
                Column(Modifier.width(IntrinsicSize.Max)) { ListRow("Title", value = "Value") }
            }
        }.use { it.render() }
    }
}
