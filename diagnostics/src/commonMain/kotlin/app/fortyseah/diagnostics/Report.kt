package app.fortyseah.diagnostics

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/** A part of a report that the app adds, such as its records, its settings or what it worked out. */
data class ReportSection(
    val title: String,
    val text: String,
)

/** An email for the person to send from their own email app, with [attachment] as the file [fileName]. */
data class ReportMail(
    val to: String,
    val subject: String,
    val body: String,
    val fileName: String,
    val attachment: String,
)

/**
 * A problem report as one text file: the app and phone, the person's own words, [sections] from the app, and debug
 * mode's [log]. It names no one: the apps have no accounts (ADR 0049).
 */
class Report(
    private val app: String,
    private val version: String,
    private val sections: List<ReportSection>,
    private val log: List<String> = DebugLog.lines(),
    private val made: Instant = Clock.System.now(),
) {
    /** The lines that also go in the email itself, so they arrive even if the file does not. */
    private fun about(language: String): String =
        listOf("App: $app $version", "Phone: ${phoneLine()}", "Language: $language", "Made: $made").joinToString("\n")

    /** The whole file, in [language] as shown: the person's [explanation], then each section and the log. */
    fun text(
        explanation: String,
        language: String,
    ): String =
        listOf(
            listOf(ReportSection("Report", about(language)), ReportSection("What happened", explanation.trim())),
            sections,
            listOf(ReportSection("Debug log", log.joinToString("\n"))),
        ).flatten().joinToString("\n\n") { "== ${it.title}\n${it.text}" }

    /** The email to [to]: [explanation] and the basics in its body, the whole report attached. */
    fun mail(
        to: String,
        explanation: String,
        language: String,
    ): ReportMail =
        ReportMail(
            to,
            "$app problem report $version",
            listOf(explanation.trim(), about(language)).filter { it.isNotEmpty() }.joinToString("\n\n"),
            "$app-report-${made.toLocalDateTime(TimeZone.UTC).date}.txt",
            text(explanation, language),
        )
}
