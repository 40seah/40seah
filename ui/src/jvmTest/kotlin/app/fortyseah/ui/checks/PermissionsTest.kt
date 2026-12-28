package app.fortyseah.ui.checks

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What the zmanim app declares, so that it cannot send or copy anything, as PRIVACY.md promises (ADR 0132). */
class PermissionsTest {
    private val manifest = SourceScan.file("zmanimApp/src/main/AndroidManifest.xml").readText()

    @Test
    fun theZmanimAppMayOnlyAskWhatCityHeIsIn() {
        val (removed, asked) =
            Regex("""<uses-permission[^>]*>""").findAll(manifest).map { it.value }.partition {
                "tools:node=\"remove\"" in
                    it
            }
        assertTrue("android.permission.ACCESS_COARSE_LOCATION" in asked.single())
        assertTrue("android.permission.INTERNET" in removed.single())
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
