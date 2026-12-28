# engine: halachic rules

These rules add to the root AGENTS.md, which applies here too.

Source: AGENTS.md "Halachic rules", CONTRIBUTING.md "Before you start", ADRs 0011, 0031, 0041, 0044, 0048, 0083,
0116.
`SettingsTest`, `PresetTableTest` and `GoldenFixtureTest` check part of this. To change a rule, use the
`rule-change` skill.

## What may change, and how

- Never change a rule's value, a default or what the engine computes without a source (sefer, siman, seif or page)
  and test cases in the same change. If you have no source, stop and ask. Never pick a value yourself.
- A rule where anyone holds otherwise is a setting in `SettingsCodec.rules`, valued in every root preset, with its
  sources, in the table of rulings, `docs/presets/presets.md` (ADR 0083). Only what nobody disputes is fixed in code
  (or what the owner fixed until it becomes a setting, marked so in its row, ADR 0082):
  a number in `FixedRules`, or on the entry of the options that use it (a setting's, or one the calculator picks), with
  its source there (ADRs 0075, 0081). Never a literal.
- Never change a Chassidish value silently. If you must, say so at the top of the pull request with the source,
  and update `SettingsTest.theChassidishDefaultsAreUnchangedByThisRelease` in the same change.
- Raise `Engine.RULES_NUMBER` by one, once in each change that makes the app answer differently: a rule, a preset's value
  or a calculation. Two phones that share a calendar compare it to warn that they may differ, and the app compares it
  after an update to show her the entries that count for another day (ADR 0124). `RulesNumberTest` fails when a preset
  or a golden fixture changed and its line in `engine/src/jvmTest/resources/rules-number.txt` did not, and prints the
  line to write. A new fixture for an answer that did not change takes the number as it is.
- Every rule change needs review by the project's rav. The owner asks him privately: say it to the owner, never in the
  repository or a pull request (`docs/rules/privacy.md`).

## How the engine is written

- Every question (the day of a moment, a count, a deadline, a period's end, when she is separated) has exactly one
  function, and everything else is derived from it. Before writing a calculation, find the one that answers it; a
  second way to the same answer, even a matching one, is a bug.
- `Engine.computeTimeline` stays one pure function of entries, settings and place: no clock, no I/O, no platform
  call, no stored result. A rule change recalculates history; it never migrates stored results.
- The engine flags a case it cannot decide (a pending shailah, bein hashmashos, a missing entry). It never guesses.
- Every preset's values are read from `docs/presets/presets.md`, never written in code, but for what
  the owner fixed there until it becomes a setting (ADRs 0082 and 0122). Rule classes have no
  default values; a new rule is set first in `Presets`' start, then in every root preset's cell, or the table is
  refused. Never add a default to a rule class. A child preset's empty cell takes its root's value.
- A settings key is never reused when its values change meaning. Make a new key; the old one is read as unknown.
- Onahs are named by Hebrew day and onah (`OnahSlot`). Never count them in civil days or hours.
- The `calculator` folder, `Timeline.kt` and the `facts` folder write no number but 0 and 1 outside a named constant:
  in the calculator, in a companion only; in the others, in a companion or named object or at the top level.
  `NamedNumbersTest` checks it (ADRs 0080, 0081, 0116).
- The calculation is in the `calculator` folder, a class for each step (ADR 0116). `TimelineCalculator` makes the
  steps, runs them in order, starts over when a first pass shows it must, and puts the `Timeline` together.
  `SevenDayBedikos` has the day each bedikah counts for and the days that count as missed. `SeparationWalk` takes the
  entries one by one: niddah, the seven days, before the mikvah, permitted, and each period's cycle. What of them sets
  vestos it hands to `VestRecord`. `KavuaPatterns` and `KavuaFinder` find the vest kavuas and follow each as a
  `SetKavua`, `VestosProjection` works out the onahs with their reasons, `MikvahNightOnahs` what an onah does on mikvah
  night, and `OnahBuilder` the onahs of the timeline. `Flows`, `MonthDates`, `BeinonisCount` and `OnahWindows` answer
  what several steps ask. A new rule goes into the step it belongs to; a question two steps ask gets one function, in
  the class both read. A step reads another's lists and never writes them: show a list as `List`, `Set` or `Map`
  over a field only its class can change.
- The flags are one set, kept in the order the steps raise them, and the timeline sorts them by their time. So the
  order of the steps decides which of two notes at the same moment comes first: keep it.
- A fact tells a time to the minute: a deadline or a start by `roundedEarlier`, what permits by `roundedLater`, an onah
  by its `told` (ADR 0126). Work out and compare with the exact moment. A new told time gets a line in
  `RoundedMinutesTest`.
- Hebrew dates, months and parshiyos are KosherKotlin's own types, used directly (ADR 0032). Never wrap them in
  types of your own.

## Tests

- Golden fixtures in `engine/src/jvmTest/resources/fixtures` follow its README. They are synthetic and say so in
  `notes`. Never commit a real history, a real person's dates, a name or a note.
- A test takes its time from `TestClock` or a fixed instant, never from the wall clock.
