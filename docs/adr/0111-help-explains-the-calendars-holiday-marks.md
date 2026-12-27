# 0111. Help explains the calendar's holiday marks

- Status: Accepted
- Date: 2026-12-26
- Amends: [0109](0109-holidays-on-the-calendar-from-kosherkotlin.md)

## Context

ADR 0109 gave the calendar pictures, lines and times for holidays, with nothing in the key, and left them out of Help.
The owner decided on 26 December 2026 that Help should explain them, in one short text.

## Decision

- **A note on "Read the calendar".** `how_to_calendar_note` says what a picture or a line means, that a tap on the
  candles adds the times, what the candle and the three stars beside them mean, and how to hide it all.
- **The calendar stays as it is.** Its key does not name the marks, and the button is still in the strip alone.

## Consequences

She can look up a mark she does not know. The page needs no new code, since How to finds a page's note by its name
(ADR 0096).
