# 0078. The days of onah beinonis are fixed rules

- Status: Accepted; amended by [0080](0080-the-number-guard-covers-the-zmanim-time-folder.md)
- Date: 2026-12-20
- Amends: [0075](0075-halachic-numbers-are-named-outside-the-calculator.md)

## Context

[0075](0075-halachic-numbers-are-named-outside-the-calculator.md) put the calculator's halachic numbers in `FixedRules`,
or on the option that states them, but left the days of onah beinonis as constants beside the reason they name
(`Reason.OnahBeinonis.DAY_30` and `DAY_31` in `Timeline.kt`). More than one setting counts by them: the days kept
(`vestos.onah-beinonis-days`), the long cycles (`vestos.long-cycles`, which measure from day 30 and past day 31), the
bedikah after onah beinonis (`vestos.beinonis-bedikah-days`) and a vest's onah on mikvah night
(`separation.vest-onah-on-mikvah-night`, through the lighter second day). In the consolidation the owner asked for on 20
December 2026, they are given the home 0075 gives numbers no single option owns.

## Decision

- **In `FixedRules`.** `FixedRules.beinonisDay` (30) and `beinonisSecondDay` (31), counting the day of the sighting as
  day 1 (SA 189:1; Bneh Beisecha 8:13), valued in `FixedRules.SHARED`. The calculator reads them for the days kept, the
  long cycles, and the second day's lighter rules on mikvah night (Bneh Beisecha 18:6) and for its bedikah (11:1), which
  `isSecondDay` in `TimelineCalculator` now works out. `Reason.OnahBeinonis` no longer carries the two constants or
  `isDay31`. Those who hold onah beinonis is day 31 alone (Chavas Daas, Igros Moshe YD 3:50) are an option of
  `vestos.onah-beinonis-days`, not a different count, so the count itself stays fixed.
- **Options that name the days keep their names.** `BeinonisDays.DAY_30`, `DAY_31`,
  `BeinonisBedikahDays.DAYS_30_AND_31`, `EarlyPregnancyBeinonis.DAY_30`, `LongCycles.AFTER_THREE_PAST_30` and the
  strings that say "day 30" name these numbers, as "seven clean days" names `cleanDays`; a preset that ever counted
  other days would change them too (0075).
- **Days 60 and 90** of `EarlyPregnancyBeinonis.DAYS_60_AND_90` stay on that option, the only one that uses them, now
  with their source (DT p. פד).
- **A guard.** `CalculatorNumbersTest` (ui, beside the other source checks) fails when `TimelineCalculator.kt` writes a
  number other than 0 or 1, the end of a range included, outside its companion, whose end it finds by its braces.
  `SourceScan.lineHits` gives it and `SharedModulesTest` their `path:line: hit` lines.
- **Sources.** SA 189:1 for the count, and the second day's bedikah (11:1) beside its mikvah night (18:6), are cited
  beside the code for the first time; with DT p. פד they wait for the rav's review.

## Consequences

Nothing the engine computes changes, and no setting, stored data or text changes. `FixedRulesTest` pins the two days and
shows the days kept follow them; the long cycles and the second day read the same two fields.
