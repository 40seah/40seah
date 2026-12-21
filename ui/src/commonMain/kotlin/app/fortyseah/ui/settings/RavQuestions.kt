package app.fortyseah.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.RAV_EACH_TIME
import app.fortyseah.engine.rules.RAV_NOTED
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.model.answerInForce
import app.fortyseah.ui.model.changedByRav
import app.fortyseah.ui.model.ravPage
import app.fortyseah.ui.parts.ChoiceDialog
import app.fortyseah.ui.parts.ListRow
import app.fortyseah.ui.parts.Section
import app.fortyseah.ui.parts.askFirst
import app.fortyseah.ui.rememberHalachic
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.rav_answer_note
import app.fortyseah.ui.res.rav_answered
import app.fortyseah.ui.res.rav_changed
import app.fortyseah.ui.res.rav_open
import app.fortyseah.ui.res.rav_other
import app.fortyseah.ui.res.rav_take_back_confirm
import app.fortyseah.ui.res.rav_take_back_text
import app.fortyseah.ui.res.rav_take_back_title
import org.jetbrains.compose.resources.stringResource

/**
 * The questions for her rav (ADR 0087): those the notices raise up to now, then every other one still open,
 * each opening the dialog for his answer, then his answers, each marked and taken back on a tap.
 */
@Composable
internal fun RavQuestionsPage(model: AppModel) {
    val settings = model.rememberHalachic()
    val page = remember(model.revision) { ravPage(model.ravQuestions(), settings) }
    var asking by remember { mutableStateOf<RavQuestion?>(null) }
    val takeBack =
        askFirst<RavQuestion>(
            stringResource(Res.string.rav_take_back_title),
            stringResource(Res.string.rav_take_back_confirm),
            { listOf(stringResource(Res.string.rav_take_back_text)) },
        ) { model.answerRav(it, null) }
    listOf(Res.string.rav_open to page.raised, Res.string.rav_other to page.others).forEach { (title, questions) ->
        if (questions.isNotEmpty()) {
            Section(stringResource(title)) {
                questions.forEach { q -> ListRow(questionTitle(q), onClick = { asking = q }) }
            }
        }
    }
    if (page.answered.isNotEmpty()) {
        Section(stringResource(Res.string.rav_answered)) {
            page.answered.forEach { (q, answer) ->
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
        RavAnswerDialog(q, settings) { answer ->
            asking = null
            answer?.let { model.answerRav(q, it) }
        }
    }
}

/** Her rav's answer to [question], from what he may answer; the one in force now is marked. */
@Composable
private fun RavAnswerDialog(
    question: RavQuestion,
    settings: HalachicSettings,
    onDone: (String?) -> Unit,
) = ChoiceDialog(
    questionTitle(question),
    SettingsCodec.answersTo(question).map { it to answerLabel(it) },
    answerInForce(question, settings),
    note = stringResource(Res.string.rav_answer_note),
    onDone = onDone,
)

@Composable
private fun questionTitle(question: RavQuestion): String = stringResource(ravQuestionTitle(question))

/** An answer's label: its option's, or `rav_answer_<answer>` for that the app's way stands or he is asked each time. */
@Composable
private fun answerLabel(answer: String): String =
    stringResource(
        if (answer in
            RAV_ANSWERS
        ) {
            textNamed("rav_answer_${answer.replace('-', '_')}")
        } else {
            optionLabel(answer)
        },
    )

private val RAV_ANSWERS = setOf(RAV_NOTED, RAV_EACH_TIME)

/** "Changed by your rav's answer", where his answer to [question] changed its rule; else null. */
@Composable
internal fun ravChangedMark(
    question: RavQuestion?,
    settings: HalachicSettings,
): String? = stringResource(Res.string.rav_changed).takeIf { question != null && changedByRav(question, settings) }
