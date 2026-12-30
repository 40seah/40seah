package app.fortyseah.ui.checks

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What the zmanim app declares, so that it cannot send or copy anything, as PRIVACY.md promises (ADR 0132). */
class PermissionsTest {
    private val manifest = SourceScan.file("zmanimApp/src/main/AndroidManifest.xml").readText()

    @Test
    fun theZmanimAppAsksOnlyForItsCityAndItsAlerts() {
        val named = Regex("""<uses-permission[^>]*>""").findAll(manifest).map { it.value }
        val (removed, asked) = named.partition { "tools:node=\"remove\"" in it }

        fun names(tags: List<String>) = tags.map { it.substringAfter("android.permission.").substringBefore('"') }
        val alerts = listOf("POST_NOTIFICATIONS", "USE_EXACT_ALARM", "SCHEDULE_EXACT_ALARM", "RECEIVE_BOOT_COMPLETED")
        assertEquals(listOf("ACCESS_COARSE_LOCATION") + alerts, names(asked))
        assertTrue("android:maxSdkVersion=\"32\"" in asked.single { ".SCHEDULE_EXACT_ALARM" in it })
        assertEquals(listOf("INTERNET"), names(removed))
    }

    /** By its name alone: Jetpack Glance would bring WorkManager's permissions, one for the network (ADR 0160). */
    @Test
    fun theWidgetsHaveOnlyTheLibraryThatAsksForNothing() {
        val modules = Regex("""module = "([^"]+)"""").findAll(SourceScan.file("gradle/libs.versions.toml").readText())
        val widgets = Regex("glance|remoteviews|appwidget|androidx\\.work")
        val found = modules.map { it.groupValues[1] }.filter(widgets::containsMatchIn).toList()
        assertEquals(listOf("androidx.core:core-remoteviews"), found)
    }

    @Test
    fun nothingTheZmanimAppKeepsIsBackedUpOrCopiedToANewPhone() {
        assertTrue("android:allowBackup=\"false\"" in manifest)
        assertTrue("android:dataExtractionRules=\"@xml/data_extraction_rules\"" in manifest)
        val rules = SourceScan.file("zmanimApp/src/main/res/xml/data_extraction_rules.xml").readText()
        for (way in listOf("cloud-backup", "device-transfer")) {
            val copied = rules.substringAfter("<$way>").substringBefore("</$way>")
            assertEquals(
                listOf("nothing"),
                Regex("path=\"([^\"]*)\"").findAll(copied).map { it.groupValues[1] }.toList(),
            )
        }
    }
}
