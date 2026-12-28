package app.fortyseah.diagnostics

import app.fortyseah.design.text.HELP_ADDRESS
import app.fortyseah.design.text.REPOSITORY
import app.fortyseah.zmanim.utcDate
import kotlin.time.Clock
import kotlin.time.Instant

/** The app a problem report is about, by [name] and [version]; reports go to [address], or publicly to [issues]. */
data class ReportedApp(
    val name: String,
    val version: String,
    val address: String = HELP_ADDRESS,
    val issues: String = "$REPOSITORY/issues",
) {
    /** The app, the phone and the [language] shown, in English whatever the app's language. */
    fun facts(language: String): String = "App: $name $version\nPhone: ${phoneLine()}\nLanguage: $language"

    /** A link that opens an email to [address] holding [words] and the [facts], and nothing else. */
    fun mail(
        words: String,
        language: String,
    ): String =
        "mailto:$address?subject=${percent("Problem report, $name $version")}" +
            "&body=${percent("${words.trim()}\n\n${facts(language)}".replace("\n", "\r\n"))}"
}

/** Every byte of [text] as %XX, which a link takes for any character; Kotlin has no URL encoder in common code. */
private fun percent(text: String): String = text.encodeToByteArray().toHexString(PERCENT)

internal val PERCENT =
    HexFormat {
        upperCase = true
        bytes { bytePrefix = "%" }
    }

/** A part of a report that the app adds, such as its records, its settings or what it worked out. */
data class ReportSection(
    val title: String,
    val text: String,
)

/**
 * A problem report as one text file: the app and phone, the person's own words, [sections] from the app, and debug
 * mode's [log]. It names no one: the apps have no accounts (ADR 0049).
 */
class Report(
    private val app: ReportedApp,
    private val sections: List<ReportSection>,
    private val log: List<String> = DebugLog.lines(),
    private val made: Instant = Clock.System.now(),
) {
    /** The file's name: the app and the day it was made. */
    val fileName: String get() = "${app.name}-report-${made.utcDate()}.txt"

    /** The whole file, in [language] as shown: the person's [explanation], then each section and the log. */
    fun text(
        explanation: String,
        language: String,
    ): String =
        (
            listOf(
                ReportSection("Report", "${app.facts(language)}\nMade: $made"),
                ReportSection("What happened", explanation.trim()),
            ) + sections + ReportSection("Debug log", log.joinToString("\n"))
        ).joinToString("\n\n") { "== ${it.title}\n${it.text}" }
}
