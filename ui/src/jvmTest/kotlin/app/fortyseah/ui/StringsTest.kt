package app.fortyseah.ui

import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.JewishCalendar.Parsha
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Every text exists in English, Hebrew and Yiddish, and no language calls the seven days "clean". */
class StringsTest {
    /** Every resource file of [language] in every module with text, strings.xml and any others beside it. */
    private fun files(language: String): List<File> =
        SourceScan.screenModules.flatMap { module ->
            File(module, "src/commonMain/composeResources/$language")
                .listFiles { f -> f.extension == "xml" }!!
                .sortedBy { it.name }
        }

    /** Each file's path without its language folder, the same in every language. */
    private fun names(language: String): List<String> =
        files(language).map { it.relativeTo(SourceScan.root).invariantSeparatorsPath.replace("/$language/", "/") }

    private fun keys(language: String): List<String> =
        Regex("""<(?:string|plurals|string-array) name="([^"]+)"""")
            .findAll(files(language).joinToString("\n") { it.readText() })
            .map { it.groupValues[1] }
            .toList()

    @Test
    fun theSameFilesInEveryLanguage() {
        val english = names("values")
        assertEquals(english, names("values-he"))
        assertEquals(english, names("values-yi"))
    }

    @Test
    fun theSameKeysInEveryLanguage() {
        val english = keys("values").toSet()
        assertEquals(english, keys("values-he").toSet())
        assertEquals(english, keys("values-yi").toSet())
    }

    @Test
    fun noTextIsWrittenInTwoModules() {
        val twice =
            keys("values")
                .groupingBy { it }
                .eachCount()
                .filterValues { it > 1 }
                .keys
        assertTrue(twice.isEmpty(), "Keep each text in one module, the lowest that shows it: $twice")
    }

    @Test
    fun theSevenDaysAreNeverCalledClean() {
        listOf("values", "values-he", "values-yi").forEach { language ->
            val text =
                files(language)
                    .flatMap { it.readLines() }
                    .filterNot { it.trimStart().startsWith("<!--") || it.contains("Wording rule") }
                    .joinToString("\n")
            assertTrue(Regex("""(?i)\bclean\b""").find(text) == null, "$language uses \"clean\"")
            assertTrue("נקיים" !in text, "$language uses נקיים")
        }
    }

    private fun parshiyos(language: String): List<String> =
        Regex("""<string-array name="parshiyos">([\s\S]*?)</string-array>""")
            .find(files(language).joinToString("\n") { it.readText() })!!
            .groupValues[1]
            .let { Regex("<item>(.*?)</item>").findAll(it).map { m -> m.groupValues[1] }.toList() }

    @Test
    fun theParshiyosFollowTheLibrarysOrder() {
        // DaySquare indexes them by the library's enum, which starts with NONE and ends with the special parshiyos.
        listOf("values", "values-he", "values-yi").forEach {
            assertEquals(Parsha.NITZAVIM_VAYEILECH.ordinal, parshiyos(it).size, it)
        }
        val english = parshiyos("values")
        assertEquals("Bereishis", english[Parsha.BERESHIS.ordinal - 1])
        assertEquals("Vayigash", english[Parsha.VAYIGASH.ordinal - 1])
        assertEquals("Nitzavim-Vayeilech", english[Parsha.NITZAVIM_VAYEILECH.ordinal - 1])
    }
}
