package app.fortyseah.luach.ui

import app.fortyseah.luach.ui.theme.luachPalette
import app.fortyseah.screenkit.assertContrast
import app.fortyseah.screenkit.assertReads
import kotlin.test.Test

class LuachPaletteTest {
    @Test
    fun everyPairOfColorsReads() =
        listOf(false, true).forEach { dark ->
            val name = if (dark) "dark" else "light"
            val palette = luachPalette(dark)
            assertReads(name, palette)
            // The next zman's row, whose time and pill are text on the tint.
            assertContrast("$name accent on the next zman", palette.accentText, palette.picture, 4.5)
            assertContrast("$name muted text on the next zman", palette.textMuted, palette.picture, 4.5)
        }
}
