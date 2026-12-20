package app.fortyseah.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/** The iPhone app shows Android's version (ADR 0055), so a release that bumps one bumps both (CONTRIBUTING.md). */
class VersionsTest {
    private fun quoted(
        path: String,
        key: String,
    ): String =
        checkNotNull(Regex("""\b$key[ =:]+"([^"]+)"""").find(File(SourceScan.root, path).readText())) {
            "$path has no $key"
        }.groupValues[1]

    @Test
    fun theIphonesMarketingVersionIsAndroidsVersionName() {
        assertEquals(
            quoted("androidApp/build.gradle.kts", "versionName"),
            quoted("iosApp/project.yml", "MARKETING_VERSION"),
        )
    }
}
