package app.fortyseah.luach.ui.today

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import app.fortyseah.design.parts.Choices
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.Section
import app.fortyseah.design.parts.TileSize
import app.fortyseah.design.parts.ToggleRow
import app.fortyseah.luach.ui.LuachModel
import app.fortyseah.luach.ui.TileShows
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.settings_home
import app.fortyseah.luach.ui.res.tile_hold
import app.fortyseah.luach.ui.res.tile_shows
import app.fortyseah.luach.ui.res.tile_shows_icon
import app.fortyseah.luach.ui.res.tile_shows_name
import app.fortyseah.luach.ui.res.tile_shows_word
import app.fortyseah.luach.ui.res.tile_size
import app.fortyseah.luach.ui.res.tile_size_large
import app.fortyseah.luach.ui.res.tile_size_list
import app.fortyseah.luach.ui.res.tile_size_small
import app.fortyseah.luach.ui.res.tiles_fade
import app.fortyseah.luach.ui.res.tiles_lift
import app.fortyseah.luach.ui.res.tiles_rearrange
import app.fortyseah.luach.ui.res.tiles_rearrange_note
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun tileSizeName(size: TileSize): String =
    stringResource(
        when (size) {
            TileSize.LARGE -> Res.string.tile_size_large
            TileSize.SMALL -> Res.string.tile_size_small
            TileSize.LIST -> Res.string.tile_size_list
        },
    )

/** Settings, Home page: how large his tiles are, and what each shows. */
@Composable
internal fun HomePageChoices(model: LuachModel) {
    val todays = model.todays
    val (size, shows) = remember(model.revision) { todays.size to todays.shows }
    Choices(TileSize.entries, size, { tileSizeName(it) }, stringResource(Res.string.tile_size)) { todays.size = it }
    // A small tile has no room for a full name.
    val ways = TileShows.entries.filter { size != TileSize.SMALL || it != TileShows.FULL_NAME }
    Choices(
        ways,
        shows.takeIf { it in ways } ?: TileShows.WORD,
        {
            stringResource(
                when (it) {
                    TileShows.WORD -> Res.string.tile_shows_word
                    TileShows.FULL_NAME -> Res.string.tile_shows_name
                    TileShows.ICON -> Res.string.tile_shows_icon
                },
            )
        },
        stringResource(Res.string.tile_shows),
    ) { todays.shows = it }
    Note(stringResource(Res.string.tile_hold))
}

/** Settings, Advanced: how his tiles follow the day. */
@Composable
internal fun TileSwitches(model: LuachModel) {
    val todays = model.todays
    val (fades, lifts, rearranges) =
        remember(model.revision) { Triple(todays.fades, todays.lifts, todays.rearranges) }
    Section(stringResource(Res.string.settings_home)) {
        ToggleRow(stringResource(Res.string.tiles_fade), fades, { todays.fades = it })
        ToggleRow(stringResource(Res.string.tiles_lift), lifts, { todays.lifts = it })
        ToggleRow(
            stringResource(Res.string.tiles_rearrange),
            rearranges,
            { todays.rearranges = it },
            note = stringResource(Res.string.tiles_rearrange_note),
        )
    }
}
