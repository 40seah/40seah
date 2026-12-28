package app.fortyseah.luach.ui.today

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import app.fortyseah.calendar.ui.res.tab_calendar
import app.fortyseah.design.parts.BottomSheet
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.Section
import app.fortyseah.luach.ui.LuachModel
import app.fortyseah.luach.ui.LuachPage
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.tile_add_none
import app.fortyseah.luach.ui.res.tile_add_note
import app.fortyseah.luach.ui.res.tile_add_off
import app.fortyseah.luach.ui.res.tile_add_title
import app.fortyseah.luach.ui.res.tiles_learning
import app.fortyseah.luach.ui.text.tileName
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Tile
import app.fortyseah.zmanim.TileGroup
import app.fortyseah.zmanim.ZmanimTable
import app.fortyseah.zmanim.ui.res.tab_zmanim
import org.jetbrains.compose.resources.stringResource
import app.fortyseah.calendar.ui.res.Res as CalendarRes
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** The tiles he does not have, to add one. A zman that is off opens its page in Settings, to pick its shita first. */
@Composable
internal fun AddTileSheet(
    model: LuachModel,
    onClose: () -> Unit,
    onAdd: (Tile) -> Unit,
) = BottomSheet(onClose, stringResource(Res.string.tile_add_title)) {
    val (his, shitos) =
        remember(model.revision) {
            model.todays.tiles
                .map { it.tile }
                .toSet() to model.shitos.shitos
        }
    val groups = TileGroup.entries.associateWith { it.tiles - his }.filterValues { it.isNotEmpty() }
    Note(stringResource(if (groups.isEmpty()) Res.string.tile_add_none else Res.string.tile_add_note))
    groups.forEach { (group, tiles) ->
        Section(groupName(group)) {
            tiles.forEach { tile ->
                val off = (tile as? LuachZman)?.takeIf { shitos[it].isNullOrEmpty() }
                ListRow(
                    tileName(tile),
                    icon = tile.icon,
                    detail = off?.let { stringResource(Res.string.tile_add_off) },
                    onClick = {
                        onClose()
                        if (off != null) model.pages.push(LuachPage.OfZman(ZmanimTable.key(off))) else onAdd(tile)
                    },
                    opens = off != null,
                )
            }
        }
    }
}

@Composable
private fun groupName(group: TileGroup): String =
    stringResource(
        when (group) {
            TileGroup.ZMANIM -> ZmanimRes.string.tab_zmanim
            TileGroup.CALENDAR -> CalendarRes.string.tab_calendar
            TileGroup.LEARNING -> Res.string.tiles_learning
        },
    )
