package app.fortyseah.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.fortyseah.design.parts.QuietButton
import app.fortyseah.design.parts.RowsCard
import app.fortyseah.design.parts.TitledNote
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.color
import app.fortyseah.shell.res.offer_dismiss
import app.fortyseah.ui.model.Offer
import org.jetbrains.compose.resources.stringResource
import app.fortyseah.shell.res.Res as ShellRes

/** The card at the top of Today with an [offer] to take or leave. */
@Composable
fun OfferCard(
    offer: Offer,
    onTake: () -> Unit,
    onDismiss: () -> Unit,
) = TopCard(stringResource(offer.title), stringResource(offer.body)) {
    CardAnswer(stringResource(offer.take), onTake)
    QuietButton(stringResource(ShellRes.string.offer_dismiss), onDismiss)
}

/** A button that answers an [AnswerCard], in the accent color, beside the plain one that puts it off. */
@Composable
internal fun CardAnswer(
    text: String,
    onTap: () -> Unit,
) = QuietButton(text, onTap, tint = color(LocalPalette.current.accentText))

/** The one card at the top of Today, an [AnswerCard] in the page's margins. */
@Composable
internal fun TopCard(
    title: String,
    body: String,
    buttons: @Composable () -> Unit,
) {
    Box(Modifier.padding(horizontal = Space.Page)) { AnswerCard(title, body, buttons) }
}

/** A card that asks something: [title] and [body] over its [buttons]. */
@Composable
internal fun AnswerCard(
    title: String,
    body: String,
    buttons: @Composable () -> Unit,
) {
    RowsCard {
        TitledNote(title, body) {
            // Those that do not fit across go under the others rather than squeeze to a letter a line.
            FlowRow(
                Modifier.fillMaxWidth().padding(horizontal = Space.Small),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) { buttons() }
        }
    }
}
