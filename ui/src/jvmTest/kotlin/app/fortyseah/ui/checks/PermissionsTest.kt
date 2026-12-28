package app.fortyseah.ui.checks

import kotlin.test.Test
import kotlin.test.assertEquals

/** Without the internet permission the zmanim app cannot send anything, as PRIVACY.md promises (ADR 0132). */
class PermissionsTest {
    @Test
    fun theZmanimAppMayOnlyAskWhatCityHeIsIn() {
        val asked =
            Regex("""<uses-permission[^>]*android:name="([^"]+)"""")
                .findAll(SourceScan.file("zmanimApp/src/main/AndroidManifest.xml").readText())
                .map { it.groupValues[1] }
        assertEquals(listOf("android.permission.ACCESS_COARSE_LOCATION"), asked.toList())
    }
}
