package app.fortyseah.ui

import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.string
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.allStringResources
import app.fortyseah.ui.settings.textNamedOrNull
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

    /** A text is left out where its name is not found, so one with a wrong name would never be seen. */
    @Test
    fun everyMekorosTextIsOneThatAPageShows() {
        val words = setOf("by_minhag", "by_halacha", "what", "other", "yours", "as", "moot", "source")
        val minhagim = PresetId.bases.map { "minhag_${it.key}" }
        val halachos =
            SettingsCodec.rules.flatMap { rule ->
                val rulers = PresetId.bases.mapNotNull { Presets.table.ruledBy(rule, it)?.key }
                (rulers + "what" + "other").map { "${rule.key}_$it" }
            }
        val shown = (minhagim + halachos).mapNotNull { textNamedOrNull("mekoros_$it")?.key }
        assertEquals(emptySet(), shownIn("en").keys - shown.toSet() - words.map { "mekoros_$it" }.toSet())
    }
}
