package app.fortyseah.ui.place

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.place.PlaceMatch
import app.fortyseah.ui.parts.LineField
import app.fortyseah.ui.parts.ListRow
import app.fortyseah.ui.parts.Note
import app.fortyseah.ui.parts.RowsCard
import app.fortyseah.ui.parts.Section
import app.fortyseah.zmanim.ui.res.Res
import app.fortyseah.zmanim.ui.res.place_current
import app.fortyseah.zmanim.ui.res.place_search_hint
import app.fortyseah.zmanim.ui.res.place_search_none
import app.fortyseah.zmanim.ui.res.place_use_current
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/**
 * A call that picks [currentPlace]: at once when it is known, else it asks the phone and picks the place once it
 * arrives. The wait is saved, to last through a trip to the phone's Settings.
 */
@Composable
fun pickOnceFound(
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
fun PlaceSearch(
    search: suspend (String) -> List<PlaceMatch>,
    onPick: (Place) -> Unit,
    modifier: Modifier = Modifier,
    currentPlace: Place? = null,
    onUseCurrent: (() -> Unit)? = null,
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

    Column(modifier.fillMaxWidth()) {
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

/** The one name a place has on screen: its label, its coordinates with none, or "Current location" as [current]. */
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
