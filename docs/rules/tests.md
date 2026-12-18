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
- Fixtures are synthetic and say so. Never commit a real history.
- A test name says what holds, as a sentence: `aShailahAnsweredNiddahSetsNoVestos`, not `testShailah2`.
- Never weaken, skip or delete a check test (`DesignRulesTest`, `StringsTest`, `HelpersDocTest` and the like) to
  make a change pass. Never raise a count or add an exemption without saying why in the pull request.
