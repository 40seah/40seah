# engine: 40seah's calculator, its halachic rules

These rules add to the root AGENTS.md, which applies here too. Read the file below before you change a file here.

- @../docs/rules/40seah.md (what may change, and with what source)

The reasons are in docs/decisions/calculations.md and minhagim.md, with vestos.md, travel.md and hefsek-to-mikvah.md.
`SettingsTest`, `PresetTableTest` and `GoldenFixtureTest` check part of this.

## What a rule change touches

- A setting is a key in `SettingsCodec.rules`. A fixed number is in `FixedRules`, or on the entry of the options that use
  it (a setting's, or one the calculator picks), with its source there. Never a literal.
- Raise `Engine.RULES_NUMBER` by one, once in each change that makes the app answer differently: a rule, a preset's value
  or a calculation. Two phones that share a calendar compare it to warn that they may differ, and the app compares it
  after an update to show her the entries that count for another day. `RulesNumberTest` fails when a preset
  or a golden fixture changed and its line in `engine/src/jvmTest/resources/rules-number.txt` did not, and prints the
  line to write. A new fixture for an answer that did not change takes the number as it is.

## How the engine is written

- Every question (the day of a moment, a count, a deadline, a period's end, when she is separated) has exactly one
  function, and everything else is derived from it. Before writing a calculation, find the one that answers it; a
  second way to the same answer, even a matching one, is a bug.
- `Engine.computeTimeline` stays one pure function of entries, settings, her place and the places she left: no
  clock, no I/O, no platform call, no stored result. A rule change recalculates history; it never migrates stored results.
- The engine flags a case it cannot decide (a pending shailah, bein hashmashos, a missing entry). It never guesses.
- Every preset's values are read from `docs/presets/presets.md`, never written in code, but for what
  the owner fixed there until it becomes a setting. Rule classes have no
  default values; a new rule is set first in `Presets`' start, then in every root preset's cell, or the table is
  refused. Never add a default to a rule class. A child preset with no cell takes its root's value.
- A settings key is never reused when its values change meaning. Make a new key; the old one is read as unknown. An
  option whose number changes gets a new key and new text too.
- A new list in `Timeline` also goes into `Engine.workings`, which a tester's full report shows.
- Onahs are named by Hebrew day and onah (`OnahSlot`). Never count them in civil days or hours.
- The `calculator` folder, `Timeline.kt` and the `facts` folder write no number but 0 and 1 outside a named constant:
  in the calculator, in a companion only; in the others, in a companion or named object or at the top level.
  `NamedNumbersTest` checks it.
- The calculation is in the `calculator` folder, a class for each step. `TimelineCalculator` makes the
  steps, runs them in order, starts over when a first pass shows it must, and puts the `Timeline` together.
  `SevenDayBedikos` has the day each bedikah counts for and the days that count as missed. `SeparationWalk` takes the
  entries one by one: niddah, the seven days, before the mikvah, permitted, and each period's cycle. What of them sets
  vestos it hands to `VestRecord`. `KavuaPatterns` and `KavuaFinder` find the vest kavuas and follow each as a
  `SetKavua`, `VestosProjection` works out the onahs with their reasons, `MikvahNightOnahs` what an onah does on mikvah
  night, and `OnahBuilder` the onahs of the timeline, each as long as `OnahsAfterTravel` says after a trip. `Flows`,
  `MonthDates`, `BeinonisCount` and `OnahWindows` answer what several steps ask. A new rule goes into the step it
  belongs to; a question two steps ask gets one function, in the class both read. A step reads another's lists and
  never writes them: show a list as `List`, `Set` or `Map` over a field only its class can change.
- The flags are one set, kept in the order the steps raise them, and the timeline sorts them by their time. So the
  order of the steps decides which of two notes at the same moment comes first: keep it.
- A fact tells a time to the minute: a deadline or a start by `roundedEarlier`, what permits by `roundedLater`, an onah
  by its `told`. Work out and compare with the exact moment. A new told time gets a line in
  `RoundedMinutesTest`.
- Hebrew dates, months and parshiyos are KosherKotlin's own types, used directly. Never wrap them in
  types of your own.

## Tests

- Golden fixtures in `engine/src/jvmTest/resources/fixtures` follow its README. They are synthetic and say so in
  `notes`. Never commit a real history, a real person's dates, a name or a note.
- A test takes its time from `TestClock` or a fixed instant, never from the wall clock.
