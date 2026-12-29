# 0061. Each module tests its own screens, with drawing support in :screenkit

- Status: Accepted,
  amended by [0133](0133-ci-builds-two-apps-each-by-its-own-files.md),
  amended by [0159](0159-the-checks-run-before-a-push-and-shared-fixtures-stand-alone.md)
- Date: 2026-12-17
- Amends: [0014](0014-screens-theme-and-languages.md), [0039](0039-shared-modules-for-a-zmanim-app.md)

## Context

ADR 0039 kept every screen test in `:ui`, because the support that draws off screen lived in `ui`'s tests. So the
tests of `design`'s pieces and of the zmanim page sat in 40seah's module, and a zmanim app built on the shared modules
would have had no way to draw its own screens in a test. ADR 0014 had every image written to `ui/build/screenshots`.

## Decision

- **`:screenkit` holds the drawing support.** A test-only module, like `:testkit`, holds `ScreenshotTests`, `themed`,
  `lightAndDark`, `inLanguage`, `inEveryLanguage`, `composed`, `nodesDrawn`, `textsOf`, `layoutsOf` and `textsDrawn`,
  moved from `ui`'s tests. `nodesDrawn` now reads Compose's own `getAllSemanticsNodes` rather than walking the tree by
  hand. Every module with screens has it in its JVM tests, by the root build. 40seah's own fixtures (`TodayShot`, the
  do-nothing actions, `add`) stay in `ui`'s tests. `:screenkit` is a shared module: `SharedModulesTest` reads it, and
  now reads the shared modules' tests too, since a zmanim app carries them with the code.
- **Each module tests its own screens.** The design pieces' tests (`ListRowTest`, `HomePagerTest`, `MonthSpanTest`,
  `FitTextTest`, `SaveFileButtonTest`, `SecretFieldTest`, the date picker's) move to `:design`, with design's own
  text in place of 40seah's; the zmanim page's moves to `:zmanim-ui`. The round button is 40seah's, so its test stays.
- **The zmanim day is shared.** `zmanimDay` in `:zmanim-ui` builds a day's page from a `HalachicClock`, whose rules
  are now public, for 40seah's `AppModel` and the zmanim page's test alike; `startingShitos` in `:testkit` gives the
  luach times a phone starts with.
- **Images go to each module's `build/screenshots`,** found from the folder Gradle runs that module's tests in rather
  than a path the build passes; CI uploads them all, and `docker/dev.sh screenshots` runs every module with screens.

## Consequences

- No screen changes: the images are the same, in other folders.
- A zmanim app's tests draw with `:screenkit` as 40seah's do.
- `:testkit` still holds niddah fixtures, so a zmanim app cannot take it yet; that is its own change.
