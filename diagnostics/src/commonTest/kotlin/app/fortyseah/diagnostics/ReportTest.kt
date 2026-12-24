package app.fortyseah.diagnostics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

class ReportTest {
    private val app = ReportedApp("app", "1.2.3", "help@example.org", "https://example.org/issues")

    private val report =
        Report(
            app,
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
        assertEquals("app-report-2026-12-16.txt", report.fileName)
    }

    @Test
    fun anEmailHoldsTheWordsAndTheFactsAndNothingFromTheCalendar() {
        val mail = app.mail("  50% & שבת?\n", "he")
        val (to, query) = mail.split("?")
        assertEquals("mailto:help@example.org", to)
        val (subject, body) = query.split("&").map { decoded(it.substringAfter("=")) }
        assertEquals("Problem report, app 1.2.3", subject)
        assertEquals("50% & שבת?\r\n\r\n" + app.facts("he").replace("\n", "\r\n"), body)
    }

    /** What a mail app reads from a link's [text], whose every byte is written %XX. */
    private fun decoded(text: String): String =
        text
            .split("%")
            .drop(1)
            .map { it.toInt(16).toByte() }
            .toByteArray()
            .decodeToString()
}
