package app.fortyseah.luach.ui.model

import app.fortyseah.zmanim.PlacedTile
import app.fortyseah.zmanim.Tile
import app.fortyseah.zmanim.TodayTile
import app.fortyseah.zmanim.ZmanFact
import app.fortyseah.zmanim.ZmanState

internal fun List<PlacedTile>.without(tile: Tile): List<PlacedTile> = filterNot { it.tile == tile }

/** With [tile] first, where it stays. */
internal fun List<PlacedTile>.pinned(tile: Tile): List<PlacedTile> =
    listOf(PlacedTile(tile, isPinned = true)) + without(tile)

/** With [tile] among those that follow the day. */
internal fun List<PlacedTile>.following(tile: Tile): List<PlacedTile> = without(tile) + PlacedTile(tile)

/** With [tile] in the place of [target], where it stays: after the pinned ones, when the target follows the day. */
internal fun List<PlacedTile>.placedOn(
    tile: Tile,
    target: Tile,
): List<PlacedTile> {
    val rest = without(tile)
    val at = rest.indexOfFirst { it.tile == target }
    val place =
        when {
            at < 0 || !rest[at].isPinned -> rest.indexOfLast { it.isPinned } + 1

            // Dragged down past it, the target moves up into the gap.
            indexOfFirst { it.tile == tile && it.isPinned } in 0..at -> at + 1

            else -> at
        }
    return rest.take(place) + PlacedTile(tile, isPinned = true) + rest.drop(place)
}

/**
 * The tiles as they stand on the page: the pinned ones where he put them, then the day's by the clock, and what is no
 * zman. If he has it [rearranged], what has passed is at the foot, the latest first, which until it is [settled] is at the
 * top of the day.
 */
internal fun List<TodayTile>.arranged(
    rearranged: Boolean,
    settled: Boolean,
): List<TodayTile> {
    val (pinned, following) = partition { it.placed.isPinned }
    val day = following.sortedWith(compareBy(nullsLast()) { (it.fact as? ZmanFact)?.at })
    if (!rearranged) return pinned + day
    val (passed, ahead) = day.partition { (it.fact as? ZmanFact)?.state == ZmanState.PASSED }
    val latest = passed.reversed()
    return pinned + if (settled) ahead + latest else latest.take(1) + ahead + latest.drop(1)
}
