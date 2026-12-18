package app.fortyseah.ui

import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.JewishCalendar.Parsha
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Every text exists in English, Hebrew and Yiddish, in one module, in ADR 0066's words; the parshiyos in order. */
class StringsTest {
    /** Every resource file of [language] in every module with text, strings.xml and any others beside it. */
    private fun files(language: String): List<File> =
        SourceScan.screenModules.flatMap { module ->
            File(module, "src/commonMain/composeResources/$language")
                .listFiles { f -> f.extension == "xml" }!!
                .sortedBy { it.name }
        }

    /** All of [language]'s text, every file joined. */
    private fun text(language: String): String = files(language).joinToString("\n") { it.readText() }

    /** Each file's path without its language folder, the same in every language. */
    private fun names(language: String): List<String> =
        files(language).map { SourceScan.path(it).replace("/$language/", "/") }

    private fun keys(language: String): List<String> =
        Regex("""<(?:string|plurals|string-array) name="([^"]+)"""")
            .findAll(text(language))
            .map { it.groupValues[1] }
            .toList()

    @Test
    fun theSameFilesInEveryLanguage() {
        val english = names(ENGLISH)
        TRANSLATIONS.forEach { assertEquals(english, names(it), it) }
    }

    @Test
    fun theSameKeysInEveryLanguage() {
        val english = keys(ENGLISH).toSet()
        TRANSLATIONS.forEach { assertEquals(english, keys(it).toSet(), it) }
    }

    @Test
    fun noTextIsWrittenInTwoModules() {
        val twice = keys(ENGLISH).repeated()
        assertTrue(twice.isEmpty(), "Keep each text in one module, the lowest that shows it: $twice")
    }

    @Test
    fun noTextKeepsAWordAdr0066Replaced() {
        mapOf(
            ENGLISH to listOf("seven days", "Separated", "Predictions paused", "put off"),
            HEBREW to listOf("שבעת הימים", "נידה"),
            YIDDISH to listOf("טבילה נאכט", "טבילה־נאכט", "העברעיש", "יידיש", "אפגעלייגט", "געזען", "אריבער"),
        ).forEach { (language, words) ->
            val text = text(language)
            words.forEach { assertTrue(it !in text, "$language still says \"$it\" (ADR 0066)") }
        }
    }

    private fun parshiyos(language: String): List<String> =
        Regex("""<string-array name="parshiyos">([\s\S]*?)</string-array>""")
            .find(text(language))!!
            .groupValues[1]
            .let { Regex("<item>(.*?)</item>").findAll(it).map { m -> m.groupValues[1] }.toList() }

    @Test
    fun theParshiyosFollowTheLibrarysOrder() {
        // parshaName indexes them by the library's enum, which starts with NONE and ends with the special parshiyos.
        (TRANSLATIONS + ENGLISH).forEach {
            assertEquals(Parsha.NITZAVIM_VAYEILECH.ordinal, parshiyos(it).size, it)
        }
        val english = parshiyos(ENGLISH)
        assertEquals("Bereishis", english[Parsha.BERESHIS.ordinal - 1])
        assertEquals("Vayigash", english[Parsha.VAYIGASH.ordinal - 1])
        assertEquals("Nitzavim-Vayeilech", english[Parsha.NITZAVIM_VAYEILECH.ordinal - 1])
    }

    private companion object {
        const val ENGLISH = "values"
        const val HEBREW = "values-he"
        const val YIDDISH = "values-yi"
        val TRANSLATIONS = listOf(HEBREW, YIDDISH)
    }
}
