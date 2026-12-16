package app.fortyseah.ui.diagnostics

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import app.fortyseah.diagnostics.DebugLog
import app.fortyseah.diagnostics.Report
import app.fortyseah.diagnostics.ReportMail
import app.fortyseah.diagnostics.res.Res
import app.fortyseah.diagnostics.res.debug_mode
import app.fortyseah.diagnostics.res.debug_mode_note
import app.fortyseah.diagnostics.res.report_contains
import app.fortyseah.diagnostics.res.report_exact
import app.fortyseah.diagnostics.res.report_exact_note
import app.fortyseah.diagnostics.res.report_failed
import app.fortyseah.diagnostics.res.report_hide
import app.fortyseah.diagnostics.res.report_no_email
import app.fortyseah.diagnostics.res.report_preparing
import app.fortyseah.diagnostics.res.report_send
import app.fortyseah.diagnostics.res.report_show
import app.fortyseah.diagnostics.res.report_to
import app.fortyseah.diagnostics.res.report_what
import app.fortyseah.diagnostics.res.report_what_hint
import app.fortyseah.diagnostics.res.settings_advanced
import app.fortyseah.ui.parts.ActionRow
import app.fortyseah.ui.parts.LineField
import app.fortyseah.ui.parts.MainButton
import app.fortyseah.ui.parts.Note
import app.fortyseah.ui.parts.Section
import app.fortyseah.ui.parts.SwitchCard
import app.fortyseah.ui.parts.ToggleRow
import app.fortyseah.ui.theme.Space
import org.jetbrains.compose.resources.stringResource

/**
 * Settings' last section: the Debug mode switch and, while it is on, the app's [reportRow] that opens Report a
 * problem; null where the phone cannot email a report. Shown only once the app has started [DebugLog].
 */
@Composable
fun AdvancedSection(reportRow: (@Composable () -> Unit)?) {
    if (!DebugLog.available) return
    Section(stringResource(Res.string.settings_advanced)) {
        ToggleRow(
            stringResource(Res.string.debug_mode),
            DebugLog.on,
            DebugLog::turn,
            note = stringResource(Res.string.debug_mode_note),
        )
        if (DebugLog.on) reportRow?.invoke()
    }
}

/**
 * Report a problem: what the report holds, the person's own words, and an email to [to] with it attached, which they
 * send from their own email app ([mail], false with none). [report] builds it, with exact places only if asked.
 */
@Composable
fun ReportPage(
    to: String,
    report: suspend (exactPlaces: Boolean) -> Report,
    mail: (ReportMail) -> Boolean,
) {
    var explanation by rememberSaveable { mutableStateOf("") }
    var exact by rememberSaveable { mutableStateOf(false) }
    var showing by rememberSaveable { mutableStateOf(false) }
    var noEmail by rememberSaveable { mutableStateOf(false) }
    // Null while it is being made; a failure when a record cannot be read.
    var built by remember { mutableStateOf<Result<Report>?>(null) }
    val language = LocalLocale.current.toLanguageTag()
    LaunchedEffect(exact) {
        built = null
        built =
            try {
                Result.success(report(exact))
            } catch (e: IllegalArgumentException) {
                Result.failure(e)
            }
    }

    Note(stringResource(Res.string.report_contains))
    Note(stringResource(Res.string.report_to, to))
    LineField(
        explanation,
        stringResource(Res.string.report_what),
        stringResource(Res.string.report_what_hint),
        oneLine = false,
    ) { explanation = it }
    SwitchCard(
        stringResource(Res.string.report_exact),
        exact,
        { exact = it },
        stringResource(Res.string.report_exact_note),
    )
    ActionRow(stringResource(if (showing) Res.string.report_hide else Res.string.report_show)) { showing = !showing }
    val ready = built?.getOrElse { return Note(stringResource(Res.string.report_failed, it.message.orEmpty())) }
    if (ready == null) return Note(stringResource(Res.string.report_preparing))
    if (showing) Note(ready.text(explanation, language))
    Spacer(Modifier.height(Space.Small))
    MainButton(stringResource(Res.string.report_send), { noEmail = !mail(ready.mail(to, explanation, language)) })
    if (noEmail) Note(stringResource(Res.string.report_no_email))
}
