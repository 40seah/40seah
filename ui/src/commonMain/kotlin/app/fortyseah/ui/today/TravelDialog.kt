package app.fortyseah.ui.today

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import app.fortyseah.design.parts.NoticeDialog
import app.fortyseah.design.parts.plainTerms
import app.fortyseah.design.res.ok
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.engine.facts.Caution
import app.fortyseah.engine.facts.StatusLine
import app.fortyseah.ui.model.Travel
import app.fortyseah.ui.model.zoneCity
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.moved_plain
import app.fortyseah.ui.res.moved_title
import app.fortyseah.ui.res.travel_ask
import app.fortyseah.ui.res.travel_still
import app.fortyseah.ui.res.travel_title
import app.fortyseah.ui.res.travel_update
import app.fortyseah.ui.text.statusText
import app.fortyseah.zmanim.ui.place.placeLabel
import org.jetbrains.compose.resources.stringResource
import app.fortyseah.design.res.Res as DesignRes

/** The window for [travel]: asks where she is, or tells her where her times now are for. */
@Composable
fun TravelDialog(
    travel: Travel,
    onUpdate: () -> Unit,
    onStayed: () -> Unit,
    onSeen: () -> Unit,
) = when (travel) {
    is Travel.Ask -> {
        val place = placeLabel(travel.place)
        NoticeDialog(
            title = stringResource(Res.string.travel_title),
            confirm = stringResource(Res.string.travel_update),
            onConfirm = onUpdate,
            other = stringResource(Res.string.travel_still, place),
            onOther = onStayed,
            icon = LineIcon.WARNING,
        ) { Text(stringResource(Res.string.travel_ask, zoneCity(travel.zone), place)) }
    }

    is Travel.Moved -> {
        val place = placeLabel(travel.place)
        val follows = stringResource(Res.string.moved_plain, place)
        NoticeDialog(
            title = if (travel.askRav) follows else stringResource(Res.string.moved_title, place),
            confirm = stringResource(DesignRes.string.ok),
            onConfirm = onSeen,
            icon = LineIcon.WARNING.takeIf { travel.askRav },
        ) {
            val sooner = StatusLine.Cautioned(Caution.SEVEN_DAYS_END_SOONER_HERE)
            Text(if (travel.askRav) plainTerms(statusText(sooner, travel.place)) else follows)
        }
    }
}
