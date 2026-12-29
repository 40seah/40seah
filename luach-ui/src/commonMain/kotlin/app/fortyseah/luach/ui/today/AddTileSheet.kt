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
import app.fortyseah.luach.ui.res.tile_hold
import app.fortyseah.luach.ui.res.tiles_learning
import app.fortyseah.luach.ui.res.tiles_tools
import app.fortyseah.luach.ui.text.tileName
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Tile
import app.fortyseah.zmanim.TileGroup
import app.fortyseah.zmanim.ZmanimTable
import app.fortyseah.zmanim.ui.res.tab_zmanim
import org.jetbrains.compose.resources.stringResource
import app.fortyseah.calendar.ui.res.Res as CalendarRes
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** The tiles that are not on his page, to add one. A zman that is off opens its page in Settings, to pick its shita. */
@Composable
internal fun AddTileSheet(
    model: LuachModel,
    onClose: () -> Unit,
    onAdd: (Tile) -> Unit,
) = BottomSheet(onClose, stringResource(Res.string.tile_add_title)) {
    val off =
        remember(model.revision) {
            model.shitos.shitos
                .filterValues { it.isEmpty() }
                .keys
        }
    val his = remember(model.revision) { model.todays.tiles.map { it.tile } } - off
    val groups = TileGroup.entries.associateWith { it.tiles - his.toSet() }.filterValues { it.isNotEmpty() }
    Note(stringResource(if (groups.isEmpty()) Res.string.tile_add_none else Res.string.tile_add_note))
    Note(stringResource(Res.string.tile_hold))
    groups.forEach { (group, tiles) ->
        Section(groupName(group)) {
            tiles.forEach { tile ->
                val isOff = tile is LuachZman && tile in off
                ListRow(
                    tileName(tile),
                    icon = tile.icon,
                    detail = if (isOff) stringResource(Res.string.tile_add_off) else null,
                    onClick = {
                        onClose()
                        if (isOff) model.pages.push(LuachPage.OfZman(ZmanimTable.key(tile))) else onAdd(tile)
                    },
                    opens = isOff,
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
            TileGroup.TOOLS -> Res.string.tiles_tools
        },
    )
