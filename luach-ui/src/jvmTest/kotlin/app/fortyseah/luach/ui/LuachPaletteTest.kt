package app.fortyseah.luach.ui

import app.fortyseah.luach.ui.theme.CAUTION_CHIP
import app.fortyseah.luach.ui.theme.ON_CAUTION_CHIP
import app.fortyseah.luach.ui.theme.SKY
import app.fortyseah.luach.ui.theme.cautionTile
import app.fortyseah.luach.ui.theme.luachPalette
import app.fortyseah.screenkit.assertContrast
import app.fortyseah.screenkit.assertReads
import app.fortyseah.zmanim.Sky
import kotlin.test.Test
import kotlin.test.assertEquals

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
            // A zman that has passed, which is not told apart by its color alone.
            assertContrast("$name muted text on the page", palette.textMuted, palette.background, 4.5)
            val caution = cautionTile(dark)
            assertContrast("$name a tile's caution", caution.ink, caution.ground, 4.5)
        }

    @Test
    fun theBannersWordsReadOnEverySky() {
        SKY.forEach { (part, sky) ->
            // The words are over the whole of the card, so over both ends of its sky.
            listOf(sky.top, sky.foot).forEach { ground ->
                assertContrast("$part words", sky.ink, ground, 4.5)
                assertContrast("$part caution", sky.caution, ground, 4.5)
            }
            assertContrast("$part chip", sky.ink, sky.chip, 4.5)
        }
        assertContrast("the caution chip", ON_CAUTION_CHIP, CAUTION_CHIP, 4.5)
        assertEquals(Sky.entries.toSet(), SKY.keys)
    }
}
