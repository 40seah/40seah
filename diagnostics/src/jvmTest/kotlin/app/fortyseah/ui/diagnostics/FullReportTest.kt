package app.fortyseah.ui.diagnostics

import app.fortyseah.diagnostics.DebugLog
import app.fortyseah.diagnostics.Report
import app.fortyseah.diagnostics.ReportedApp
import app.fortyseah.diagnostics.res.Res
import app.fortyseah.diagnostics.res.report_full
import app.fortyseah.ui.ScreenshotTests
import app.fortyseah.ui.string
import app.fortyseah.ui.textsDrawn
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/** Here, not beside the app's own page test, as a started [DebugLog] stays started for a module's other tests. */
class FullReportTest : ScreenshotTests() {
    private val app = ReportedApp("app", "1.2.3", "help@example.org", "https://example.org/issues")
    private val made = Instant.parse("2026-12-16T13:00:00Z")

    private fun offered(canSave: Boolean = true) =
        string(Res.string.report_full) in
            textsDrawn { ReportPage(app, "", canSave, { Report(app, emptyList(), made = made) }) { _, _, _ -> } }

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
            DebugLog.turn(false)
            val _ = folder.toFile().deleteRecursively()
        }
    }
}
