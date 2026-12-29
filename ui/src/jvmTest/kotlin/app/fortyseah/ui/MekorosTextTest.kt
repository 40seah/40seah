package app.fortyseah.ui

import app.fortyseah.engine.rules.PresetId
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.string
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.allStringResources
import app.fortyseah.ui.settings.textNamed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** The texts of Mekoros, written in English and Hebrew, and shown in Hebrew to one whose app is in Yiddish. */
class MekorosTextTest : ScreenshotTests() {
    /** Every text of Mekoros by its key, as the app shows it in [language]. */
    private fun shownIn(language: String): Map<String, String> {
        val shown = mutableMapOf<String, String>()
        inLanguage(language) { _, _ ->
            Res.allStringResources.filterKeys { it.startsWith("mekoros_") }.mapValuesTo(shown) { string(it.value) }
        }
        return shown
    }

    @Test
    fun yiddishShowsTheHebrewOfEveryMekorosText() {
        val hebrew = shownIn("he")
        assertTrue(hebrew.isNotEmpty())
        assertEquals(hebrew, shownIn("yi"))
        val english = shownIn("en")
        hebrew.forEach { (key, text) -> assertNotEquals(english[key], text, key) }
    }

    @Test
    fun everyMinhagSaysWhomItFollows() =
        PresetId.bases.forEach { assertTrue(string(textNamed("mekoros_minhag_${it.key}")).isNotBlank(), it.key) }
}
