# 0023. One design: shared values and pieces, checked by a test

- Status: Accepted
- Date: 2026-12-13

## Context

Colors and text sizes were already shared (`LocalPalette`, the theme's six sizes, ADR 0018), but every screen set
its own distances, corners, dividers and rows. Settings read as one flat list, the day card's sections looked
unlike the shailah list, and each new screen copied a little differently. The owner asked for one design shared
across the app, so it cannot drift.

## Decision

- **Values.** `Space`, `Corner` and `Sizes` in `ui/.../theme/Tokens.kt` hold every distance, corner and fixed
  size. A card of rows is white on the cream page; a white sheet
  that needs cards will add the other way round here when it moves over.
- **Pieces.** A list is a `Section`: a small heading over a rounded card of rows with a hairline between them
  (design canvas, "Settings · less flat", option B, picked by the owner). A row is a `ListRow` (icon tile, title,
  optional detail line, value and chevron, or a switch or button at the end), built on `RowFrame`, which other
  rows (choices, toggles) share. Icons are `LineIcon`s on one 24-unit grid with one stroke.
- **The check.** `DesignRulesTest` fails when a screen writes a number of dp, sp or em, draws its own divider or
  sets its own corner, outside comments and strings. Only the files that define the values are exempt, and
  drawings by name. Each screen still to move is listed with its count of such lines today: more fails, and fewer
  fails until the count is lowered, so the list only shrinks.
- Screens move over in small pull requests: Settings first, then the setting cards, then the day card, the
  shailah screens, the calendar, Today and the rest.

## Consequences

A change to spacing, corners or the list style is made once and reaches every screen. A screen that needs
something new adds it to the shared files, where review sees it.
