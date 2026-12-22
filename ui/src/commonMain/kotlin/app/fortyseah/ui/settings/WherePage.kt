package app.fortyseah.ui.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import app.fortyseah.engine.place.Place
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.CardKind
import app.fortyseah.ui.LocationSource
import app.fortyseah.ui.Platform
import app.fortyseah.ui.model.Travel
import app.fortyseah.ui.parts.CardPage
import app.fortyseah.ui.parts.ListRow
import app.fortyseah.ui.parts.Note
import app.fortyseah.ui.parts.OutlineButton
import app.fortyseah.ui.parts.Section
import app.fortyseah.ui.place.PlaceSearch
import app.fortyseah.ui.place.pickOnceFound
import app.fortyseah.ui.place.placeLabel
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.location_allow
import app.fortyseah.ui.res.location_default
import app.fortyseah.ui.res.location_last_known
import app.fortyseah.ui.res.location_recent
import app.fortyseah.ui.res.location_recommended
import app.fortyseah.ui.res.where_title
import app.fortyseah.ui.res.where_title_then
import app.fortyseah.ui.theme.Space
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * What "Where are you?" shows: the advice to allow location while it is off, and a city to pick. The phone's place is
 * picked once it arrives, unless [takesPhonesPlace] is off, as for an earlier day, when she may have been elsewhere.
 */
@Composable
fun WhereChoices(
    model: AppModel,
    platform: Platform,
    takesPhonesPlace: Boolean = true,
    onPick: (Place) -> Unit,
) {
    val focus = LocalFocusManager.current
    val pick = { place: Place ->
        focus.clearFocus()
        onPick(place)
    }
    val location = model.location
    val phones = location?.takeIf { it.source == LocationSource.PHONE }?.place
    val lastKnown = phones.takeIf { model.placeNeeded }
    val allowed = model.rememberLocationAllowed(platform)
    // What the phone reports after her tap is taken whatever it is, and nothing else while the travel question is open.
    val asked = model.travel is Travel.Ask
    var foundAtTap by rememberSaveable { mutableStateOf<Int?>(null) }
    val reported = model.lastFound.takeIf { foundAtTap != null && foundAtTap != model.timesFound }
    val current = if (asked) reported else phones ?: reported
    val useCurrent =
        pickOnceFound(
            current.takeIf { allowed && lastKnown == null },
            onRequestLocation = {
                foundAtTap = model.timesFound
                platform.requestLocation()
            },
            onPick = pick,
        )
    if (model.rememberLocationOff(platform)) {
        Note(stringResource(Res.string.location_recommended))
        OutlineButton(
            stringResource(Res.string.location_allow),
            if (takesPhonesPlace) useCurrent else platform::requestLocation,
            Modifier.fillMaxWidth().padding(vertical = Space.Medium),
        )
    }
    if (lastKnown != null) PlaceRows(Res.string.location_last_known, listOf(lastKnown), pick)
    PlaceSearch(
        model::search,
        pick,
        currentPlace = phones.takeUnless { asked },
        onUseCurrent = useCurrent.takeIf { allowed },
    )
    val recent = remember(model.revision) { model.recentPlaces() } - setOfNotNull(lastKnown)
    if (recent.isNotEmpty()) PlaceRows(Res.string.location_recent, recent, pick)
}

/** [WhereChoices] for one entry: the draft on the entry screen, or else the one the confirmation window shows. */
@Composable
internal fun EntryPlacePage(
    model: AppModel,
    platform: Platform,
    onBack: () -> Unit,
) {
    // Read once, so the page keeps its title while it slides away after a pick.
    val draft = remember { model.entry.draft }
    val forNow = remember { draft?.let(model::isForNow) ?: model.confirmingIsForNow }
    CardPage(stringResource(if (forNow) Res.string.where_title else Res.string.where_title_then), onBack) {
        WhereChoices(model, platform, takesPhonesPlace = forNow) {
            if (draft != null) model.pickPlace(it) else model.correctPlace(it)
            onBack()
        }
    }
}

/** Whether the phone offers location and it is not allowed. */
@Composable
internal fun AppModel.rememberLocationOff(platform: Platform): Boolean =
    platform.canRequestLocation && !rememberLocationAllowed(platform)

/** Whether location is allowed, read again when a fix arrives and on the way back from the prompt or the Settings. */
@Composable
private fun AppModel.rememberLocationAllowed(platform: Platform): Boolean {
    val focused = LocalWindowInfo.current.isWindowFocused
    return remember(location, inFront, focused) { platform.locationAllowed }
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

/** The location kept, titled by where it came from; [onClick] opens "Where are you?". Without it, it only shows. */
@Composable
internal fun LocationRow(
    model: AppModel,
    onClick: (() -> Unit)? = null,
) {
    val location = model.location ?: return
    val title =
        when (location.source) {
            LocationSource.CHOSEN -> Res.string.location_default
            LocationSource.PHONE -> Res.string.location_last_known
        }
    ListRow(
        stringResource(title),
        icon = CardKind.WHERE.icon,
        value = placeLabel(location.place),
        onClick = onClick,
    )
}
