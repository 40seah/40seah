# 0148. Tiles make way while one is held

- Status: Accepted
- Date: 2026-12-28
- Amends: [0139](0139-the-zmanim-apps-today.md)

## Context

On the zmanim app's Today a tile held was dropped on another and took its place (ADR 0139), and until then every other
tile stood still. The owner found, on 28 December 2026, that this made it hard to see where the tile would land.

## Decision

- **The others make way at once.** While a tile is held over another, the page shows the order the drop will give, and
  the tiles glide to it as they do after a drop. The place left open is where the tile lands, also when his finger is on
  no tile. Over the pin or the bin, and after a hold that is cancelled, they stand as before he lifted it.
- **One answer for the order.** What he sees and what is kept are both `TodayKeeper.dropped`, laid out by `arranged`.
- **A tile makes way when his finger comes onto it,** and not when it glides under a finger that rests. A tile that
  takes a line can stand under his finger both before and after it made way, and the two would change places without
  end. A tile counts where it is going, not where it is drawn on its way there (`TileDrag.look`).
- **Brought back to where it was lifted from, nothing changes:** the tile is not pinned and nothing is said.
- **Nothing else moves meanwhile.** A zman that passes, and what goes to the foot after the app opens, wait until he
  lets go, as before.
- **Still no library for it.** Compose has no list or grid whose items are dragged. One was turned down in ADR 0139 since
  its lists drop between items and here a tile was dropped on another. The others now make way as in such a list, but
  the pin, the bin, the place each pinned tile keeps and the order of the day would still be ours, and what a library
  would save is `TileDrag.look`. So the glide stays Compose's `animateBounds`, and where a tile is going comes from its
  `LookaheadScope`.

## Consequences

- Nothing changes in what is kept, for a screen reader, or in 40seah, which has no tiles.
- `TodayTabTest` holds a tile in all three looks, over a tile that takes a line, at rest, brought back, over the pin and
  the bin, at the edge of a page that scrolls, and while a zman passes.
