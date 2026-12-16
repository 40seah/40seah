package app.fortyseah.diagnostics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

class ReportTest {
    private val report =
        Report(
            "app",
            "1.2.3",
            listOf(ReportSection("Records", "{\"records\": []}")),
            log = listOf("first", "second"),
            made = Instant.parse("2026-12-16T13:00:00Z"),
        )

    @Test
    fun theFileHoldsTheWordsTheSectionsAndTheLogInOrder() {
        val text = report.text("  The day was wrong \n", "he")
        val headings = text.lines().filter { it.startsWith("== ") }
        assertEquals(listOf("== Report", "== What happened", "== Records", "== Debug log"), headings)
        assertTrue("App: app 1.2.3" in text && "Language: he" in text)
        assertTrue("== What happened\nThe day was wrong\n" in text)
        assertTrue(text.endsWith("== Debug log\nfirst\nsecond"))
    }

    @Test
    fun theMailIsAddressedWithTheBasicsInItsBodyAndTheReportAttached() {
        val mail = report.mail("bugs@example.org", "It froze", "yi")
        assertEquals("bugs@example.org", mail.to)
        assertEquals("app problem report 1.2.3", mail.subject)
        assertEquals("app-report-2026-12-16.txt", mail.fileName)
        assertTrue(mail.body.startsWith("It froze\n\nApp: app 1.2.3"))
        assertEquals(report.text("It froze", "yi"), mail.attachment)
        assertTrue(report.mail("bugs@example.org", " ", "en").body.startsWith("App: "))
    }
}
