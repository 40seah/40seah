# 0113. The calendar never scrolls, and its times always show

- Status: Accepted, amended by [0112](0112-the-month-calendar-in-a-module-of-its-own.md)
- Date: 2026-12-26
- Amends: [0021](0021-calendar-sheet-and-quick-settings-strip.md),
  [0064](0064-pages-scroll-where-the-room-is-short.md), [0109](0109-holidays-on-the-calendar-from-kosherkotlin.md)

## Context

ADR 0109 left a time out of its square where it did not fit, which it took to be rare: a very small screen or very
large text. It was not. A square is a seventh of the screen, so on an ordinary phone with the text set a little
larger, or whose own font has wide digits, no time fit across, and none showed in any month. The candles button then
seemed to do nothing.

ADRs 0021 and 0064 let the month scroll where its weeks do not fit. Room for the times would have made it scroll more
often. The owner decided on 26 December 2026 that the calendar does not scroll: it finds another way, or says that the
screen is too small. Seeing it with both calendars' dates and the times, the owner also decided that they are too much
together: she can have one or the other.

## Decision

- **A month is whole on its sheet.** `WholeWeeks` gives the weeks the height the heading, the days' names and the key
  leave. What a week shows gives way to its height, down to `WeekLines.LEAST_WEEK`, 48 dp, which any phone from 320 by
  568 dp up has when held upright, at any text size, with buttons under the page or without.
- **The times or the other dates, never both.** `AppModel.holidaysShown` has no times while the other calendar's dates
  show, and tapping the candles to the times puts those dates away. The times come back when the other dates go.
- **What gives way, in order.** The ring around a number closes in, and then a holiday's picture becomes its line. The
  text of the weeks grows with the phone's setting only as far as all of it fits. Where it does not fit at normal text,
  the key goes, since Help explains the colors, and then the parsha's line, and then the heading's text is of normal
  size. The weeks' text is never made smaller than normal to fit. `WeekLines` holds the rules of a week, decided once
  for all of a month's weeks.
- **Across, a time gives way in size.** Its text grows only as far as its square is wide, with a gap to the next day's.
  Where even normal text does not fit beside its candle or stars, the time stands alone. A Friday's is always candle
  lighting, and Shabbat's always its end; on any other day it is the end of Yom Tov, or candle lighting on the day
  before. A screen reader names it either way.
- **Pulled down, the month stays.** The strip of icons takes from the sheet's height. The weeks give way to it as above,
  and then the last of them goes under the page's foot until the strip closes, as the sheet itself is pulled down.
- **Where no month fits, it says so.** On a phone on its side or in half a screen six weeks would be too short to tap,
  and in a very narrow window no time fits. The sheet keeps its heading, and says to turn the phone upright or make the
  window bigger (`calendar_no_room`). A month of five weeks shows wherever five fit.
- **The tour's calendar has a whole month.** On its pages that show the calendar, the `Showcase` lays the app out no
  lower than the smallest phone (`Sizes.ShowcasedScreen`), and draws it smaller to fit its frame.
- **Two exceptions.** ADR 0064's rule that no page asks whether it fits holds for every other page. Here the heights are
  the theme's own line heights, not an estimate, and the parts around the weeks are measured by the layout itself. And
  only here is text sized by hand (`docs/rules/screens.md`), since a month's weeks have to agree on one size.

## Consequences

- Held upright, every phone shows the times whenever the candles are filled (`TabsScreenshotTest` checks every window,
  at normal and the largest text, in every language, and that nothing scrolls; `WeekLinesTest` checks the order).
- A phone on its side no longer shows the month. It showed about one week at a time before.
- On the smallest phones a Hebrew month can lose its parshiyos.
- No scroll brings today's week into view, since every week is in view.
