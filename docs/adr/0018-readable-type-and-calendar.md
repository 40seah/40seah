# 0018. Readable type and calendar: a 12 sp floor, tested gray text, and the second date under the day number

- Status: Accepted, amended by [0064](0064-pages-scroll-where-the-room-is-short.md), [0125](0125-the-wait-for-a-hefsek-is-an-outline.md)
- Date: 2026-12-13

## Context

The app has two aims for its screens: easy on the eyes and simple to navigate. A review of the calendar against
reading research found the small text on it at or under the size and contrast people need:

- Reading stays fast only above a critical print size of about 0.2 degrees of x-height (Legge and Bigelow 2011);
  at a phone's distance of about 35 cm that is 1.2 mm. The second date in a square was 10 sp (about 1.1 mm) and
  the parsha 9 sp. Older readers need more (systematic review, PMC9376262).
- The muted gray was tested only against the page. On the tints it fell to 3.45:1, and at 60% opacity on days
  outside the month to about 2:1; WCAG asks 4.5:1 for text.
- The amber and violet-gray tints were 1.12:1 and 1.16:1 against the page and washed out in daylight.
- The second date sat in the square's corner, between two columns, and in English both dates were digits.

The full review, with sources and measurements, is in the project's "Readability review: calendar and theme".

## Decision

- **Six type sizes, none under 12 sp:** 12, 14, 16, 18, 20 and 24, all in `Theme.kt`. Screens take a style from
  the theme and never set a font size. Every style uses digits of equal width.
- **No opacity on text.** Muted text is `textMuted`, a control that is off uses `textDisabled`; both are colors
  in `Palette`. `ContrastTest` checks muted text on the page and on every tint (4.5:1), disabled text (3:1) and
  each tint against the page (`Palette.TINT_CONTRAST`, 1.3:1).
- **Colors (light theme):** muted text `#6B6872` becomes `#55525C`; the seven days' tint `#F6E7C8` becomes
  `#F0D699`; the onah tint `#E6E3EE` becomes `#DAD5E8`. The niddah tint and the dark theme keep their values.
- **A day square** shows its number at 18 sp and, when the other calendar's dates are on, that date directly
  under it: 12 sp for digits, 14 sp for Hebrew letters, because several letters look alike when small. A Hebrew
  date in a square is always in Hebrew letters, in every language, so the two dates cannot be confused. On a
  Shabbos of a Hebrew month the parsha takes that line. Days outside the month use the muted color at full
  strength.
- **Tint bands** are inset and rounded where a stretch begins, ends, or meets the edge of the week (`bandEnds`),
  and square where it runs on or meets another tint.
- **A key** under the grid names the three tints in one line.
- **Weekdays** in English are Sun to Sat; one letter each stays in Hebrew and Yiddish, where every letter differs.
- **A Today button** appears beside the month's name only away from the current month.
- **Font size:** rows grow with the phone's font-size setting. The month page follows it up to 1.5 times
  (`CapFontScale`), the most at which two digits still fit one of seven columns; text that can wrap follows it
  all the way.
- The Today button's label is drawn at full strength instead of 70%.

## Consequences

- A new text style or tint needs no new test: the contrast test reads `Palette.tints`.
- English parsha names longer than a square is wide are cut with an ellipsis, as before.
- Not done here: the calendar switch still has three states. Making it choose only the main calendar, with the
  second date as a setting, is a follow-up.
