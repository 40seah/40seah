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
import app.fortyseah.ui.model.Offer
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.offer_dismiss
import org.jetbrains.compose.resources.stringResource

/** The card at the top of Today with an [offer] to take or leave. */
@Composable
fun OfferCard(
    offer: Offer,
    onTake: () -> Unit,
    onDismiss: () -> Unit,
) {
    Box(Modifier.padding(horizontal = Space.Page)) {
        RowsCard {
            TitledNote(stringResource(offer.title), stringResource(offer.body)) {
                // Where both do not fit across, Not now goes under the other rather than squeeze to a letter a line.
                FlowRow(
                    Modifier.fillMaxWidth().padding(horizontal = Space.Small),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    QuietButton(stringResource(offer.take), onTake, tint = color(LocalPalette.current.accentText))
                    QuietButton(stringResource(Res.string.offer_dismiss), onDismiss)
                }
            }
        }
    }
}
