package app.fortyseah.ui.settings

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.fortyseah.data.ExportFile
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.ImportResult
import app.fortyseah.ui.Platform
import app.fortyseah.ui.parts.LineField
import app.fortyseah.ui.parts.MainButton
import app.fortyseah.ui.parts.Note
import app.fortyseah.ui.parts.QuietButton
import app.fortyseah.ui.parts.SectionTitle
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.export_explain
import app.fortyseah.ui.res.export_failed
import app.fortyseah.ui.res.export_mismatch
import app.fortyseah.ui.res.export_passphrase
import app.fortyseah.ui.res.export_repeat
import app.fortyseah.ui.res.export_save
import app.fortyseah.ui.res.export_saved
import app.fortyseah.ui.res.export_short
import app.fortyseah.ui.res.export_working
import app.fortyseah.ui.res.import_choose
import app.fortyseah.ui.res.import_done
import app.fortyseah.ui.res.import_explain
import app.fortyseah.ui.res.import_not_file
import app.fortyseah.ui.res.import_restore
import app.fortyseah.ui.res.import_title
import app.fortyseah.ui.res.import_too_new
import app.fortyseah.ui.res.import_wrong
import app.fortyseah.ui.theme.Space
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The Export card: save everything as a passphrase-locked file, or restore from one. Passphrases are never stored;
 * they live only in the fields while the card is open, and are not kept when the phone saves the screen's state.
 */
@Composable
fun ExportChoices(
    model: AppModel,
    platform: Platform,
) {
    val scope = rememberCoroutineScope()
    var passphrase by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf("") }
    var saveStatus by rememberSaveable { mutableStateOf<String?>(null) }
    var working by remember { mutableStateOf(false) }

    Note(stringResource(Res.string.export_explain))
    LineField(passphrase, stringResource(Res.string.export_passphrase), secret = true) { passphrase = it }
    LineField(repeat, stringResource(Res.string.export_repeat), secret = true) { repeat = it }
    val problem =
        when {
            passphrase.length < ExportFile.MIN_PASSPHRASE -> Res.string.export_short
            repeat.isNotEmpty() && repeat != passphrase -> Res.string.export_mismatch
            else -> null
        }
    if (problem != null && passphrase.isNotEmpty()) Note(stringResource(problem))
    Spacer(Modifier.height(Space.Small))
    MainButton(stringResource(Res.string.export_save), {
        working = true
        saveStatus = null
        scope.launch {
            val bytes = model.exportFile(passphrase)
            platform.saveFile(model.exportName(), bytes) { saved ->
                working = false
                saveStatus = if (saved) SAVED else FAILED
            }
        }
    }, enabled = problem == null && repeat == passphrase && !working)
    when {
        working -> Note(stringResource(Res.string.export_working))
        saveStatus == SAVED -> Note(stringResource(Res.string.export_saved))
        saveStatus == FAILED -> Note(stringResource(Res.string.export_failed))
    }

    SectionTitle(stringResource(Res.string.import_title))
    Note(stringResource(Res.string.import_explain))
    RestoreFromFile(model, platform)
}

@Composable
private fun RestoreFromFile(
    model: AppModel,
    platform: Platform,
) {
    val scope = rememberCoroutineScope()
    // The chosen file is not kept across a turn of the phone: choosing it again is quick.
    var file by remember { mutableStateOf<ByteArray?>(null) }
    var passphrase by remember { mutableStateOf("") }
    var result by rememberSaveable { mutableStateOf<ImportResult?>(null) }
    var working by remember { mutableStateOf(false) }

    QuietButton(stringResource(Res.string.import_choose), {
        result = null
        platform.openFile { opened -> file = opened }
    })
    if (file != null) {
        LineField(passphrase, stringResource(Res.string.export_passphrase), secret = true) { passphrase = it }
        Spacer(Modifier.height(Space.Small))
        MainButton(stringResource(Res.string.import_restore), {
            val bytes = file ?: return@MainButton
            working = true
            scope.launch {
                result = model.importFile(bytes, passphrase)
                working = false
                if (result == ImportResult.DONE) {
                    file = null
                    passphrase = ""
                }
            }
        }, enabled = passphrase.isNotEmpty() && !working)
    }
    if (working) Note(stringResource(Res.string.export_working))
    result?.let { Note(stringResource(importText(it))) }
}

private fun importText(result: ImportResult): StringResource =
    when (result) {
        ImportResult.DONE -> Res.string.import_done
        ImportResult.WRONG_PASSPHRASE -> Res.string.import_wrong
        ImportResult.NOT_A_FILE -> Res.string.import_not_file
        ImportResult.TOO_NEW -> Res.string.import_too_new
    }

private const val SAVED = "saved"
private const val FAILED = "failed"
