package app.fortyseah.luach.ui

import app.fortyseah.luach.ui.text.ENGLISH_ZMAN_NAMES
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ui.model.title
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class ZmanNamesTest {
    @Test
    fun everyZmanHasAnEnglishNameOfThisAppsOwn() =
        assertEquals(
            (LuachZman.entries.map { it.title } + Zman.entries.map { it.title }).toSet(),
            ENGLISH_ZMAN_NAMES.keys,
        )

    /** Its code and texts ask `zmanName` for a name; written again, two places could differ. */
    @Test
    fun aNameIsWrittenOnlyInItsList() {
        val again =
            File("src/commonMain").walkTopDown().filter { it.isFile && it.name != "LuachTexts.kt" }.flatMap { file ->
                val text = file.readText()
                // "Chatzos halaylah" is in a sentence of the far north, which no list of names can fill.
                ENGLISH_ZMAN_NAMES.values.filter { "\"$it\"" in text || ">$it<" in text }.map { "${file.name}: $it" }
            }
        assertEquals(emptyList(), again.toList())
    }
}
