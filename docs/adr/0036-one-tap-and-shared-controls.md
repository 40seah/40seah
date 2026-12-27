# 0036. One tap and shared controls, checked by a test

- Status: Accepted, amended by [0062](0062-the-app-s-tabs-in-material-s-navigation-suite.md), [0109](0109-holidays-on-the-calendar-from-kosherkotlin.md)
- Date: 2026-12-14
- Amends: 0022 (the open-shailos count on Today)

## Context

ADR 0023 shared the values (space, corners, sizes) and the rows. Each screen still built its own taps and controls,
though. The calendar's squares, its date icons and its handle, the day card's onah row and the auto-save button each
called `clickable` themselves. The round button used a press scale and no ripple. Today's shailos chip, week button
and status lines were three different shapes, and Back and Close were two icon buttons of different sizes. The bottom
sheet, the tab bar, the Undo bar, the answer swipe, the celebration's card and the calendar's pull-down all lived
inside the screens that used them. The owner asked that every tappable area in the app reuse one set of pieces, so a
later change of look or feel is made once.

## Decision

- **One tap.** `Modifier.press` (`parts/Press.kt`) is Compose's own `clickable`, with the touch feedback the theme
  gives every control (`LocalIndication`, Material's ripple), and an optional name said aloud. It is the tap for
  anything that is not already a shared button, chip or row. The shared rows and chips use it too; a choice or switch
  row uses Compose's `selectable` or `toggleable`, which take the same feedback. The round button drops its press
  scale and takes the ripple like everything else.
- **Pieces live in `parts/`.** The new shared pieces are:
  - `IconAction`: an icon alone as a button.
  - `LinkLine`: a line of text with a chevron that opens something.
  - `PageHeader`, `BottomSheet`, `TabBar`, `UndoBar` and `SwipeRow`.
  - `FloatingNote`: a message on a floating card.
  - `PullDown` and `PullDownHandle`.

  The round button, the setting card parts, the pickers and the full-screen sheet move to `parts/`. Each piece lands
  with the screens that use it, so none waits for a caller.
- **Today's lines.** The open-shailos count, the week of bedikos and a status line that opens a day are all
  `LinkLine`s, so every tappable line on Today looks and works the same. This replaces ADR 0022's slate chip for the
  count.
- **Motion.** `motion` (`theme/Motion.kt`) passes an animation spec through, or a jump to its end when the phone asks
  for less motion. `LocalReduceMotion` moves beside it. Specs come from `MaterialTheme.motionScheme` where one fits.
- **The check.** `DesignRulesTest.screensUseTheSharedPieces` fails when a file outside `parts/` and `theme/` imports
  any of these:
  - a Material 3 piece other than `MaterialTheme`, `Text` and `Scaffold`;
  - Compose's `clickable`, `combinedClickable` or `selection` modifiers;
  - `pointerInput` or `detectTapGestures`;
  - `tween`, `spring` or `keyframes`.

  Drawings are exempt from the timing rule only, as they are from the values rule (ADR 0023). No screen is left to
  move, so there is no list of counts.
- **Not shared.** The calendar's 12 and א icons are a three-state control (main, shown beside, off), not one of a set,
  so they stay their own control on `press`. The tap that only pauses the auto-save countdown stays inside
  `SheetPage`, with no feedback on purpose.

## Consequences

The touch feedback, the icon buttons, the headers, the sheets and the pull-down are each changed in one file. A
screen that needs a new kind of tap or control adds it to `parts/`, where review sees it. The zmanim page can use
`PullDown` when it gets its strip. The look of the surfaces (the "liquid" cards and sheets) is a later change to
these same pieces.
