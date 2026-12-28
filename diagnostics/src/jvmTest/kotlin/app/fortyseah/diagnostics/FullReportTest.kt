package app.fortyseah.diagnostics

import app.fortyseah.diagnostics.res.Res
import app.fortyseah.diagnostics.res.report_full
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.textsDrawn
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals

class FullReportTest : ScreenshotTests() {
    private fun offered(canSave: Boolean = true) =
        string(Res.string.report_full) in
            textsDrawn {
                val full = FullReport({ sampleReport() }, { _, _, _ -> }).takeIf { canSave }
                ReportPage(sampleApp, ReportTexts("", "", ""), full)
            }

    @Test
    fun theFullReportShowsOnlyInDebugModeWhereAFileCanBeSaved() {
        assertEquals(false, offered())
        val folder = createTempDirectory()
        DebugLog.start(folder.toString())
        try {
            DebugLog.turn(true)
            assertEquals(true, offered())
            assertEquals(false, offered(canSave = false))
        } finally {
            DebugLog.start(null)
            val _ = folder.toFile().deleteRecursively()
        }
    }
}
