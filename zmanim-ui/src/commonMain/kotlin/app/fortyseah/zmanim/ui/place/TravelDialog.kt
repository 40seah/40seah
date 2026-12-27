package app.fortyseah.zmanim.ui.place

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import app.fortyseah.design.parts.NoticeDialog
import app.fortyseah.design.res.ok
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.zmanim.ui.res.Res
import app.fortyseah.zmanim.ui.res.moved_plain
import app.fortyseah.zmanim.ui.res.moved_title
import app.fortyseah.zmanim.ui.res.travel_ask
import app.fortyseah.zmanim.ui.res.travel_still
import app.fortyseah.zmanim.ui.res.travel_title
import app.fortyseah.zmanim.ui.res.travel_update
import org.jetbrains.compose.resources.stringResource
import app.fortyseah.design.res.Res as DesignRes

/**
 * The window for [travel]: asks where she is, or tells her where her times now are for, with the app's own [caution] when
 * there is one.
 */
@Composable
fun TravelDialog(
    travel: Travel,
    caution: @Composable (Travel.Moved) -> Unit,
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
            title = if (travel.cautioned) follows else stringResource(Res.string.moved_title, place),
            confirm = stringResource(DesignRes.string.ok),
            onConfirm = onSeen,
            icon = LineIcon.WARNING.takeIf { travel.cautioned },
        ) {
            if (travel.cautioned) caution(travel) else Text(follows)
        }
    }
}
