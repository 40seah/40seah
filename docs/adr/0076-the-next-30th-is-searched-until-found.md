# 0076. The next 30th is searched until it is found

- Status: Accepted; amended by [0086](0086-the-stricter-side-until-her-rav-answers.md), which keeps a vest kavua
  of the 30th past a month with no 30th only lechumra; and by [0152](0152-the-app-sets-every-vest-kavua-by-itself.md),
  where a date that steps goes by the month that follows and `DILUG_MONTHS_SEARCHED` is gone
- Date: 2026-12-20
- Amends: [0075](0075-halachic-numbers-are-named-outside-the-calculator.md)

## Context

The engine finds "the same day in the next month that has it" with `nextMonthDate` in `TimelineCalculator`. It looked
only three months ahead (`MONTHS_SEARCHED`), and [0075](0075-halachic-numbers-are-named-outside-the-calculator.md)
recorded that this decides results. In a year whose Cheshvan and Kislev both have 29 days, as 5784, Teves has 29 as
always, so after 30 Tishrei the next 30th is 30 Shevat, four months on, and the search found none. So the Chassidish
missing-30th setting (`BOTH_AND_NEXT_30TH`, BB 10:5 n. ג, chosen in [0031](0031-booklet-rules-fixed-in-code.md)) lost
its next 30th; a vest kavua of the 30th, or a sirug of it, stopped being followed there, so it was never kept again and
never uprooted, and went on cancelling onah beinonis; and a pattern of the 30th through Tishrei was never found. The
owner asked on 20 December 2026 for this to be fixed as its own step.

## Decision

- **No bound.** `nextMonthDate` looks through the months that follow until one has the day, with no count of months. The
  calendar ends the search: Tishrei, Shevat, Nisan, Sivan and Av always have 30 days, so no more than three months of 29
  days come in a row (Cheshvan, Kislev and Teves in a year short in both). A day up to the 29th is in the very next
  month. `MONTHS_SEARCHED` is gone; `nextMonthDate` no longer returns null and `monthDates` no longer ends.
- **What it changes.** Only results whose search for the next 30th passed three months of 29 days, which only a 30
  Tishrei before Cheshvan, Kislev and Teves of 29 days does:
  - the next 30th of `BOTH_AND_NEXT_30TH` is kept (30 Shevat), after a sighting on that day and when a date carried from
    an earlier flow lands on it;
  - a vest kavua of the 30th, or a sirug of it, goes on to its later dates. A period on one is a hit: not flagged off
    the pattern, and it can bring an uprooted kavua back and ends the earlier vestos as any period on a kavua does.
    Their misses count, so it can be uprooted; once it is, onah beinonis and the vestos it set aside are kept again, its
    off-pattern flags stop, and the same pattern can be found again. Its later dates can also move mikvah night;
  - a date of the 30th or a sirug of it is found across those months. Under `AUTOMATIC_SIMPLE` a date of the 30th found
    this way is a vest kavua by itself, which sets onah beinonis aside and keeps an earlier uprooted kavua from coming
    back; a sirug is only offered;
  - the new next 30th is carried a month again, like any yom hachodesh, when it falls in a later flow.
- **Not the dilug of the date.** A dilug of the date finds the month after a period, and its next date, through the same
  search, but it should take the very next month, not the next one that has the day; with no bound it would link 30
  Tishrei to Shevat and follow a dilug due on 30 Tishrei four months on. Until it takes the very next month, the next
  step, it keeps the old three months through one named stand-in, `DILUG_MONTHS_SEARCHED` (`dilugMonthDate`), so none of
  its results change. Only the date, the sirug, their patterns and the missing 30th use the search with no bound.
- **The app's reading.** BB 10:5 n. ג speaks of one month of 29 days between (30 Nisan, then 30 Sivan), and says the
  matter is not clearly explained in the poskim. Reaching the next 30th past three such months, and a pattern of the
  30th that skips months without it (as it already did past one or two), are the app's reading.
- **Tests.** `NextThirtiethTest` checks that Cheshvan, Kislev and Teves 5784 have 29 days, that the kavua of the 30th is
  kept on 30 Shevat and uprooted after 30 Nisan, that the date and the sirug are found through 30 Tishrei, and pins the
  dilug of the date as it was. Golden fixture `27-next-30th-four-months-on.json` keeps 30 Shevat, with its Or Zarua,
  after a sighting on 30 Tishrei 5784. All synthetic. The fixture and the kavua, date and sirug checks failed before the
  change; the dilug pin fails without the stand-in.

## Consequences

No setting, preset value or text changes, and no stored data. Every earlier test and golden fixture gives the same
result.
