package app.fortyseah.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import app.fortyseah.design.parts.CardPage
import app.fortyseah.design.parts.ListRow
import app.fortyseah.places.Place
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.CardKind
import app.fortyseah.ui.rememberFromPhone
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.where_title
import app.fortyseah.ui.res.where_title_then
import app.fortyseah.zmanim.ui.place.Location
import app.fortyseah.zmanim.ui.place.LocationChoices
import app.fortyseah.zmanim.ui.place.placeLabel
import org.jetbrains.compose.resources.stringResource

/**
 * [LocationChoices] from what the app knows: "Where are you?" and every other page that asks for a city. One already
 * [showsAnotherCity] offers the way back to her own place.
 */
@Composable
fun WhereChoices(
    model: AppModel,
    takesPhonesPlace: Boolean = true,
    showsAnotherCity: Boolean = false,
    onPick: (Place) -> Unit,
) = LocationChoices(
    model.locations,
    model.rememberLocationAllowed(),
    model.ownPlaceNeeded,
    recent = remember(model.revision) { model.recentPlaces() },
    onPick = onPick,
    takesPhonesPlace = takesPhonesPlace,
    showsAnotherCity = showsAnotherCity,
)

/** [WhereChoices] for one entry: the draft on the entry screen, or else the one the confirmation window shows. */
@Composable
internal fun EntryPlacePage(
    model: AppModel,
    onBack: () -> Unit,
) {
    // Read once, so the page keeps its title while it slides away after a pick.
    val draft = remember { model.entry.draft }
    val forNow = remember { draft?.let(model::isForNow) ?: model.confirmingIsForNow }
    CardPage(stringResource(if (forNow) Res.string.where_title else Res.string.where_title_then), onBack) {
        WhereChoices(model, takesPhonesPlace = forNow) {
            if (draft != null) model.pickPlace(it) else model.correctPlace(it)
            onBack()
        }
    }
}

/** Whether the phone offers location and it is not allowed. */
@Composable
internal fun AppModel.rememberLocationOff(): Boolean = locations.phone.canRequestLocation && !rememberLocationAllowed()

@Composable
private fun AppModel.rememberLocationAllowed(): Boolean = rememberFromPhone { locations.phone.locationAllowed }

/** What the row to "Where are you?" is called: how the place is known. */
internal val Location.rowTitle get() = source.title

/** The location kept, under its [rowTitle]; [onClick] opens "Where are you?". */
@Composable
internal fun LocationRow(
    model: AppModel,
    onClick: () -> Unit,
) {
    val location = model.locations.location ?: return
    ListRow(
        stringResource(location.rowTitle),
        icon = CardKind.WHERE.icon,
        value = placeLabel(location.place),
        onClick = onClick,
    )
}
