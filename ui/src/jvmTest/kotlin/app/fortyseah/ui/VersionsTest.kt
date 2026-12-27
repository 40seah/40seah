package app.fortyseah.ui

import app.fortyseah.design.text.APP_LANGUAGES
import app.fortyseah.design.text.ENGLISH
import app.fortyseah.ui.model.changelog
import app.fortyseah.ui.model.releases
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What a release changes in step (CONTRIBUTING.md): both apps' versions, and every language's changelog. */
class VersionsTest {
    private val versionName = SourceScan.firstGroup(Regex("""versionName = "([^"]+)""""), "androidApp/build.gradle.kts")

    /** The iPhone app shows Android's version (ADR 0055), so a release that bumps one bumps both. */
    @Test
    fun theIphonesMarketingVersionIsAndroidsVersionName() {
        assertEquals(
            versionName,
            SourceScan.firstGroup(Regex("""MARKETING_VERSION: "([^"]+)""""), "iosApp/project.yml"),
            "iosApp/project.yml's MARKETING_VERSION must equal androidApp/build.gradle.kts's versionName",
        )
    }

    /** What's new shows each release's items in the app's language, as plain text (ADR 0073). */
    @Test
    fun everyLanguagesChangelogHasEveryReleaseItemForItemInPlainText() {
        val notes = APP_LANGUAGES.associateWith { releases(SourceScan.file(changelog(it)).readText()) }
        val english = notes.getValue(ENGLISH)
        assertTrue(english.any { it.version == versionName }, "CHANGELOG.md has no section \"## $versionName\"")
        notes.forEach { (language, releases) ->
            assertEquals(
                english.map { it.version to it.items.size },
                releases.map { it.version to it.items.size },
                "${changelog(language)} must have CHANGELOG.md's sections, item for item",
            )
            releases.flatMap { it.items }.forEach { item ->
                assertTrue(listOf("`", "**", "](").none { it in item }, "the card shows no Markdown: $item")
            }
        }
    }
}
