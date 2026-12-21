package app.fortyseah.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.MissingBedikah
import app.fortyseah.engine.rules.RAV_NOTED
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.parts.ChoiceDialog
import app.fortyseah.ui.parts.ListRow
import app.fortyseah.ui.parts.Note
import app.fortyseah.ui.parts.Section
import app.fortyseah.ui.parts.askFirst
import app.fortyseah.ui.rememberHalachic
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.missing_bedikah_checked
import app.fortyseah.ui.res.missing_bedikah_missed
import app.fortyseah.ui.res.missing_bedikah_note
import app.fortyseah.ui.res.missing_bedikah_title
import app.fortyseah.ui.res.rav_answer_note
import app.fortyseah.ui.res.rav_answered
import app.fortyseah.ui.res.rav_changed
import app.fortyseah.ui.res.rav_none
import app.fortyseah.ui.res.rav_noted
import app.fortyseah.ui.res.rav_open
import app.fortyseah.ui.res.rav_take_back_confirm
import app.fortyseah.ui.res.rav_take_back_text
import app.fortyseah.ui.res.rav_take_back_title
import org.jetbrains.compose.resources.stringResource

/**
 * The questions for her rav (ADR 0087): those the notices around now raise, each opening the dialog for his answer,
 * then his answers so far, each marked and taken back on a tap.
 */
@Composable
internal fun RavQuestionsPage(model: AppModel) {
    val settings = model.rememberHalachic()
    val open = remember(model.revision) { model.ravQuestions() }
    var asking by remember { mutableStateOf<RavQuestion?>(null) }
    val takeBack =
        askFirst<RavQuestion>(
            stringResource(Res.string.rav_take_back_title),
            stringResource(Res.string.rav_take_back_confirm),
            { listOf(stringResource(Res.string.rav_take_back_text)) },
        ) { model.answerRav(it, null) }
    if (open.isEmpty() && settings.ravAnswers.isEmpty()) Note(stringResource(Res.string.rav_none))
    if (open.isNotEmpty()) {
        Section(stringResource(Res.string.rav_open)) {
            open.forEach { q -> ListRow(questionTitle(q), onClick = { asking = q }) }
        }
    }
    if (settings.ravAnswers.isNotEmpty()) {
        Section(stringResource(Res.string.rav_answered)) {
            settings.ravAnswers.forEach { (q, answer) ->
                ListRow(
                    questionTitle(q),
                    detail = stringResource(Res.string.rav_changed),
                    value = answerLabel(answer),
                    onClick = { takeBack(q) },
                )
            }
        }
    }
    asking?.let { q ->
        RavAnswerDialog(q, settings) { answer ->
            asking = null
            answer?.let { model.answerRav(q, it) }
        }
    }
}

/** Her rav's answer to [question]: an option of its rule, the stricter one first chosen, or that the app's way stands. */
@Composable
private fun RavAnswerDialog(
    question: RavQuestion,
    settings: HalachicSettings,
    onDone: (String?) -> Unit,
) {
    val rule = SettingsCodec.ruleFor(question)
    ChoiceDialog(
        questionTitle(question),
        (rule?.options ?: listOf(RAV_NOTED)).map { it to answerLabel(it) },
        rule?.value(settings) ?: RAV_NOTED,
        note = stringResource(Res.string.rav_answer_note),
        onDone = onDone,
    )
}

/** Asks whether she checked on a day of the seven days with no bedikah recorded; null when she does not answer. */
@Composable
fun MissingBedikahDialog(
    missing: MissingBedikah,
    onDone: (Boolean?) -> Unit,
) = ChoiceDialog<Boolean?>(
    stringResource(Res.string.missing_bedikah_title, missing.day),
    listOf(
        true to stringResource(Res.string.missing_bedikah_checked),
        false to stringResource(Res.string.missing_bedikah_missed),
    ),
    null,
    note = stringResource(Res.string.missing_bedikah_note),
    onDone = onDone,
)

@Composable
private fun questionTitle(question: RavQuestion): String = stringResource(ravQuestionTitle(question))

/** An answer's label: its option's, or that the app's way stands. */
@Composable
private fun answerLabel(answer: String): String =
    stringResource(if (answer == RAV_NOTED) Res.string.rav_noted else optionLabel(answer))
