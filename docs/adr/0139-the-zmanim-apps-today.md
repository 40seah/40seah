# 0139. The zmanim app's Today: a banner of cards over tiles he arranges

- Status: Accepted, amended by [0148](0148-alerts-before-a-zman.md),
  [0149](0149-tiles-make-way-while-one-is-held.md), [0155](0155-daily-learning-beyond-the-daf.md),
  [0156](0156-netz-and-shkiah-as-seen-from-a-height.md), [0157](0157-a-compass-for-davening.md),
  [0160](0160-home-screen-widgets.md)
- Date: 2026-12-28
- Amends: [0126](0126-every-zman-and-its-strict-minute.md), [0132](0132-the-zmanim-app.md)

## Context

The zmanim app (ADR 0132) had no Today page: it opened on the Zmanim tab. The owner settled the page's design on 27
December 2026: a banner of one height with a row of cards, and under it tiles that follow the day.

## Decision

- **One answer for the page.** `HalachicClock.today` (`:zmanim`) takes the moment, his place and his choices and returns
  `Today`: the day it is, the part of the day the sky is at, the cards and which one leads, and each tile's fact. A
  sheet is `HalachicClock.zmanSheet`. The page draws them and works out nothing.
- **The day turns at nightfall,** or at chatzos halaylah where there is none. From then on the tiles are the coming
  day's, and until 12 AM each has a mark for that, but chatzos halaylah, which is tonight's. The word "tomorrow" is not
  used.
- **Shabbos and Yom Tov are over at their own end,** which his havdalah can put after his nightfall. Until then the page
  is not called Motzei Shabbos: its heading says when Shabbos or Yom Tov ends (`Today.stillOn`).
- **Which card leads.** The first of these that there is: the soonest deadline of the day, which is a time of chametz,
  the end of a fast, the beginning of Tishah B'Av or candle lighting; any other fast; tonight's count of the Omer, or
  the Chanukah candles from an hour before they are lit, all night, but on Friday only until shkiah; the last night of
  Kiddush Levana; and the next zman, of those that may take the banner (`StartingToday.MAY_LEAD`, which he can change on
  a zman's sheet). The other cards stand behind it.
- **Over by his shita alone.** A deadline that passed by his shita, and not by a common one, is shown with a caution and
  with the shita that closes first of those by which he can still make it, and until when (`ZmanFact.openBy`), until
  none is left. A time that begins something has no such state. The banner strikes its time through, as the list does,
  and says over it that it is over by his shita.
- **Next** is one question: what closes first, by his shita or by the common ones still open (`ZmanFact.openUntil`). The
  banner asks it of the zmanim that may take it, and the Zmanim tab of all of them. A tile is lifted only while another
  matter leads the banner, and then it is the first of his tiles still ahead.
- **A new card is named once.** The cards slide a little and the name of a new one stands beside the dots. What was
  shown is kept by what names its coming, a year, a month or a day (`BannerCard.coming`, `TodayKeeper.seen`), so it is
  named again the next time it comes.
- **Tiles.** Large, small or a list. Each follows the day, in the order of the clock, or stays in the place on the page
  he put it, whatever the others do around it (`arranged`). What passed moves to the foot a few seconds after the app
  opens, and nothing moves while he holds a tile or scrolls. The zman on the banner is not a tile too, unless he pinned
  it.
- **He arranges them on the page itself.** A tile held is dropped on another, on a pin or on a bin, and Undo puts it
  back. The pin and the bin count once his finger has moved, as they rise under it at the page's foot. One tile is held
  at a time. A screen reader has each of these by name.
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

- Nothing changes in 40seah. What it had of the weekday texts, "Tuesday night" and "Motzei Shabbos" among them,
  "Tonight", "Add" and "Day 5" moved to `:design`.
- The app opens on Today. His tiles, their look and the cards he was shown are kept on this phone alone.
- A new card is a `Matter` and its card; a new tile is an entry of `Widget`. Both are worked out in `:zmanim` first.
- Netz to the second is the one time that is not rounded (ADR 0126), for who davens by it. It goes by the sea's
  level or by the height of his town, as every netz of the app does (ADR 0156).
- A fast says dawn's shita only where the sun reaches it. Elsewhere its dawn is the clock's own (ADR 0127).
- By icons alone, a tile still has its name where another of his has the same icon, and the next zman always has.
- Alerts, the home screen widget and the compass come later. The bell and the compass open from the pull-down.
