package app.fortyseah.ui.today

import androidx.compose.runtime.Composable
import app.fortyseah.data.StoredEntry
import app.fortyseah.design.parts.QuietButton
import app.fortyseah.design.text.dayMonthText
import app.fortyseah.engine.facts.AnswerPreview
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.places.Place
import app.fortyseah.ui.entry.askAnswer
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.old_shailah_body
import app.fortyseah.ui.res.old_shailah_title
import app.fortyseah.ui.res.old_shailah_waiting
import app.fortyseah.ui.text.answerName
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/** The card at the top of Today that asks once about an [old] shailah, [asked] on a date, that keeps her apart. */
@Composable
fun OldShailahCard(
    old: StoredEntry,
    asked: LocalDate,
    preview: (String, ShailahOutcome) -> AnswerPreview?,
    onAnswer: (String, ShailahOutcome) -> Unit,
    onStillWaiting: () -> Unit,
    /** Where [preview] works out its times. */
    here: Place,
) {
    val answers = listOf(ShailahOutcome.CONTINUE, ShailahOutcome.NIDDAH)
    val asks = answers.associateWith { askAnswer(it, preview, onAnswer, here) }
    TopCard(
        stringResource(Res.string.old_shailah_title),
        stringResource(Res.string.old_shailah_body, dayMonthText(asked)),
    ) {
        asks.forEach { (outcome, ask) -> CardAnswer(answerName(outcome), { ask(old) }) }
        QuietButton(stringResource(Res.string.old_shailah_waiting), onStillWaiting)
    }
}
