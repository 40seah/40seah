package app.fortyseah.luach.ui.model

import app.fortyseah.zmanim.PlacedTile
import app.fortyseah.zmanim.Tile
import app.fortyseah.zmanim.TodayTile
import app.fortyseah.zmanim.ZmanState

internal fun List<PlacedTile>.without(tile: Tile): List<PlacedTile> = filterNot { it.tile == tile }

/** In the order they stand on the [page]; one that is not on it now, such as the banner's zman, goes last. */
internal fun List<PlacedTile>.inOrderOf(page: List<Tile>): List<PlacedTile> =
    sortedBy { placed -> page.indexOf(placed.tile).takeIf { it >= 0 } ?: page.size }

/** With [tile] first, where it stays. */
internal fun List<PlacedTile>.pinned(tile: Tile): List<PlacedTile> =
    listOf(PlacedTile(tile, isPinned = true)) + without(tile)

/** With [tile] among those that follow the day. */
internal fun List<PlacedTile>.following(tile: Tile): List<PlacedTile> =
    map { if (it.tile == tile) PlacedTile(tile) else it }

/** With [tile] in the place of [target], where it stays; dragged down past it, the target moves up into the gap. */
internal fun List<PlacedTile>.placedOn(
    tile: Tile,
    target: Tile,
): List<PlacedTile> {
    val place = indexOfFirst { it.tile == target }.coerceAtLeast(0)
    val rest = without(tile)
    return rest.take(place) + PlacedTile(tile, isPinned = true) + rest.drop(place)
}

/**
 * The tiles as they stand on the page: the day's by the clock, and each pinned one in its place among the [kept]. If
 * [rearranged], what has passed is at the foot, the latest first, but until it is [settled] the latest is at the top.
 */
internal fun List<TodayTile>.arranged(
    kept: List<PlacedTile>,
    rearranged: Boolean,
    settled: Boolean,
): List<TodayTile> {
    val places = kept.withIndex().filter { it.value.isPinned }.associate { (i, placed) -> placed.tile to i }
    val (pinned, following) = partition { it.placed.tile in places }
    val day = following.sortedWith(compareBy(nullsLast()) { it.zman?.at })
    val (passed, ahead) = day.partition { rearranged && it.zman?.state == ZmanState.PASSED }
    val latest = passed.reversed()
    return buildList {
        addAll(if (settled) ahead + latest else latest.take(1) + ahead + latest.drop(1))
        pinned
            .map { it to places.getValue(it.placed.tile) }
            .sortedBy { (_, place) -> place }
            .forEach { (tile, place) -> add(place.coerceAtMost(size), tile) }
    }
}
