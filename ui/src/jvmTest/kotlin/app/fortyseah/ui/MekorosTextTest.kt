package app.fortyseah.ui

import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.Rule
import app.fortyseah.engine.rules.RuleGroup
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
    /** The topics whose texts are written; each stays whole. */
    private val written =
        setOf(
            RuleGroup.HEFSEK,
            RuleGroup.MIKVAH_NIGHT,
            RuleGroup.ONAH,
            RuleGroup.ONAH_BEINONIS,
            RuleGroup.OR_ZARUA,
        )

    /** The minhagim whose sources a page of [rule] opens. */
    private fun rulers(rule: Rule): Set<String> =
        PresetId.bases.mapNotNull { Presets.table.ruledBy(rule, it)?.key }.toSet()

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
                (rulers(rule) + "what" + "other").map { "${rule.key}_$it" }
            }
        val shown = (minhagim + halachos).mapNotNull { textNamedOrNull("mekoros_$it")?.key }
        assertEquals(emptySet(), shownIn("en").keys - shown.toSet() - words.map { "mekoros_$it" }.toSet())
    }

    /** What it means, and a source for each minhag whose ruling stands. */
    @Test
    fun aWrittenTopicHasEveryText() {
        val missing =
            SettingsCodec.rules.filter { it.group in written }.flatMap { rule ->
                (rulers(rule) + "what").map { "mekoros_${rule.key}_$it" }.filter { textNamedOrNull(it) == null }
            }
        assertEquals(emptyList(), missing)
    }

    /** The table of presets shortens a sefer's name and gives its number in Otzar; a text does neither. */
    @Test
    fun noTextHasTheTablesShorthand() {
        val shorthand = Regex("""\b(BB|SSH|SAH|TK|KDT|DT|DTH|TH|AM|ROY|RME|NG|SA|OH)\b|\[\d""")
        listOf("en", "he").forEach { language ->
            assertEquals(emptyMap(), shownIn(language).filterValues { shorthand.containsMatchIn(it) }, language)
        }
    }

    @Test
    fun bothLanguagesCiteAsManyPagesAndQuoteTheSameWords() {
        val hebrew = shownIn("he")
        shownIn("en").forEach { (key, english) ->
            val inHebrew = hebrew.getValue(key)
            assertEquals(Regex("""\bpp?\. """).findAll(english).count(), Regex("עמ׳ ").findAll(inHebrew).count(), key)
            assertEquals(quotes(english, '“', '”'), quotes(inHebrew, '”', '“'), key)
        }
    }

    /** Hebrew, then a colon or the like, then Hebrew or a number is drawn as one Hebrew line, the second part first. */
    @Test
    fun anEnglishTextKeepsAPageBeforeItsQuote() {
        val turned = Regex("""[א-ת׳״][*”]?[,:;.][^\p{L}\d\n\u200E]*[א-ת\d]""")
        val ownWords = shownIn("en").mapValues { (_, text) -> text.replace(Regex("“[^”]*”"), "“א”") }
        assertEquals(emptyMap(), ownWords.filterValues { turned.containsMatchIn(it) })
    }

    /** What [text] quotes, each between [open] and [close]. */
    private fun quotes(
        text: String,
        open: Char,
        close: Char,
    ): List<String> = Regex("$open([^$close]*)$close").findAll(text).map { it.groupValues[1] }.toList()
}
