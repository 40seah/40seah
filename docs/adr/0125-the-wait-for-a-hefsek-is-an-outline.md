# 0125. The wait for a hefsek is an outline, not more niddah

- Status: Accepted, amended by [0129](0129-a-question-before-a-hefsek-is-kept-and-a-bedikah-not-clean-moves-it.md)
- Date: 2026-12-27
- Amends: [0018](0018-readable-type-and-calendar.md) and [0037](0037-soft-depth-and-expressive-motion.md) (the calendar's
  tints), and [0020](0020-status-first-on-today.md) (Today's lines before a hefsek)

## Context

The calendar tinted every day from a sighting to the hefsek in one crimson, and in the evening Today went on counting
them: "Niddah · day 9". When a hefsek is made late, or one that did not work is not entered, that reads as a very long
period. She is niddah all that time, but most periods have ended by then. The owner raised it on 27 December 2026, and
picked the drawing below from mockups in light and dark.

## Decision

- **The engine splits the stretch.** `SeparatedBy.NIDDAH` runs from the sighting to a hefsek or the first deadline for
  one, by her settings (`Cycle.earliestHefsekDeadline`), and `SeparatedBy.AWAITING_HEFSEK` from that deadline until a
  hefsek is entered. `Timeline.separatedSpans` is the one place that splits it. No date, count or ruling changes: she is niddah in
  both.
- **That deadline goes by where the hefsek was made,** and until there is one by where she is. It went by the city of the
  sighting, which after travel would draw a wait before a hefsek made in its time.
- **A sighting past its own day's deadline waits from the next day's.** In the seven clean days a hefsek can be done on
  the day of the sighting itself, but not when it came between candle lighting and sunset.
- **The calendar draws the wait as a thin crimson outline** around an almost empty band (`Tint.AWAITING_HEFSEK`,
  `drawOutlinedTint`). The crimson of the days before it stays as it was. A second, paler crimson was tried: the dates
  have to be read on a tint and the tint has to show in daylight (ADR 0018), which leaves two fills in the light
  palette at most 1.2:1 apart, too close to tell. An outline differs in shape, so it is also seen without color.
- **The line has to show, not the fill.** `ContrastTest` holds the outline to `TINT_CONTRAST` on the page and on the
  month's sheet, and the dates on the fill to 4.5:1. The owner chose the softest of three lines.
- **The key and Help name it "Waiting for hefsek",** with the days before it still "Niddah".
- **Today says "Waiting for hefsek"** where it counted the days past that first deadline, with the next day and time for
  one (`StatusLine.AwaitingHefsek`, `NextHefsek`). That is from a day's deadline until midnight; from then on it says
  "Hefsek today" again, as before. The word "Apart", the ring, the button and the crimson glow behind it do not change.
- **The card of a day gone by without its hefsek says "Waiting for hefsek" too,** in place of "Hefsek today".

## Consequences

- Days already past are drawn this way too, as tints are worked out from the entries each time.
- A hefsek made on its first day between candle lighting and sunset has a wait of those few minutes before it.
- A second sighting entered during the wait is part of the same period, as before, and does not turn it crimson again,
  unless it comes so late that it begins a cycle of its own.
- `Engine.RULES_NUMBER` goes up to 7, so two phones that share a calendar on different versions ask for an update.
