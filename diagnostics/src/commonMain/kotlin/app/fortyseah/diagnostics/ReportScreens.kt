package app.fortyseah.diagnostics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import app.fortyseah.design.parts.LineField
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.parts.MainButton
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.RowsCard
import app.fortyseah.design.parts.SaveFile
import app.fortyseah.design.parts.SaveFileButton
import app.fortyseah.design.parts.Section
import app.fortyseah.design.parts.SectionTitle
import app.fortyseah.design.parts.ToggleRow
import app.fortyseah.design.parts.linkOpener
import app.fortyseah.design.parts.sayChanges
import app.fortyseah.design.parts.textCopier
import app.fortyseah.design.text.HELP_ADDRESS
import app.fortyseah.design.text.REPOSITORY
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.diagnostics.res.Res
import app.fortyseah.diagnostics.res.debug_mode
import app.fortyseah.diagnostics.res.debug_mode_note
import app.fortyseah.diagnostics.res.report_ai
import app.fortyseah.diagnostics.res.report_ai_note
import app.fortyseah.diagnostics.res.report_contains
import app.fortyseah.diagnostics.res.report_copied
import app.fortyseah.diagnostics.res.report_copy
import app.fortyseah.diagnostics.res.report_failed
import app.fortyseah.diagnostics.res.report_full
import app.fortyseah.diagnostics.res.report_mail
import app.fortyseah.diagnostics.res.report_mail_failed
import app.fortyseah.diagnostics.res.report_mail_note
import app.fortyseah.diagnostics.res.report_preparing
import app.fortyseah.diagnostics.res.report_prompt
import app.fortyseah.diagnostics.res.report_prompt_field
import app.fortyseah.diagnostics.res.report_prompt_problem
import app.fortyseah.diagnostics.res.report_public
import app.fortyseah.diagnostics.res.report_public_note
import app.fortyseah.diagnostics.res.report_save
import app.fortyseah.diagnostics.res.report_what
import app.fortyseah.diagnostics.res.report_what_hint
import app.fortyseah.diagnostics.res.settings_advanced
import org.jetbrains.compose.resources.stringResource
import kotlin.coroutines.cancellation.CancellationException

/** Settings' last section, the Debug mode switch. Shown only once the app has started [DebugLog]. */
@Composable
fun AdvancedSection() {
    if (!DebugLog.available) return
    Section(stringResource(Res.string.settings_advanced)) {
        ToggleRow(
            stringResource(Res.string.debug_mode),
            DebugLog.on,
            DebugLog::turn,
            note = stringResource(Res.string.debug_mode_note),
        )
    }
}

/** How an app makes its full [report], and saves it as a file by the phone's [saveFile]. */
class FullReport(
    val report: suspend () -> Report,
    val saveFile: SaveFile,
)

/** What an app says of itself on [ReportPage]: how the note under its email ends, the one over its [prompt], and that. */
class ReportTexts(
    val mailEnd: String,
    val aiEnd: String,
    val prompt: String,
)

/**
 * What to tell an AI app that helps write a report about [app], which is [what] it says, with a [tag] of one of its
 * releases; it reads the code, and [end] is the app's own last word on what to ask and what to leave alone.
 */
@Composable
fun reportPrompt(
    app: ReportedApp,
    what: String,
    tag: String,
    end: String,
): String = stringResource(Res.string.report_prompt, REPOSITORY, app.name, what, tag, end)

/**
 * Report a problem with [app]: the person's own words, emailed; a prompt to copy into an AI app that helps write
 * them, with the rest of its own [texts]; the public issues; and in debug mode the [full] report, where there is one and the phone can save a file.
 */
@Composable
fun ReportPage(
    app: ReportedApp,
    texts: ReportTexts,
    full: FullReport? = null,
) {
    var words by rememberSaveable { mutableStateOf("") }
    var mailOpened by remember { mutableStateOf(true) }
    val language = LocalLocale.current.toLanguageTag()
    val open = linkOpener()

    LineField(
        words,
        stringResource(Res.string.report_what),
        stringResource(Res.string.report_what_hint),
        oneLine = false,
    ) { words = it }
    MainButton(
        stringResource(Res.string.report_mail),
        { mailOpened = open(app.mail(words, language)) },
        afterFields = true,
    )
    Note(
        if (mailOpened) {
            stringResource(Res.string.report_mail_note, HELP_ADDRESS, texts.mailEnd)
        } else {
            stringResource(Res.string.report_mail_failed, HELP_ADDRESS)
        },
        Modifier.sayChanges(),
    )
    // Room for the problem comes first, in sight under the copy icon.
    PromptPart(
        "${stringResource(Res.string.report_prompt_problem)}\n\n\n${texts.prompt}\n\n${app.facts(language)}",
        texts.aiEnd,
    )
    Section(null) {
        ListRow(
            stringResource(Res.string.report_public),
            detail = stringResource(Res.string.report_public_note),
            onClick = { val _ = open("$REPOSITORY/issues") },
        )
    }
    if (DebugLog.on && full != null) FullReportPart(words, language, full)
}

/** The [prompt] in a field the person adds the problem to, under a row that copies it as it then reads. */
@Composable
private fun PromptPart(
    prompt: String,
    noteEnd: String,
) {
    // Null until typed in, so an untouched prompt follows the app's language.
    var edited by rememberSaveable { mutableStateOf<String?>(null) }
    var copied by remember { mutableStateOf(false) }
    val copy = textCopier()
    val text = edited ?: prompt

    SectionTitle(stringResource(Res.string.report_ai))
    Note(stringResource(Res.string.report_ai_note, noteEnd))
    RowsCard {
        ListRow(
            stringResource(if (copied) Res.string.report_copied else Res.string.report_copy),
            Modifier.sayChanges(),
            LineIcon.COPY,
            onClick = { copy(text) { copied = true } },
            opens = false,
        )
    }
    LineField(text, stringResource(Res.string.report_prompt_field), oneLine = false) {
        edited = it
        copied = false
    }
}

/** What a full report holds, and [words] and it saved as a file where the person picks, for them to send. */
@Composable
private fun FullReportPart(
    words: String,
    language: String,
    full: FullReport,
) {
    // Null while it is being made.
    val built by produceState<Result<Report>?>(null) {
        value =
            try {
                Result.success(full.report())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                DebugLog.note("report failed: " + e.stackTraceToString())
                Result.failure(e)
            }
    }
    SectionTitle(stringResource(Res.string.report_full))
    Note(stringResource(Res.string.report_contains))
    val ready = built?.getOrElse { return Note(stringResource(Res.string.report_failed)) }
    if (ready == null) return Note(stringResource(Res.string.report_preparing))
    SaveFileButton(
        stringResource(Res.string.report_save),
        { ready.fileName to ready.text(words, language).encodeToByteArray() },
        full.saveFile,
    )
}
