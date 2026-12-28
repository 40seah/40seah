# 0142. The pull-down is seen and heard, and a short page opens on a time

- Status: Accepted
- Date: 2026-12-28
- Amends: [0038](0038-date-picker-and-paged-zmanim.md)

## Context

Reviews of the Zmanim tab found older faults in the pull-down that it shares with the calendar:

- The handle had a border's color, 1.3 to 1 on a white card, so it was hard to find.
- On a phone with animations off, the pull-down never showed itself, yet it was recorded as shown.
- The strip was taken off the page as it closed, and the date picker, opened from one of its icons, went with it. So the
  picker closed by itself when it was opened while the pull-down was showing itself.
- A screen reader heard the handle's name, and not whether the strip was open.

On a small phone on its side, at the largest text, the place and the date took the whole first screen of the Zmanim tab,
and no time showed until one scrolled.

## Decision

- **The handle** has the ink of muted text, as the handle of Material's own sheets has in this theme.
- **Less motion is not less shown.** With animations off the pull-down shows itself too, in jumps, through `motion`.
- **A closed strip stays composed and is not placed.** No finger, key or screen reader reaches it, and a window opened
  from it stays open when it closes, whoever or whatever closes it.
- **One answer to "is it open"**: the drag state's own `targetValue`, where the strip is or is on its way to. The handle
  is made by `PullDown`, so no screen holds that answer. It is read aloud as a folding row is (`Modifier.folds`).
- **Headings give way to a time.** In a window shorter than `Sizes.HeadingsWindow` the place and the date keep their
  normal size, as the month's heading does (ADR 0113). The times still grow with the phone's setting. The place stays
  pinned above the pages, so it always says where the times are for.

`PullDownTest` and `ZmanimScreenshotTest` hold these.

## Consequences

- Both apps, and both pages, get the pull-down's changes from the one piece.
- An iPhone's screen reader does not say expanded or collapsed: Compose passes it no such state. Saying it there takes
  words of ours in three languages, which is left for when the iPhone app is released.
