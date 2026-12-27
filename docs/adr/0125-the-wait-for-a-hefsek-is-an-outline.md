# 0125. The wait for a hefsek is an outline, not more niddah

- Status: Accepted
- Date: 2026-12-27
- Amends: [0018](0018-readable-type-and-calendar.md) and [0037](0037-soft-depth-and-expressive-motion.md) (the calendar's
  tints), and [0020](0020-status-first-on-today.md) (Today's lines before a hefsek)

## Context

The calendar tinted every day from a sighting to the hefsek in one crimson, and Today went on counting them: "Niddah ·
day 9". When a hefsek is made late, or one that did not work is not entered, that reads as a very long period. She is
niddah all that time, but most periods have ended by then. The owner raised it on 27 December 2026, and picked the
drawing below from mockups in light and dark.

## Decision

- **The engine splits the stretch.** `SeparatedBy.NIDDAH` runs from the sighting to the deadline of the first day a
  hefsek can be done (`Cycle.earliestHefsekDeadline`, by her settings), and `SeparatedBy.AWAITING_HEFSEK` from there
  until a hefsek is entered. `Timeline.separatedSpans` is the one place that splits it. No date, count or ruling
  changes: she is niddah in both.
- **The calendar draws the wait as a thin crimson outline** around an almost empty band (`Tint.AWAITING_HEFSEK`,
  `drawOutlinedTint`). The crimson of the days before it stays as it was. A second, paler crimson was tried: the dates
  have to be read on a tint and the tint has to show in daylight (ADR 0018), which leaves two fills at most 1.2:1 apart,
  too close to tell. An outline differs in shape, so it is also seen without color.
- **The line has to show, not the fill.** `ContrastTest` holds the outline to `TINT_CONTRAST` on the page and on the
  month's sheet, and the dates on the fill to 4.5:1. The owner chose the softest of three lines.
- **The key and Help name it "Waiting for hefsek",** with the days before it still "Niddah".
- **Today says "Waiting for hefsek"** in place of the count once that first deadline has passed, with the next day and
  time for one (`StatusLine.AwaitingHefsek`, `NextHefsek`). While a hefsek can still be done that day it says "Hefsek
  today", as before. The word "Apart", the ring and the button do not change.

## Consequences

- Days already past are drawn this way too, as tints are worked out from the entries each time.
- After a sighting in the seven clean days a hefsek can be done the same day, so the wait begins at that day's sunset.
- A second sighting entered during the wait is part of the same period, as before, and does not turn it crimson again.
