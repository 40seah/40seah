package app.fortyseah.design.text

import kotlin.test.Test
import kotlin.test.assertEquals

/** Android reports Hebrew and Yiddish by their old codes, iOS by the new; any other language is English. */
class LanguageTest {
    @Test
    fun oldAndNewCodesNameTheSameLanguage() {
        assertEquals(
            listOf("he", "he", "yi", "yi", "en", "en"),
            listOf("he", "iw", "yi", "ji", "en", "fr").map(::appLanguageOf),
        )
    }
}
