# 0121. KosherKotlin first

- Status: Accepted
- Date: 2026-12-27
- Amends: [0025](0025-built-ins-first.md)

## Context

"Built-ins first" already says to use a library the app has. It says nothing about deciding or asking, and names were
missed more than once: the parshiyos were once a table of ours from the library's numbers, and the owner was asked to
choose between times without being told that the library has all of them.

## Decision

- **A hard rule of its own,** set by the owner on 27 December 2026, at the top of AGENTS.md and CONTRIBUTING.md: for a
  time, a Hebrew date, or the name of a parsha, a holiday, a fast, a month or a zman, KosherKotlin's code is read
  before anything is written, decided or asked.
- **Names too.** They come from the library's own functions, never from a typed list or a table from its numbers.
- **Two ways out.** Ours stays where the library has none, or where a decision record chose another answer: "Shabbat"
  (ADR 0077), and candle lighting and adding Hebrew months (ADR 0105).

## Consequences

Nothing in the app changes with this record. Three things from before the rule are still ours: the month names
(`hebrew_months`), the names of the times on the Zmanim page (`zman_dawn` and the others), and three calculations in
`HalachicClock` (`halfway`, `DayBoundaries.midday` and `solarMidnightAfter`). Moving them can change a text or a time
that people see, so each is a change of its own.
