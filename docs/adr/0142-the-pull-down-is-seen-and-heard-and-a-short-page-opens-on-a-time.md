# 0142. The pull-down is seen and heard, and a short page opens on a time

- Status: Accepted
- Date: 2026-12-28
- Amends: [0021](0021-calendar-sheet-and-quick-settings-strip.md), [0038](0038-date-picker-and-paged-zmanim.md),
  [0064](0064-pages-scroll-where-the-room-is-short.md)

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
- **Less motion is not less shown.** With animations off the pull-down shows itself too, in jumps, through `motion`
  (ADR 0021 had it not dip). A phone that already recorded it as shown is not shown it again.
- **Her touch ends the first showing.** A finger on the page, or the handle pressed by any means, takes the strip out of
  the showing's hands: open, it stays open; closed, it waits for her to open it, or for the next visit. It is recorded
  as shown once she has had it open. A screen reader's press of one of the icons does not end it, so there the strip
  still closes by itself, and what the icon opened stays.
- **A closed strip stays composed and is not placed**, and takes no keyboard focus. No finger, key or screen reader
  reaches it, and a window opened from it stays open when it closes, whoever or whatever closes it.
- **One answer to "is it open"**: the drag state's own `currentValue`, the side the strip is nearer to, which the handle
  says and turns. The handle is made by `PullDown`, so no screen holds that answer. It is read aloud as a folding row is
  (`Modifier.folds`).
- **Headings give way to a time.** In a window shorter than `Sizes.HeadingsWindow` the place and the date grow to 1.2
  times their normal size at most, the largest that leaves room for a time on the smallest phone's side. The times still
  grow with the phone's setting, so at the largest text there the rows are larger than the headings over them. This is
  the first use of ADR 0064's leave to arrange a page by a constant of its room. The place stays pinned above the pages,
  so it always says where the times are for. With the strip open, the smallest phone on its side shows no time until it
  is closed or the page scrolled.

`PullDownTest` and `ZmanimScreenshotTest` hold these.

## Consequences

- Both apps, and both pages, get the pull-down's changes from the one piece.
- An iPhone's screen reader does not say expanded or collapsed: Compose passes it no such state. Saying it there takes
  words of ours in three languages, which is left for when the iPhone app is released.
