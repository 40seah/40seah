package app.fortyseah.luach.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import app.fortyseah.design.parts.CardPage
import app.fortyseah.design.parts.ChoiceRow
import app.fortyseah.design.parts.IconAction
import app.fortyseah.design.parts.Section
import app.fortyseah.design.parts.askFirst
import app.fortyseah.design.res.remove
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.place_remove
import app.fortyseah.luach.ui.res.places_remove
import app.fortyseah.luach.ui.res.places_saved
import app.fortyseah.luach.ui.res.settings_place
import app.fortyseah.shell.rememberFromPhone
import app.fortyseah.zmanim.ui.place.Location
import app.fortyseah.zmanim.ui.place.LocationChoices
import app.fortyseah.zmanim.ui.place.LocationSource
import app.fortyseah.zmanim.ui.place.placeLabel
import app.fortyseah.zmanim.ui.res.where_title
import org.jetbrains.compose.resources.stringResource
import app.fortyseah.design.res.Res as DesignRes
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** The place the times are for, which closes once one is picked; with no way back it asks, as a place is needed. */
@Composable
internal fun PlacePage(
    model: LuachModel,
    onBack: (() -> Unit)?,
) = CardPage(
    stringResource(if (onBack == null) ZmanimRes.string.where_title else Res.string.settings_place),
    onBack,
) {
    val picked = onBack ?: {}
    SavedPlaces(model, picked)
    PlaceChoices(model, picked)
}

/** The cities he picked before; the one the times stay with is marked, and is the only one he cannot remove. */
@Composable
private fun SavedPlaces(
    model: LuachModel,
    onPicked: () -> Unit,
) {
    val saved = remember(model.revision) { model.savedPlaces() }
    if (saved.isEmpty()) return
    val remove =
        askFirst(
            { stringResource(Res.string.places_remove) },
            stringResource(DesignRes.string.remove),
            lines = { listOf(placeLabel(it)) },
            onConfirm = model::removePlace,
        )
    Section(stringResource(Res.string.places_saved)) {
        saved.forEach { place ->
            val name = placeLabel(place)
            val stays = model.locations.location == Location(place, LocationSource.CHOSEN)
            ChoiceRow(name, selected = stays, onClick = {
                model.pickPlace(place)
                onPicked()
            }) {
                if (!stays) IconAction(LineIcon.TRASH, stringResource(Res.string.place_remove, name), { remove(place) })
            }
        }
    }
}

/** The shared choices of a place: wherever the phone is, or a city searched for. */
@Composable
internal fun PlaceChoices(
    model: LuachModel,
    onPicked: () -> Unit,
) {
    val locations = model.locations
    LocationChoices(
        locations,
        allowed = model.rememberFromPhone(locations.location) { locations.phone.locationAllowed },
        needed = locations.needed,
        recent = emptyList(),
        onPick = {
            model.pickPlace(it)
            onPicked()
        },
        onPickCurrent = {
            model.followPhone(it)
            onPicked()
        },
    )
}
