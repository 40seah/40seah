package app.fortyseah.ui.place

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
import androidx.compose.ui.text.input.ImeAction
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.place.PlaceMatch
import app.fortyseah.ui.parts.LineField
import app.fortyseah.ui.parts.ListRow
import app.fortyseah.ui.parts.Note
import app.fortyseah.ui.parts.OutlineButton
import app.fortyseah.ui.parts.RowsCard
import app.fortyseah.ui.parts.Section
import app.fortyseah.ui.theme.Space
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
    /** The settings row its place is kept in. */
    val key: String,
    val title: StringResource,
) {
    CHOSEN("home-place", Res.string.location_default),
    PHONE("last-place", Res.string.location_last_known),
}

/** Where she is, as last known. */
data class Location(
    val place: Place,
    val source: LocationSource,
)

/** What the phone can say of where it is. */
class PhoneLocation(
    /** Whether it could be asked, and is not allowed. */
    val off: Boolean,
    /** Whether the app may read it now. */
    val allowed: Boolean,
    /** Where it is, if known to be there still. */
    val current: Place?,
    /** The place it last reported, and how many times it has reported one. */
    val lastFound: Place?,
    val timesFound: Int,
    val request: () -> Unit,
)

/**
 * A place to pick, the same on every page and in every app that asks for one, with [kept] to go back to. The phone's
 * place is picked once it arrives, unless [takesPhonesPlace] is off.
 */
@Composable
fun LocationChoices(
    phone: PhoneLocation,
    search: suspend (String) -> List<PlaceMatch>,
    recent: List<Place>,
    onPick: (Place) -> Unit,
    kept: Location? = null,
    takesPhonesPlace: Boolean = true,
) {
    val focus = LocalFocusManager.current
    val pick = { place: Place ->
        focus.clearFocus()
        onPick(place)
    }
    // What the phone reports after her tap is taken whatever it is.
    var foundAtTap by rememberSaveable { mutableStateOf<Int?>(null) }
    val reported = phone.lastFound.takeIf { foundAtTap != null && foundAtTap != phone.timesFound }
    val useCurrent =
        pickOnceFound(
            (phone.current ?: reported).takeIf { phone.allowed },
            onRequestLocation = {
                foundAtTap = phone.timesFound
                phone.request()
            },
            onPick = pick,
        )
    if (phone.off) {
        Note(stringResource(Res.string.location_recommended))
        OutlineButton(
            stringResource(Res.string.location_allow),
            if (takesPhonesPlace) useCurrent else phone.request,
            Modifier.fillMaxWidth().padding(vertical = Space.Medium),
        )
    }
    if (kept != null) PlaceRows(kept.source.title, listOf(kept.place), pick)
    PlaceSearch(search, pick, phone.current, useCurrent.takeIf { phone.allowed })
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

/** Searches as the user types, through [search]; [onUseCurrent] adds a row above it that names [currentPlace]. */
@Composable
private fun PlaceSearch(
    search: suspend (String) -> List<PlaceMatch>,
    onPick: (Place) -> Unit,
    currentPlace: Place?,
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
                ListRow(
                    stringResource(Res.string.place_use_current),
                    detail = currentPlace?.let { placeName(it) },
                    opens = false,
                    onClick = onUseCurrent,
                )
            }
        }
        LineField(query, stringResource(Res.string.place_search_hint), action = ImeAction.Search) { query = it }
        val found = results
        if (found != null && found.isEmpty()) Note(stringResource(Res.string.place_search_none))
        if (!found.isNullOrEmpty()) {
            RowsCard {
                found.forEach {
                    ListRow(
                        placeName(it.place),
                        detail = it.detail,
                        opens = false,
                        onClick = { onPick(it.place) },
                    )
                }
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
