# Tests

Source: CONTRIBUTING.md "Before you start", docs/HELPERS.md "Test fixtures", ADRs 0024 and 0159.

- Places, clocks and stores come from `:testing` (`TestPlaces`, `TestClock`, `emptyStore` and the rest), and 40seah's
  histories and stores from `:testkit` (`History`, `freshStore`). Never build your own Brooklyn, clock or in-memory
  store. A fixture two tests need goes in `:testing`, or in `:testkit` when it needs a type of 40seah's, and in
  docs/HELPERS.md.
- No test depends on timing. Time comes from a fixed clock. The exceptions are a speed test and a phone
  test.
- A phone test, a `PhoneTest` that `docker/dev.sh devicetest` runs, goes by the emulator's clock, since Android sets real
  alarms by it. `devicetest` first sets that clock to one fixed day.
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
- Never wait in real time. `settle` or `SETTLING_FRAMES` runs all motion but the celebration and the sky's opening to
  its end, but not a `delay`, which stands still on a scene's test clock. For one, pass an `UnconfinedTestDispatcher` of
  your own as `waits` to `whileComposed` or `drawingApp`, move it with `advance`, then draw again. Do so before
  asserting that something does not appear.
- Sweep only when the layout is what the test checks. Test what a screen does once, in one window.
- See a new test fail before you trust it: run it without the fix or feature, or with the code it checks broken on
  purpose, and say in the pull request which you did.
- Fixtures are synthetic and say so. Never commit a real history.
- A test name says what holds, as a sentence: `aSharedModulesPackagesBeginWithItsName`, not `testPackages2`.
- Never weaken, skip or delete a check test (`DesignRulesTest`, `StringsTest`, `HelpersDocTest` and the like) to
  make a change pass. Never raise a count or add an exemption without saying why in the pull request.
