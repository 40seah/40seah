package app.fortyseah.ui.place

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.place.PlaceMatch
import app.fortyseah.ui.parts.LineField
import app.fortyseah.ui.parts.ListRow
import app.fortyseah.ui.parts.Note
import app.fortyseah.ui.parts.RowsCard
import app.fortyseah.zmanim.ui.res.Res
import app.fortyseah.zmanim.ui.res.place_current
import app.fortyseah.zmanim.ui.res.place_search_hint
import app.fortyseah.zmanim.ui.res.place_search_none
import app.fortyseah.zmanim.ui.res.place_use_current
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/** Searches as the user types, through [search]. */
@Composable
fun PlaceSearch(
    search: suspend (String) -> List<PlaceMatch>,
    currentPlace: Place?,
    canRequestLocation: Boolean,
    onRequestLocation: () -> Unit,
    onPick: (Place) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<PlaceMatch>?>(null) }
    var asked by remember { mutableStateOf(false) }
    LaunchedEffect(query) {
        if (query.isBlank()) {
            results = null
        } else {
            delay(SEARCH_DELAY_MS)
            results = search(query)
        }
    }
    // Use current location asks for a fix; the place is picked once it arrives.
    LaunchedEffect(currentPlace, asked) {
        if (asked && currentPlace != null) {
            asked = false
            onPick(currentPlace)
        }
    }

    Column(modifier.fillMaxWidth()) {
        if (currentPlace != null || canRequestLocation) {
            RowsCard {
                ListRow(
                    stringResource(Res.string.place_use_current),
                    detail = currentPlace?.let { placeName(it) },
                    opens = false,
                    onClick = {
                        if (currentPlace != null) {
                            onPick(currentPlace)
                        } else {
                            asked = true
                            onRequestLocation()
                        }
                    },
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

private const val SEARCH_DELAY_MS = 250L
