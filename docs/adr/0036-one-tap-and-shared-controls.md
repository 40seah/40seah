# 0036. One tap and shared controls, checked by a test

- Status: Accepted
- Date: 2026-12-14

## Context

ADR 0023 shared the values (space, corners, sizes) and the rows, but each screen still built its own taps and
controls. The calendar's squares, its date icons, its handle, the day card's onah row and the auto-save button each
called `clickable` with its own feedback, some with none. Today's shailos pill, week button and status lines were
each a different clickable shape. Back and Close were two icon buttons of different sizes, and the bottom sheet,
the tab bar, the Undo bar and the calendar's pull-down lived inside the screens that used them. The owner asked
that every tappable area in the app reuse one set of pieces, so a later change of look or feel is made once.

## Decision

- **One tap.** `Modifier.press` (`parts/Press.kt`) is Compose's own `clickable` with Material's `ripple()`. It is
  the tap for anything that is not already a shared button, chip or row, and the shared rows and chips use it too.
- **Pieces live in `parts/`.** `IconAction` (an icon alone as a button), `LinkLine` (a line of text with a chevron
  that opens something), `BottomSheet`, `TabBar`, `UndoBar`, `PullDown` and `PullDownHandle` are shared pieces. The
  round button, the setting card parts, the pickers and the full-screen sheet move to `parts/`. Each piece lands
  with the screens that use it, so none waits for a caller.
- **Motion from the theme.** A colour or size change uses Material's `motionScheme`, and snaps when the phone asks
  for less motion.
- **The check.** `DesignRulesTest.screensUseTheSharedPieces` fails when a file outside `parts/` and `theme/` calls
  `clickable`, `combinedClickable`, `toggleable` or `selectable`, builds a Material button, icon button, switch,
  radio button, checkbox, dialog, bottom sheet, navigation bar, snackbar or surface, or writes its own `tween`,
  `spring` or `keyframes`. Drawings are exempt by name, as in ADR 0023. No screen is left to move, so there is no
  list of counts.
- **Not shared.** The calendar's 12/א icons are a three-state control (main, shown beside, off), not one of a set,
  so they stay their own control on `press`. A tap that only pauses the auto-save countdown, with no feedback on
  purpose, stays inside `SheetPage`.

## Consequences

The touch feedback, the icon buttons, the sheets and the pull-down are changed in one file each, and a screen that
needs a new kind of tap or control adds it to `parts/`, where review sees it. The zmanim page can use `PullDown`
when it gets its strip. The look of the surfaces (the "liquid" cards and sheets) is a later change to these same
pieces.
