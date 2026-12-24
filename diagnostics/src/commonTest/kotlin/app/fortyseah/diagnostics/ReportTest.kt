package app.fortyseah.diagnostics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReportTest {
    @Test
    fun theFileHoldsTheWordsTheSectionsAndTheLogInOrder() {
        val report = sampleReport(listOf(ReportSection("Records", "{\"records\": []}")), listOf("first", "second"))
        val text = report.text("  The day was wrong \n", "he")
        val headings = text.lines().filter { it.startsWith("== ") }
        assertEquals(listOf("== Report", "== What happened", "== Records", "== Debug log"), headings)
        assertTrue("App: app 1.2.3" in text && "Language: he" in text)
        assertTrue("== What happened\nThe day was wrong\n" in text)
        assertTrue(text.endsWith("== Debug log\nfirst\nsecond"))
        assertEquals("app-report-2026-12-16.txt", report.fileName)
    }

    @Test
    fun anEmailHoldsTheWordsAndTheFactsAndNothingFromTheCalendar() {
        val mail = sampleApp.mail("  50% & שבת?\n", "he")
        val (to, query) = mail.split("?")
        assertEquals("mailto:help@example.org", to)
        val (subject, body) = query.split("&").map { it.substringAfter("=").hexToByteArray(PERCENT).decodeToString() }
        assertEquals("Problem report, app 1.2.3", subject)
        assertEquals("50% & שבת?\r\n\r\n" + sampleApp.facts("he").replace("\n", "\r\n"), body)
    }
}
