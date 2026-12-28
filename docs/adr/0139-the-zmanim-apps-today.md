# 0139. The zmanim app's Today: a banner of cards over tiles he arranges

- Status: Accepted
- Date: 2026-12-28
- Amends: [0132](0132-the-zmanim-app.md)

## Context

The zmanim app (ADR 0132) had no Today page: it opened on the Zmanim tab. The owner settled the page's design on 27
December 2026: a banner of one height with a row of cards, and under it tiles that follow the day.

## Decision

- **One answer for the page.** `HalachicClock.today` (`:zmanim`) takes the moment, his place and his choices and returns
  `Today`: the day it is, the part of the day the sky is at, the cards and which one leads, and each tile's fact. A
  sheet is `HalachicClock.zmanSheet`. The page draws them and works out nothing.
- **The day turns at nightfall,** or at chatzos halaylah where there is none. From then on the tiles are the coming
  day's, each with a mark, and the word "tomorrow" is not used.
- **Which card leads.** The first of these that there is: the soonest deadline of the day, which is a time of chametz,
  the end of a fast or candle lighting; a fast to come; tonight's count of the Omer, or the Chanukah candles from an
  hour before they are lit; the last night of Kiddush Levana; and the next zman, of those that may take the banner
  (`StartingToday.MAY_LEAD`, which he can change on a zman's sheet). The other cards stand behind it.
- **Over by his shita alone.** A deadline that passed by his shita, and not by a common one, is shown with a caution and
  the shita by which he can still make it, until none is left. A time that begins something has no such state.
- **A new card is named once.** The cards slide a little and the name of a new one stands beside the dots. What was
  shown is kept by the day it came (`TodayKeeper.seen`), so it is named again the next time it comes.
- **Tiles.** Large, small or a list. Each follows the day or stays where he put it. What passed moves to the foot a few
  seconds after the app opens and never under his finger. The zman on the banner is not a tile too, unless he pinned it.
- **He arranges them on the page itself.** A tile held is dropped on another, on a pin or on a bin, and Undo puts it
  back. A screen reader has each of these by name.
- **The banner, the tiles and the drag are shared pieces** in `:design` (`Banner`, `TileGrid`, `TileDrag`), with nothing
  of zmanim in them. The grid is Compose's own `Grid` and what glides is its `animateBounds`. Compose has no list whose
  items are dragged, and a library for it was not taken: its lists drop between items, where here a tile is dropped on
  another, on the pin or on the bin.
- **The sheet of a zman is one,** from Today and from the Zmanim tab (`ZmanSheetPage`): his shita first, then the common
  ones, those that passed folded, then all the others.
- **The sky has colors of its own** beside `luachPalette` (`SkyColors`), the same on a light phone and a dark one.
  `LuachPaletteTest` holds every text on every sky to 4.5:1.
- **Sharing is text he sends himself,** through the phone's own share sheet. The app still has no internet permission.
- **The screen stays on** while he turns it on in the page's pull-down, and until he leaves the page.
- **Short names.** A tile has a short name for a zman, "Shema" or "Plag", in every language. It stands beside the
  whole one in one list, `ZMAN_NAMES`, which took the place of `ENGLISH_ZMAN_NAMES`.

## Consequences

- Nothing changes in 40seah. What it had of the weekday texts, "Night of" and "Motzei Shabbos" moved to `:design`.
- The app opens on Today. His tiles, their look and the cards he was shown are kept on this phone alone.
- A new card is a `Matter` and its card; a new tile is an entry of `Widget`. Both are worked out in `:zmanim` first.
- Netz to the second is by the sea's level, as every netz of the app is, until the height of his town can be chosen.
- Alerts, the home screen widget and the compass come later, and the bell and the compass's tile with them.
