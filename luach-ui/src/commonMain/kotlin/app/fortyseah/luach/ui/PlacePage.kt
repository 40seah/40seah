package app.fortyseah.luach.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalWindowInfo
import app.fortyseah.design.parts.CardPage
import app.fortyseah.design.parts.ChoiceRow
import app.fortyseah.design.parts.IconAction
import app.fortyseah.design.parts.Section
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.place_remove
import app.fortyseah.luach.ui.res.places_saved
import app.fortyseah.places.Place
import app.fortyseah.zmanim.ui.place.LocationChoices
import app.fortyseah.zmanim.ui.place.placeLabel
import app.fortyseah.zmanim.ui.res.where_title
import org.jetbrains.compose.resources.stringResource
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** "Where are you?", which closes once a place is picked. */
@Composable
internal fun PlacePage(
    model: LuachModel,
    onBack: (() -> Unit)?,
) = CardPage(stringResource(ZmanimRes.string.where_title), onBack) {
    SavedPlaces(model) {
        model.pickPlace(it)
        onBack?.invoke()
    }
    PlaceChoices(model) {
        model.pickPlace(it)
        onBack?.invoke()
    }
}

/** The cities he picked before, the one the times are for marked. */
@Composable
private fun SavedPlaces(
    model: LuachModel,
    onPick: (Place) -> Unit,
) {
    val saved = remember(model.revision) { model.savedPlaces() }
    if (saved.isEmpty()) return
    Section(stringResource(Res.string.places_saved)) {
        saved.forEach { place ->
            val name = placeLabel(place)
            ChoiceRow(name, selected = place == model.locations.place, onClick = { onPick(place) }) {
                IconAction(LineIcon.TRASH, stringResource(Res.string.place_remove, name), { model.removePlace(place) })
            }
        }
    }
}

/** The shared choices of a place: the phone's own, or a city searched for. */
@Composable
internal fun PlaceChoices(
    model: LuachModel,
    onPick: (Place) -> Unit,
) {
    val locations = model.locations
    // Asked again on the way back from the phone's prompt or its settings, or once it finds him.
    val focused = LocalWindowInfo.current.isWindowFocused
    LocationChoices(
        locations,
        allowed =
            remember(model.revision, locations.location, model.inFront, focused) { locations.phone.locationAllowed },
        needed = locations.needed,
        recent = emptyList(),
        onPick = onPick,
    )
}
