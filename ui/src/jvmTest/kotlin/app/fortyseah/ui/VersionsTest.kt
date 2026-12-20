package app.fortyseah.ui

import kotlin.test.Test
import kotlin.test.assertEquals

/** The iPhone app shows Android's version (ADR 0055), so a release that bumps one bumps both (CONTRIBUTING.md). */
class VersionsTest {
    @Test
    fun theIphonesMarketingVersionIsAndroidsVersionName() {
        assertEquals(
            SourceScan.firstGroup(Regex("""versionName = "([^"]+)""""), "androidApp/build.gradle.kts"),
            SourceScan.firstGroup(Regex("""MARKETING_VERSION: "([^"]+)""""), "iosApp/project.yml"),
            "iosApp/project.yml's MARKETING_VERSION must equal androidApp/build.gradle.kts's versionName",
        )
    }
}
