package app.fortyseah.diagnostics

import kotlin.time.Instant

/** A made-up app that problems are reported about. */
internal val sampleApp = ReportedApp("app", "1.2.3", "help@example.org", "https://example.org/issues")

/** A full report of [sampleApp], with [sections] and [log]. */
internal fun sampleReport(
    sections: List<ReportSection> = emptyList(),
    log: List<String> = emptyList(),
) = Report(sampleApp, sections, log, Instant.parse("2026-12-16T13:00:00Z"))
