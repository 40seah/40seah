package app.fortyseah.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.fortyseah.ui.parts.Note
import app.fortyseah.ui.parts.QuietButton
import app.fortyseah.ui.parts.RowsCard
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
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    Column(modifier.padding(horizontal = Space.Page)) {
        RowsCard {
            Column(Modifier.padding(vertical = Space.Small)) {
                Text(
                    stringResource(Res.string.offer_past_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = color(p.text),
                    modifier = Modifier.padding(horizontal = Space.Large, vertical = Space.Small),
                )
                Note(stringResource(Res.string.offer_past_body))
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = Space.Small),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    QuietButton(stringResource(Res.string.offer_past_add), onAdd, tint = color(p.accent))
                    QuietButton(stringResource(Res.string.offer_past_dismiss), onDismiss)
                }
            }
        }
    }
}
