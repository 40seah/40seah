package app.fortyseah.luach.ui

import app.fortyseah.luach.ui.theme.CAUTION_CHIP
import app.fortyseah.luach.ui.theme.ON_CAUTION_CHIP
import app.fortyseah.luach.ui.theme.SKY
import app.fortyseah.luach.ui.theme.luachPalette
import app.fortyseah.screenkit.assertContrast
import app.fortyseah.screenkit.assertReads
import app.fortyseah.zmanim.Sky
import java.io.File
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
        }

    @Test
    fun theBannersWordsReadOnEverySky() {
        SKY.forEach { (part, sky) ->
            // The words are over the whole of the card, so over both ends of its sky.
            listOf(sky.top, sky.foot).forEach { ground ->
                assertContrast("$part words", sky.ink, ground, 4.5)
                assertContrast("$part passed", sky.muted, ground, 4.5)
                assertContrast("$part caution", sky.caution, ground, 4.5)
            }
            assertContrast("$part chip", sky.ink, sky.chip, 4.5)
        }
        assertContrast("the caution chip", ON_CAUTION_CHIP, CAUTION_CHIP, 4.5)
        assertEquals(Sky.entries.toSet(), SKY.keys)
    }

    /** Android's own files of them: the phone turns a widget and an opening window dark without telling the app. */
    @Test
    fun theColorsThatThePhoneReadsAreThePalettes() =
        mapOf("values" to false, "values-night" to true).forEach { (folder, dark) ->
            val file = File("../zmanimApp/src/main/res/$folder/colors.xml").readText()
            val colors = COLOR.findAll(file).associate { it.groupValues[1] to it.groupValues[2] }
            val expected =
                luachPalette(dark).run {
                    mapOf(
                        "window_background" to background,
                        "widget_card" to surface,
                        "widget_text" to text,
                        "widget_muted" to textMuted,
                        "widget_next_row" to picture,
                        "widget_accent" to accent,
                        "widget_on_accent" to onAccent,
                        "widget_caution" to caution,
                        "widget_on_caution" to onCaution,
                    )
                }
            // The app icon's own.
            assertEquals(expected.mapValues { (_, color) -> "FF%06X".format(color) }, colors - "notification", folder)
        }

    private companion object {
        val COLOR = Regex("""<color name="(\w+)">#(\w+)</color>""")
    }
}
