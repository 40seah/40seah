# 0060. A heading too wide at the smallest size wraps

- Status: Accepted
- Date: 2026-12-17
- Amends: [0021](0021-calendar-sheet-and-quick-settings-strip.md)

## Context

Under ADR 0021, a heading that would not fit steps down in size (`OneLine`), to the theme's smallest size at most, and
never wraps. In a narrow space, such as a heading beside the Today chip at a large font size, a long month's name or a
Yiddish date can be too wide even at the smallest size; it then ran past its box and was cut off. Where fitted text did
wrap at a size smaller than its own, its lines kept the spacing of the larger size, with wide gaps between them.

## Decision

- **Wrap only past the smallest size.** `OneLine` steps down through the theme's sizes until the text fits on one line,
  and only where even the smallest is too wide does it wrap, at a space where there is one, so a heading is never cut
  off.
- **Line spacing follows the size.** Fitted text (`OneLine`, `WholeWords`) takes its line height as the style's own
  share of its size, which is how Compose draws an sp line height at any font scale. Text at its own size draws as
  before; text that stepped down keeps its lines as far apart, for its size, as the style asks.
- `FitTextTest.oneLineStepsDownToFitAndWrapsOnlyPastTheSmallestSize` checks one line where a smaller size fits, and a
  wrap at the space, with lines spaced for the smallest size, where none does.

## Consequences

- A heading that fits at some theme size looks as before. One that fits at none takes two lines instead of being cut
  off, so a page heading with the Today chip beside it can grow a line taller than ADR 0021 had it, and the page under
  it moves down that much. The same holds for the calendar's quick strip's label, such as the Yiddish "Dates shown"
  at large text, which now takes two lines in the strip where it was cut short.
- Fitted text that wraps at a smaller size than its own sits with tighter lines than before, such as the small round
  button's label at the largest text.
