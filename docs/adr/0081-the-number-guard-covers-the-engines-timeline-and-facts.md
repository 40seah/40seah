# 0081. The number guard covers the engine's timeline and facts

- Status: Accepted, amended by [0116](0116-the-calculator-is-a-class-for-each-step.md)
- Date: 2026-12-20
- Amends: [0075](0075-halachic-numbers-are-named-outside-the-calculator.md),
  [0080](0080-the-number-guard-covers-the-zmanim-time-folder.md)

## Context

[0080](0080-the-number-guard-covers-the-zmanim-time-folder.md) has `NamedNumbersTest` check `TimelineCalculator.kt`,
`Place.kt` and the zmanim time folder. `Timeline.kt` and the engine's `facts` folder, which every screen reads, still
wrote two numbers bare that the guard catches, two onahs a day and the 2 minutes an estimated hefsek is held before a
limit, and some 1s that are clearer named: one bedikah, the day a reminder bedikah is asked for and a moment past an
entry. In the consolidation the owner asked for on 20 December 2026 they are named, and the guard covers those files
too.

## Decision

- **Where it looks.** Also `Timeline.kt` and every file in the engine's `facts` folder; the test fails if that folder
  moves.
- **Where the numbers go.** The day a reminder bedikah is asked for is on the entry that uses it,
  `BedikahOnOnah.REMINDER_ONLY`'s `awaitedFor` (Code of Jewish Family Purity, p. 69). `BedikahOnOnah` is not a setting:
  the calculator picks it. This amends 0075, which put each number on the setting options that use it and every other
  number in `FixedRules`: an option the calculator picks also keeps its own number on its entry, and only
  `REMINDER_ONLY` has one. One bedikah is `ONE_BEDIKAH`. Two onahs a day is the size of `Onah`, whose order numbers
  them. A moment, and the mikvah and hefsek held one and two moments before a limit, are `Snapshot.kt`'s `Estimates`.
  The Hebrew day whose night begins on an evening, and the reverse, are found in one place each in the zmanim module,
  `dayOfNightAfter` and `eveningBefore`, with `HalachicClock`'s `calendarDayOfNightAfter`, `lightsCandlesBeforeSunsetOn`
  and `restDayEndingOn` for that evening's facts; the engine, the zmanim page and the clock all use them.
- **What it allows.** As in 0080, with two changes. A constant may sit in a named `object` as well as a companion, as
  `Snapshot.kt`'s `Estimates.MARGIN` does; an anonymous `object :` is code, not a home for constants. The newly covered
  files may also have constants at the top level, as the zmanim files may. `TimelineCalculator.kt` keeps 0080's rule:
  its constants are in its companion only. A number other than 0 or 1 on an option's entry in these files also needs a
  named constant.

## Consequences

No result changes. `VesesOnah.bedikahAwaitedUntil` is now null, not a day after the onah, when its `bedikah` is null;
nothing reads it then.
