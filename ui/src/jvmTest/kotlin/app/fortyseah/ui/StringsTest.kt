package app.fortyseah.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Every text exists in English, Hebrew and Yiddish, and no language calls the seven days "clean". */
class StringsTest {
    private val resources = File("src/commonMain/composeResources")

    private fun keys(language: String): Set<String> =
        Regex("""<(?:string|plurals|string-array) name="([^"]+)"""")
            .findAll(File(resources, "$language/strings.xml").readText())
            .map { it.groupValues[1] }
            .toSet()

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
                File(resources, "$language/strings.xml")
                    .readLines()
                    .filterNot { it.trimStart().startsWith("<!--") || it.contains("Wording rule") }
                    .joinToString("\n")
            assertTrue(Regex("""(?i)\bclean\b""").find(text) == null, "$language uses \"clean\"")
            assertTrue("נקיים" !in text, "$language uses נקיים")
        }
    }
}
