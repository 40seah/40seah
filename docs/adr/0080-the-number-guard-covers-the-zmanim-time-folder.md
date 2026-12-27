# 0080. The number guard covers the zmanim time folder

- Status: Accepted; amended by [0081](0081-the-number-guard-covers-the-engines-timeline-and-facts.md) and
  [0116](0116-the-calculator-is-a-class-for-each-step.md)
- Date: 2026-12-20
- Amends: [0078](0078-the-days-of-onah-beinonis-are-fixed-rules.md)

## Context

[0078](0078-the-days-of-onah-beinonis-are-fixed-rules.md) added `CalculatorNumbersTest`, now `NamedNumbersTest` since it
covers more than the calculator, which fails when `TimelineCalculator.kt` writes a number other than 0 or 1 outside its
companion. The zmanim module's time folder, which works out the times every calculation stands on, and its place code,
still wrote some numbers bare, or wrote one number in several places: noon, the default 72 and 18 minutes, the twilight
and place bounds, the tenth of a degree, a Hebrew year's thousands, a cache's size, degrees to radians, the halfway
point between two times, Rabbeinu Tam's 13/16 and the city grid's rows and columns. In the consolidation the owner asked
for on 20 December 2026 they are named once each, and the guard covers `Place.kt` and the time folder. Two records were
numbered 0078 by that day's merges; the earlier-merged one, on onah beinonis's days, keeps 0078, and the one on
"Shabbat" is now [0077](0077-shabbat-in-english-text.md).

## Decision

- **Where it looks.** `TimelineCalculator.kt`, `Place.kt` and every file in the zmanim module's `time` folder, so a new
  file there is checked too; the test fails if that folder moves. The rest of the `place` folder (the city list's file
  format and geometry) is not covered, though its grid and limits now come from `Place.kt`'s `LATITUDES` and
  `LONGITUDES`.
- **What it allows.** 0 and 1 in any form (`0.0`, `1L`, `1f`; `-1` too, as the 1 after a minus), and a number on a named
  constant: an upper-case `val` declared on one line with no modifier but `private`, `internal` or `const`. In
  `TimelineCalculator.kt` it must be in a companion object, which is stricter than before: the whole companion was
  exempt, and now only constant lines in any companion there are. In the zmanim files it may also be at the top level. A
  companion's end is found by its braces, with comments, strings and char literals blanked first. A number inside a
  string template, or on a constant line inside a function in a companion, is not seen.
- **Where the zmanim numbers go.** The zmanim module is shared and holds no niddah rule (ADR 0039), so it cannot read
  `FixedRules`. Its numbers are named beside what uses them. `TimeRules.RABBEINU_TAM_MINUTES` (72) is Rabbeinu Tam's
  span: the default nightfall and havdalah (ADRs 0010 and 0031), the twilight editor's usual minutes, and
  `HalachicClock`'s stand-in where sunset or a nightfall in degrees is missing and no sunrise follows.
  `HalachicClock.FALLBACK_DAWN_MINUTES`, 72 minutes before sunrise as the luach's `alos72`, is a different zman and has
  its own constant. `HalachicClock.kt`'s `MIL_SIXTEENTHS` over `SIXTEENTHS` is Rabbeinu Tam's bein hashmashos, 3¼ of 4
  mil (ADR 0047). The 18 minutes of candle lighting are `TimeRules`' too (ADRs 0010 and 0042). None of the 72s, the 18
  and the 13/16 has a sefer cited yet.

## Consequences

No value and no result changes. Some exception messages for developers now print their bound as a range.
