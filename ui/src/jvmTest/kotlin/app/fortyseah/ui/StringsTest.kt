package app.fortyseah.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Every text exists in English, Hebrew and Yiddish, and no language calls the seven days "clean". */
class StringsTest {
    private val resources = File("src/commonMain/composeResources")

    /** Every resource file of [language], strings.xml and any others beside it. */
    private fun files(language: String): List<File> =
        File(resources, language).listFiles { f -> f.extension == "xml" }!!.sortedBy { it.name }

    private fun keys(language: String): Set<String> =
        Regex("""<(?:string|plurals|string-array) name="([^"]+)"""")
            .findAll(files(language).joinToString("\n") { it.readText() })
            .map { it.groupValues[1] }
            .toSet()

    @Test
    fun theSameFilesInEveryLanguage() {
        val english = files("values").map { it.name }
        assertEquals(english, files("values-he").map { it.name })
        assertEquals(english, files("values-yi").map { it.name })
    }

    @Test
    fun theSameKeysInEveryLanguage() {
        val english = keys("values")
        assertEquals(english, keys("values-he"))
        assertEquals(english, keys("values-yi"))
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
}
