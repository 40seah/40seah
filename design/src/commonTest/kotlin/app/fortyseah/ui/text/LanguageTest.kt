package app.fortyseah.ui.text

import androidx.compose.ui.text.intl.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Android reports Hebrew and Yiddish by their old codes, iOS by the new; any other language is English. */
class LanguageTest {
    @Test
    fun oldAndNewCodesNameTheSameLanguage() {
        assertEquals(
            listOf("he", "he", "yi", "yi", "en", "en"),
            listOf("he", "iw", "yi", "ji", "en", "fr").map(::appLanguageOf),
        )
        assertTrue(isRtl(Locale("iw")))
        assertTrue(isRtl(Locale("yi")))
        assertFalse(isRtl(Locale("en")))
    }
}
