package app.fortyseah.luach.ui

import app.fortyseah.design.parts.Drop
import app.fortyseah.design.parts.TileSize
import app.fortyseah.luach.ui.model.following
import app.fortyseah.luach.ui.model.inOrderOf
import app.fortyseah.luach.ui.model.pinned
import app.fortyseah.luach.ui.model.placedOn
import app.fortyseah.luach.ui.model.without
import app.fortyseah.store.Store
import app.fortyseah.store.StoredSettings
import app.fortyseah.zmanim.DayZman
import app.fortyseah.zmanim.PlacedTile
import app.fortyseah.zmanim.StartingToday
import app.fortyseah.zmanim.Tile
import kotlinx.serialization.json.JsonPrimitive

/** What names a tile. Phones store the [key]. */
enum class TileShows(
    val key: String,
) {
    WORD("word"),
    FULL_NAME("full-name"),
    ICON("icon"),
}

/** What he keeps of Today on this phone: his tiles and how they look, and the cards he was shown (ADR 0139). */
class TodayKeeper(
    private val store: Store,
    private val settings: StoredSettings,
) {
    /** His tiles in their order. One that a later version put here is passed over. */
    val tiles: List<PlacedTile> by store.kept {
        val pinned = settings.keys(LuachSetting.PINNED_TILES).orEmpty().toSet()
        settings.keys(LuachSetting.TILES)?.mapNotNull { key -> Tile.of(key)?.let { PlacedTile(it, key in pinned) } }
            ?: StartingToday.TILES
    }

    fun put(tiles: List<PlacedTile>) =
        store.transaction {
            settings.putKeys(LuachSetting.TILES, tiles.map { it.tile.key })
            settings.putKeys(LuachSetting.PINNED_TILES, tiles.filter { it.isPinned }.map { it.tile.key })
        }

    /**
     * Puts [tile] where he dropped it on his [page], whose order is kept with it: one dropped on the pin that is pinned
     * already follows the day again.
     */
    fun drop(
        tile: Tile,
        on: Drop,
        page: List<Tile>,
    ) {
        val stood = tiles.inOrderOf(page)
        put(
            when (on) {
                is Drop.On -> Tile.of(on.key)?.let { stood.placedOn(tile, it) } ?: stood
                Drop.Pin -> if (isPinned(tile)) stood.following(tile) else stood.pinned(tile)
                Drop.Remove -> stood.without(tile)
            },
        )
    }

    fun isPinned(tile: Tile): Boolean = tiles.any { it.tile == tile && it.isPinned }

    /** The zmanim that may take the banner. */
    val mayLead: Set<DayZman> by store.kept {
        settings.keys(LuachSetting.MAY_LEAD)?.mapNotNull { Tile.of(it) as? DayZman }?.toSet() ?: StartingToday.MAY_LEAD
    }

    fun letLead(
        zman: DayZman,
        may: Boolean,
    ) = settings.putKeys(LuachSetting.MAY_LEAD, (if (may) mayLead + zman else mayLead - zman).map { it.key })

    /** What names each coming of a card that he was shown. */
    val seen: Set<String> by store.kept { settings.keys(LuachSetting.SEEN_CARDS).orEmpty().toSet() }

    /** He was shown the card whose coming is named [coming]. One long gone does not come again, so few are kept. */
    fun saw(coming: String) {
        if (coming !in seen) settings.putKeys(LuachSetting.SEEN_CARDS, (seen + coming).toList().takeLast(SEEN_KEPT))
    }

    var size: TileSize
        get() = settings.choice(LuachSetting.TILE_SIZE, TileSize.entries) { it.key } ?: TileSize.LARGE
        set(value) = settings.put(LuachSetting.TILE_SIZE, JsonPrimitive(value.key))

    var shows: TileShows
        get() = settings.choice(LuachSetting.TILE_SHOWS, TileShows.entries) { it.key } ?: TileShows.WORD
        set(value) = settings.put(LuachSetting.TILE_SHOWS, JsonPrimitive(value.key))

    /** What has passed is faded, what is next is lifted, and the tiles move as the day passes: all on at first. */
    var fades: Boolean
        get() = settings.isOn(LuachSetting.TILES_FADE, atFirst = true)
        set(value) = settings.put(LuachSetting.TILES_FADE, JsonPrimitive(value))

    var lifts: Boolean
        get() = settings.isOn(LuachSetting.TILES_LIFT, atFirst = true)
        set(value) = settings.put(LuachSetting.TILES_LIFT, JsonPrimitive(value))

    var rearranges: Boolean
        get() = settings.isOn(LuachSetting.TILES_REARRANGE, atFirst = true)
        set(value) = settings.put(LuachSetting.TILES_REARRANGE, JsonPrimitive(value))

    private companion object {
        const val SEEN_KEPT = 40
    }
}
