package app.fortyseah.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/** Each language the app offers has its Android folder in design, or Android runs the app in English (ADR 0014). */
class LanguageFoldersTest {
    @Test
    fun everyOfferedLanguageIsDeclaredToAndroid() {
        val offered =
            Regex("""android:name="([^"]+)"""")
                .findAll(File(SourceScan.root, "androidApp/src/main/res/xml/locales_config.xml").readText())
                .map { it.groupValues[1] }
                .filter { it != "en" }
                .toList()
        assertTrue(offered.isNotEmpty(), "locales_config.xml offers no language but English")
        val missing = offered.filterNot { File(SourceScan.root, "design/src/androidMain/res/values-$it").isDirectory }
        assertTrue(missing.isEmpty(), "add design/src/androidMain/res/values-<lang>: $missing")
    }
}
