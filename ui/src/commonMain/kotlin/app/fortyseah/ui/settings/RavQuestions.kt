package app.fortyseah.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.fortyseah.design.parts.ChoiceDialog
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.parts.Section
import app.fortyseah.design.parts.askFirst
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.RAV_EACH_TIME
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.CardKind
import app.fortyseah.ui.model.changedByRav
import app.fortyseah.ui.rememberHalachic
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.rav_answered
import app.fortyseah.ui.res.rav_changed
import app.fortyseah.ui.res.rav_note
import app.fortyseah.ui.res.rav_open
import app.fortyseah.ui.res.rav_take_back_confirm
import app.fortyseah.ui.res.rav_take_back_text
import app.fortyseah.ui.res.rav_take_back_title
import org.jetbrains.compose.resources.stringResource

/**
 * The questions her rav is to be asked each time that the notices raise up to now, each opening the dialog for his
 * answer, then all his answers, each taken back on a tap; with the last of them the page goes too (ADR 0162).
 */
@Composable
internal fun RavQuestionsPage(model: AppModel) {
    val settings = model.rememberHalachic()
    val answers = settings.ravAnswers
    val raised = remember(model.revision) { model.calendar.ravQuestions() }
    var asking by remember { mutableStateOf<RavQuestion?>(null) }
    val takeBack =
        askFirst<RavQuestion>(
            { stringResource(Res.string.rav_take_back_title) },
            stringResource(Res.string.rav_take_back_confirm),
            { listOf(stringResource(Res.string.rav_take_back_text)) },
        ) { model.settings.answerRav(it, null) }
    // The last answer may also be taken back on the other phone of a couple who share.
    val offered = model.offers(CardKind.RAV)
    LaunchedEffect(offered) { if (!offered) model.pages.closeCard(CardKind.RAV) }
    if (raised.isNotEmpty()) {
        Section(stringResource(Res.string.rav_open)) {
            raised.forEach { q -> ListRow(questionTitle(q), onClick = { asking = q }) }
        }
    }
    if (answers.isNotEmpty()) {
        Section(stringResource(Res.string.rav_answered)) {
            answers.forEach { (q, answer) ->
                ListRow(
                    questionTitle(q),
                    detail = ravChangedMark(q, settings),
                    value = answerLabel(answer),
                    onClick = { takeBack(q) },
                )
            }
        }
    }
    asking?.let { q ->
        RavAnswerDialog(q) { answer ->
            asking = null
            answer?.let { model.settings.answerRav(q, it) }
        }
    }
}

/** Her rav's answer to [question], from what he may answer; that he is asked each time is marked, as it is now. */
@Composable
private fun RavAnswerDialog(
    question: RavQuestion,
    onDone: (String?) -> Unit,
) = ChoiceDialog(
    questionTitle(question),
    SettingsCodec.answersTo(question).map { it to answerLabel(it) },
    RAV_EACH_TIME,
    note = stringResource(Res.string.rav_note),
    onDone = onDone,
)

@Composable
private fun questionTitle(question: RavQuestion): String = stringResource(ravQuestionTitle(question))

/** An answer's label: `rav_answer_<answer>` for that the app's way stands or he is asked each time, else its option's. */
@Composable
private fun answerLabel(answer: String): String =
    stringResource(textNamedOrNull("rav_answer_$answer") ?: optionLabel(answer))

/** "Changed by your rav's answer", where his answer to [question] changed its rule; else null. */
@Composable
internal fun ravChangedMark(
    question: RavQuestion?,
    settings: HalachicSettings,
): String? = stringResource(Res.string.rav_changed).takeIf { question != null && changedByRav(question, settings) }
