package app.fortyseah.ui.diagnostics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLocale
import app.fortyseah.diagnostics.DebugLog
import app.fortyseah.diagnostics.Report
import app.fortyseah.diagnostics.res.Res
import app.fortyseah.diagnostics.res.debug_mode
import app.fortyseah.diagnostics.res.debug_mode_note
import app.fortyseah.diagnostics.res.report_contains
import app.fortyseah.diagnostics.res.report_failed
import app.fortyseah.diagnostics.res.report_preparing
import app.fortyseah.diagnostics.res.report_save
import app.fortyseah.diagnostics.res.report_show
import app.fortyseah.diagnostics.res.report_what
import app.fortyseah.diagnostics.res.report_what_hint
import app.fortyseah.diagnostics.res.settings_advanced
import app.fortyseah.ui.parts.LineField
import app.fortyseah.ui.parts.Note
import app.fortyseah.ui.parts.SaveFileButton
import app.fortyseah.ui.parts.Section
import app.fortyseah.ui.parts.SwitchCard
import app.fortyseah.ui.parts.ToggleRow
import org.jetbrains.compose.resources.stringResource
import kotlin.coroutines.cancellation.CancellationException

/**
 * Settings' last section: the Debug mode switch and, while it is on, the app's [reportRow] that opens Report a
 * problem, where the phone [canReport] (can save a file). Shown only once the app has started [DebugLog].
 */
@Composable
fun AdvancedSection(
    canReport: Boolean,
    reportRow: @Composable () -> Unit,
) {
    if (!DebugLog.available) return
    Section(stringResource(Res.string.settings_advanced)) {
        ToggleRow(
            stringResource(Res.string.debug_mode),
            DebugLog.on,
            DebugLog::turn,
            note = stringResource(Res.string.debug_mode_note),
        )
        if (DebugLog.on && canReport) reportRow()
    }
}

/**
 * Report a problem: what the report holds, the person's own words, and the report saved as a file where they pick
 * ([saveFile], the platform's), for them to send. [report] builds it.
 */
@Composable
fun ReportPage(
    report: suspend () -> Report,
    saveFile: (name: String, bytes: ByteArray, onDone: (Boolean) -> Unit) -> Unit,
) {
    var explanation by rememberSaveable { mutableStateOf("") }
    var showing by rememberSaveable { mutableStateOf(false) }
    // Null while it is being made.
    val built by produceState<Result<Report>?>(null) {
        value =
            try {
                Result.success(report())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                DebugLog.note("report failed: " + e.stackTraceToString())
                Result.failure(e)
            }
    }
    val language = LocalLocale.current.toLanguageTag()

    Note(stringResource(Res.string.report_contains))
    LineField(
        explanation,
        stringResource(Res.string.report_what),
        stringResource(Res.string.report_what_hint),
        oneLine = false,
    ) { explanation = it }
    val ready = built?.getOrElse { return Note(stringResource(Res.string.report_failed)) }
    if (ready == null) return Note(stringResource(Res.string.report_preparing))
    SwitchCard(stringResource(Res.string.report_show), showing, { showing = it }) {
        Note(remember(ready, explanation, language) { ready.text(explanation, language) })
    }
    SaveFileButton(
        stringResource(Res.string.report_save),
        { ready.fileName to ready.text(explanation, language).encodeToByteArray() },
        saveFile,
    )
}
