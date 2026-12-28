package app.fortyseah.ui.settings

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.ImeAction
import app.fortyseah.design.parts.MainButton
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.QuietButton
import app.fortyseah.design.parts.SaveFileButton
import app.fortyseah.design.parts.SecretField
import app.fortyseah.design.parts.SectionTitle
import app.fortyseah.design.res.file_working
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.CardKind
import app.fortyseah.ui.ImportResult
import app.fortyseah.ui.PhoneFiles
import app.fortyseah.ui.model.NewPassphrase
import app.fortyseah.ui.rememberHalachic
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.export_explain
import app.fortyseah.ui.res.export_mismatch
import app.fortyseah.ui.res.export_passphrase
import app.fortyseah.ui.res.export_repeat
import app.fortyseah.ui.res.export_save
import app.fortyseah.ui.res.export_short
import app.fortyseah.ui.res.import_choose
import app.fortyseah.ui.res.import_done
import app.fortyseah.ui.res.import_done_minhag
import app.fortyseah.ui.res.import_explain
import app.fortyseah.ui.res.import_not_file
import app.fortyseah.ui.res.import_restore
import app.fortyseah.ui.res.import_title
import app.fortyseah.ui.res.import_too_new
import app.fortyseah.ui.res.import_wrong
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import app.fortyseah.design.res.Res as DesignRes

/**
 * The Export card: save everything as a passphrase-locked file, or restore from one. Passphrases live only in the
 * open card's fields, never stored or saved with the screen's state: `remember`, not `rememberTextFieldState`.
 */
@Composable
fun ExportChoices(
    model: AppModel,
    platform: PhoneFiles,
) {
    val passphrase = remember { TextFieldState() }
    val repeat = remember { TextFieldState() }
    val typed = NewPassphrase(passphrase.text.toString(), repeat.text.toString())

    Note(stringResource(Res.string.export_explain))
    SecretField(
        passphrase,
        stringResource(Res.string.export_passphrase),
        note = stringResource(Res.string.export_short),
        error = typed.tooShort,
        action = ImeAction.Next,
    )
    SecretField(
        repeat,
        stringResource(Res.string.export_repeat),
        // An empty note keeps its line, so the button below does not jump when a mismatch shows.
        note = if (typed.mismatch) stringResource(Res.string.export_mismatch) else "",
        error = typed.mismatch,
    )
    SaveFileButton(
        stringResource(Res.string.export_save),
        { model.records.exportName() to model.records.exportFile(typed.passphrase) },
        platform::saveFile,
        enabled = typed.ready,
    ) {
        passphrase.clearText()
        repeat.clearText()
    }

    SectionTitle(stringResource(Res.string.import_title))
    Note(stringResource(Res.string.import_explain))
    RestoreFromFile(model, platform)
}

@Composable
private fun RestoreFromFile(
    model: AppModel,
    platform: PhoneFiles,
) {
    val scope = rememberCoroutineScope()
    // The chosen file is not kept across a turn of the phone: choosing it again is quick.
    var file by remember { mutableStateOf<ByteArray?>(null) }
    val passphrase = remember { TextFieldState() }
    var result by rememberSaveable { mutableStateOf<ImportResult?>(null) }
    var working by remember { mutableStateOf(false) }

    QuietButton(stringResource(Res.string.import_choose), {
        result = null
        platform.openFile { opened -> file = opened }
    })
    if (file != null) {
        SecretField(passphrase, stringResource(Res.string.export_passphrase))
        MainButton(stringResource(Res.string.import_restore), {
            val bytes = file ?: return@MainButton
            working = true
            scope.launch {
                result = model.records.importFile(bytes, passphrase.text.toString())
                working = false
                if (result?.restored == true) {
                    file = null
                    passphrase.clearText()
                }
            }
        }, enabled = passphrase.text.isNotEmpty() && !working, afterFields = true)
    }
    if (working) Note(stringResource(DesignRes.string.file_working))
    result?.let {
        val preset = model.rememberHalachic().preset
        // Custom's name in the list says what it is too, which does not fit in a sentence.
        val name = if (preset == PresetId.CUSTOM) stringResource(CardKind.CUSTOM.title) else presetName(preset)
        Note(stringResource(importText(it), name))
    }
}

private fun importText(result: ImportResult): StringResource =
    when (result) {
        ImportResult.DONE -> Res.string.import_done
        ImportResult.DONE_WITH_ANOTHER_MINHAG -> Res.string.import_done_minhag
        ImportResult.WRONG_PASSPHRASE -> Res.string.import_wrong
        ImportResult.NOT_A_FILE -> Res.string.import_not_file
        ImportResult.TOO_NEW -> Res.string.import_too_new
    }
