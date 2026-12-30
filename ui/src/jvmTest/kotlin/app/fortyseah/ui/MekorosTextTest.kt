package app.fortyseah.ui

import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.Rule
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.string
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.allStringResources
import app.fortyseah.ui.settings.mekorosText
import app.fortyseah.ui.settings.shortRuleTitle
import app.fortyseah.ui.settings.textNamed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** The texts of Mekoros, written in English and Hebrew, and shown in Hebrew to one whose app is in Yiddish. */
class MekorosTextTest : ScreenshotTests() {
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
                (rulers(rule) + "what" + "other").mapNotNull { mekorosText(rule.key, it)?.key }
            }
        val shown = minhagim.map { textNamed("mekoros_$it").key } + halachos
        assertEquals(emptySet(), shownIn("en").keys - shown.toSet() - words.map { "mekoros_$it" }.toSet())
    }

    /** What it means, and a source for each minhag whose ruling stands. */
    @Test
    fun everyHalachaHasEveryText() {
        val missing =
            SettingsCodec.rules.flatMap { rule ->
                (rulers(rule) + "what").filter { mekorosText(rule.key, it) == null }.map { "${rule.key} $it" }
            }
        assertEquals(emptyList(), missing)
    }

    /** The table of presets shortens a sefer's name and gives its number in Otzar; a text does neither. */
    @Test
    fun noTextHasTheTablesShorthand() {
        val shorthand = Regex("""\b(BB|SSH|SAH|TK|KDT|DT|DTH|KDH|TH|THK|YT|AM|ROY|RME|NG|SA|KSA|BY|PT|OH)\b|\[\d""")
        listOf("en", "he").forEach { language ->
            assertEquals(emptyMap(), shownIn(language).filterValues { shorthand.containsMatchIn(it) }, language)
        }
    }

    @Test
    fun bothLanguagesCiteTheSamePagesAndQuoteTheSameWords() {
        val hebrew = shownIn("he")
        shownIn("en").forEach { (key, english) ->
            val inHebrew = hebrew.getValue(key)
            assertEquals(pages(english), pages(inHebrew), key)
            assertEquals(quotes(english), quotes(inHebrew), key)
        }
    }

    /** A name of a page that the list does not have sends her nowhere. */
    @Test
    fun aHalachaNamesAnotherAsTheListDoes() =
        listOf("en", "he").forEach { language ->
            val names =
                shownIn(language).mapValues { (_, text) ->
                    POINTER.findAll(text).map { it.groupValues[1] }.toSet()
                }
            inLanguage(language) { _, _ ->
                val listed = SettingsCodec.rules.map { string(shortRuleTitle(it.key)) }.toSet()
                assertEquals(
                    emptyMap(),
                    names.mapValues { it.value - listed }.filterValues { it.isNotEmpty() },
                    language,
                )
            }
        }

    /** Hebrew, then a colon or the like, then Hebrew or a number is drawn as one Hebrew line, the second part first. */
    @Test
    fun anEnglishTextKeepsAPageBeforeItsQuote() {
        val turned = Regex("""[א-ת׳״][*”]?[,:;.][^\p{L}\d\n\u200E]*[א-ת\d]""")
        val ownWords = shownIn("en").mapValues { (_, text) -> text.replace(Regex("“[^”]*”"), "“א”") }
        assertEquals(emptyMap(), ownWords.filterValues { turned.containsMatchIn(it) })
    }

    /** The pages [text] cites, in order, each with the last of its range. */
    private fun pages(text: String): List<List<String>> =
        Regex("""(?:\bpp?\.|עמ׳) ([\dא-ת]+)(?: (?:to|עד) ([\dא-ת]+))?""")
            .findAll(text)
            .map {
                it.destructured.toList()
            }.toList()

    private fun quotes(text: String): List<String> =
        Regex("“[^”]*”").findAll(text.replace(POINTER, "")).map { it.value }.toList()

    private companion object {
        /** Where a text names another halacha, by its short name. */
        val POINTER = Regex("(?:see|ראו) “([^”]*)”")
    }
}
