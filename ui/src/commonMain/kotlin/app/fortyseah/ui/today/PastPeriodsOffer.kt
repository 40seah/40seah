package app.fortyseah.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.fortyseah.ui.parts.QuietButton
import app.fortyseah.ui.parts.RowsCard
import app.fortyseah.ui.parts.TitledNote
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.offer_past_add
import app.fortyseah.ui.res.offer_past_body
import app.fortyseah.ui.res.offer_past_dismiss
import app.fortyseah.ui.res.offer_past_title
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.theme.color
import org.jetbrains.compose.resources.stringResource

/** The card at the top of Today asking for past start dates, once, after the first run. */
@Composable
fun PastPeriodsOffer(
    onAdd: () -> Unit,
    onDismiss: () -> Unit,
) {
    Box(Modifier.padding(horizontal = Space.Page)) {
        RowsCard {
            TitledNote(stringResource(Res.string.offer_past_title), stringResource(Res.string.offer_past_body)) {
                // Where both do not fit across, Not now goes under Add rather than squeeze to a letter a line.
                FlowRow(
                    Modifier.fillMaxWidth().padding(horizontal = Space.Small),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val add = stringResource(Res.string.offer_past_add)
                    QuietButton(add, onAdd, tint = color(LocalPalette.current.accentText))
                    QuietButton(stringResource(Res.string.offer_past_dismiss), onDismiss)
                }
            }
        }
    }
}
