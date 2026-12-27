package app.fortyseah.ui.today

import androidx.compose.runtime.Composable
import app.fortyseah.data.StoredEntry
import app.fortyseah.design.parts.QuietButton
import app.fortyseah.design.text.dayMonthText
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.color
import app.fortyseah.engine.facts.TodayView
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.places.Place
import app.fortyseah.ui.entry.askNiddah
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.old_shailah_body
import app.fortyseah.ui.res.old_shailah_title
import app.fortyseah.ui.res.old_shailah_waiting
import app.fortyseah.ui.text.answerName
import org.jetbrains.compose.resources.stringResource

/** The card at the top of Today that asks once about an [old] shailah that keeps her apart since an update. */
@Composable
fun OldShailahCard(
    old: StoredEntry,
    preview: (String, ShailahOutcome) -> TodayView?,
    onAnswer: (String, ShailahOutcome) -> Unit,
    onStillWaiting: () -> Unit,
    /** Where [preview] works out its times. */
    here: Place,
) {
    val confirmNiddah = askNiddah(preview, onAnswer, here)
    TopCard(
        stringResource(Res.string.old_shailah_title),
        stringResource(Res.string.old_shailah_body, dayMonthText(old.date)),
    ) {
        val tint = color(LocalPalette.current.accentText)
        QuietButton(answerName(ShailahOutcome.CONTINUE), { onAnswer(old.id, ShailahOutcome.CONTINUE) }, tint = tint)
        QuietButton(answerName(ShailahOutcome.NIDDAH), { confirmNiddah(old) }, tint = tint)
        QuietButton(stringResource(Res.string.old_shailah_waiting), onStillWaiting)
    }
}
