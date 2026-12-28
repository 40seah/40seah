package app.fortyseah.zmanim.ui.place

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import app.fortyseah.design.parts.ChoiceRow
import app.fortyseah.design.parts.FoundRows
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.OutlineButton
import app.fortyseah.design.parts.SearchField
import app.fortyseah.design.parts.Section
import app.fortyseah.design.theme.Space
import app.fortyseah.places.Place
import app.fortyseah.places.PlaceMatch
import app.fortyseah.zmanim.ui.res.Res
import app.fortyseah.zmanim.ui.res.location_allow
import app.fortyseah.zmanim.ui.res.location_default
import app.fortyseah.zmanim.ui.res.location_last_known
import app.fortyseah.zmanim.ui.res.location_recent
import app.fortyseah.zmanim.ui.res.location_recommended
import app.fortyseah.zmanim.ui.res.place_current
import app.fortyseah.zmanim.ui.res.place_search_hint
import app.fortyseah.zmanim.ui.res.place_search_none
import app.fortyseah.zmanim.ui.res.place_use_current
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Where a [Location] came from: she picked it, or the phone found it. */
enum class LocationSource(
    val title: StringResource,
    /** The setting a place from here is kept in. */
    val setting: PlaceSetting,
) {
    CHOSEN(Res.string.location_default, PlaceSetting.HOME_PLACE),
    PHONE(Res.string.location_last_known, PlaceSetting.LAST_PLACE),
}

/** Where she is, as last known. */
data class Location(
    val place: Place,
    val source: LocationSource,
)

/**
 * A place to pick, the same page in every app: with the kept one when [needed] or [showsAnotherCity]. [allowed] is
 * whether the phone's location may be read; its place is picked once it arrives, by [onPickCurrent], unless
 * [takesPhonesPlace] is off.
 */
@Composable
fun LocationChoices(
    locations: LocationKeeper,
    allowed: Boolean,
    needed: Boolean,
    recent: List<Place>,
    onPick: (Place) -> Unit,
    onPickCurrent: (Place) -> Unit = onPick,
    takesPhonesPlace: Boolean = true,
    showsAnotherCity: Boolean = false,
) {
    val location = locations.location
    // Not while the travel question is open, as she may have left it.
    val current =
        location
            ?.takeIf { it.source == LocationSource.PHONE && allowed && !needed }
            ?.place
            .takeUnless { locations.travel is Travel.Ask }
    val kept = location?.takeIf { needed || (showsAnotherCity && it.place != current) }
    val focus = LocalFocusManager.current
    val pick = { place: Place ->
        focus.clearFocus()
        onPick(place)
    }
    // What the phone reports after her tap is taken whatever it is.
    var foundAtTap by rememberSaveable { mutableStateOf<Int?>(null) }
    val reported = locations.lastFound.takeIf { foundAtTap != null && foundAtTap != locations.timesFound }
    val useCurrent =
        pickOnceFound(
            (current ?: reported).takeIf { allowed },
            onRequestLocation = {
                foundAtTap = locations.timesFound
                locations.phone.requestLocation()
            },
            onPick = {
                focus.clearFocus()
                onPickCurrent(it)
            },
        )
    if (locations.phone.locationOff(allowed)) {
        Note(stringResource(Res.string.location_recommended))
        OutlineButton(
            stringResource(Res.string.location_allow),
            if (takesPhonesPlace) useCurrent else locations.phone::requestLocation,
            Modifier.fillMaxWidth().padding(vertical = Space.Medium),
        )
    }
    if (kept != null) PlaceRows(kept.source.title, listOf(kept.place), pick)
    PlaceSearch(locations::search, pick, current, locations.followsPhone, useCurrent.takeIf { allowed })
    val others = recent - setOfNotNull(kept?.place)
    if (others.isNotEmpty()) PlaceRows(Res.string.location_recent, others, pick)
}

/** [places] to pick from, under [title]. */
@Composable
private fun PlaceRows(
    title: StringResource,
    places: List<Place>,
    onPick: (Place) -> Unit,
) = Section(stringResource(title)) {
    places.forEach { ListRow(placeLabel(it), onClick = { onPick(it) }, opens = false) }
}

/**
 * A call that picks [currentPlace]: at once when it is known, else it asks the phone and picks the place once it
 * arrives. The wait is saved, to last through a trip to the phone's Settings.
 */
@Composable
private fun pickOnceFound(
    currentPlace: Place?,
    onRequestLocation: () -> Unit,
    onPick: (Place) -> Unit,
): () -> Unit {
    var asked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(currentPlace, asked) {
        if (asked && currentPlace != null) {
            asked = false
            onPick(currentPlace)
        }
    }
    return {
        asked = true
        if (currentPlace == null) onRequestLocation()
    }
}

/**
 * Searches as the user types, through [search]; [onUseCurrent] adds a row above it that names [currentPlace], marked
 * where the times [follow] it, unless an app never says so.
 */
@Composable
private fun PlaceSearch(
    search: suspend (String) -> List<PlaceMatch>,
    onPick: (Place) -> Unit,
    currentPlace: Place?,
    follow: Boolean?,
    onUseCurrent: (() -> Unit)?,
) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<PlaceMatch>?>(null) }
    LaunchedEffect(query) {
        if (query.isBlank()) {
            results = null
        } else {
            delay(SEARCH_DELAY_MS)
            results = search(query)
        }
    }

    Column(Modifier.fillMaxWidth()) {
        if (onUseCurrent != null) {
            Section(null) {
                val name = stringResource(Res.string.place_use_current)
                val at = currentPlace?.let { placeName(it) }
                if (follow == null) {
                    ListRow(name, detail = at, opens = false, onClick = onUseCurrent)
                } else {
                    ChoiceRow(name, selected = follow, onUseCurrent, note = at)
                }
            }
        }
        SearchField(query, stringResource(Res.string.place_search_hint)) { query = it }
        results?.let { found ->
            FoundRows(found, stringResource(Res.string.place_search_none)) {
                ListRow(placeName(it.place), detail = it.detail, opens = false, onClick = { onPick(it.place) })
            }
        }
    }
}

/** A place's name, or "Current location" while its name is not known yet. */
@Composable
fun placeName(place: Place): String = place.label ?: stringResource(Res.string.place_current)

/** A place on screen: its name, or its coordinates when it has none and is not the [current] one. */
@Composable
fun placeLabel(
    place: Place,
    current: Place? = null,
): String =
    if (place.label == null && place != current) {
        "${(place.latitude * 100).toInt() / 100.0}, ${(place.longitude * 100).toInt() / 100.0}"
    } else {
        placeName(place)
    }

private const val SEARCH_DELAY_MS = 250L
