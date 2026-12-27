# Tests

Source: CONTRIBUTING.md "Before you start", docs/HELPERS.md "Test fixtures", ADR 0024.

- Places, clocks, stores and histories come from `:testkit` (`TestPlaces`, `TestClock`, `freshStore`,
  `History`, `sampleCycle` and the rest). Never build your own Brooklyn, clock or in-memory store. A fixture two
  tests need goes in `:testkit` and in docs/HELPERS.md.
- No test depends on timing. Time comes from a fixed clock. The one exception is a speed test.
- A speed test times with `fastestCpuTime` and a budget through `scaledBudget`. Never wall-clock time, never a
  fixed number of runs.
- A long loop runs in full only when `thorough` says so, so the iPhone simulator stays fast.
- Screen tests draw with `ScreenshotTests`, `themed`, `lightAndDark` and `inLanguage` from `:screenkit`, and check
  pixels or text, never whole images. A screen-drawing fixture two modules' tests need goes in `:screenkit`.
- Sweep pages through windows, font sizes or languages once. Put every check on them in the `check` of `drawnWhole` or
  `wholeInEveryWindow`, or read one scene from `whileInWindow`; never repeat a sweep for another check.
- Never create an `ImageComposeScene` of your own; the helpers in `:screenkit` close theirs, and
  `DesignRulesTest.onlyScreenkitOpensAScene` checks it. Close every frame `render` or `runOn` hands you, with `use` or
  `usePixels`: unclosed ones once filled the machine's memory.
- Never wait in real time. `settle` or `SETTLING_FRAMES` runs all motion but the celebration to its end, but not a
  `delay`, which stands still on a scene's test clock. For one, pass an `UnconfinedTestDispatcher` of your own as
  `waits` to `whileComposed` or `drawingApp`, move it with `advance`, then draw again. Do so before asserting that
  something does not appear.
- Sweep only when the layout is what the test checks. Test what a screen does once, in one window.
- See a new test fail before you trust it: run it without the fix or feature, or with the code it checks broken on
  purpose, and say in the pull request which you did.
- Fixtures are synthetic and say so. Never commit a real history.
- A test name says what holds, as a sentence: `aShailahAnsweredNiddahSetsNoVestos`, not `testShailah2`.
- Never weaken, skip or delete a check test (`DesignRulesTest`, `StringsTest`, `HelpersDocTest` and the like) to
  make a change pass. Never raise a count or add an exemption without saying why in the pull request.
