package app.fortyseah.ui.place

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.place.PlaceMatch
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.place_current
import app.fortyseah.ui.res.place_search_hint
import app.fortyseah.ui.res.place_search_none
import app.fortyseah.ui.res.place_search_unavailable
import app.fortyseah.ui.res.place_use_current
import app.fortyseah.ui.settings.Note
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.color
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/**
 * Search for a place by city or ZIP code, with Use current location on top when the phone can tell it. The
 * search goes through the user's chosen place lookup; with no city list and no phone lookup, it says where to get
 * the list.
 */
@Composable
fun PlaceSearch(
    search: suspend (String) -> List<PlaceMatch>,
    canSearch: suspend () -> Boolean,
    currentPlace: Place?,
    canRequestLocation: Boolean,
    onRequestLocation: () -> Unit,
    onPick: (Place) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<PlaceMatch>?>(null) }
    var available by remember { mutableStateOf(true) }
    var asked by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { available = canSearch() }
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
            PlaceRow(
                stringResource(Res.string.place_use_current),
                currentPlace?.let { placeName(it) },
            ) {
                if (currentPlace != null) {
                    onPick(currentPlace)
                } else {
                    asked = true
                    onRequestLocation()
                }
            }
        }
        if (available) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                label = { Text(stringResource(Res.string.place_search_hint)) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            )
            val found = results
            if (found != null && found.isEmpty()) Note(stringResource(Res.string.place_search_none))
            found.orEmpty().forEach { match ->
                PlaceRow(placeName(match.place), match.detail) { onPick(match.place) }
            }
        } else {
            Note(stringResource(Res.string.place_search_unavailable))
        }
    }
}

@Composable
private fun PlaceRow(
    title: String,
    detail: String?,
    onClick: () -> Unit,
) {
    val p = LocalPalette.current
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(vertical = 10.dp),
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, color = color(p.text))
        if (detail != null) Text(detail, style = MaterialTheme.typography.bodyMedium, color = color(p.textMuted))
    }
    HorizontalDivider(color = color(p.border))
}

/** A place's name, or "Current location" while its name is not known yet. */
@Composable
fun placeName(place: Place): String = place.label ?: stringResource(Res.string.place_current)

private const val SEARCH_DELAY_MS = 250L
