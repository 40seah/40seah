# 0009. CI on GitHub Actions and a generated Xcode project

- Status: Accepted, amended by [0059](0059-the-app-keeps-its-screen-through-turns-folds-and-resizes.md),
  [0092](0092-a-macos-job-that-never-got-a-runner-is-started-again.md),
  [0105](0105-kosherjava-3-1-is-the-zmanim-reference.md),
  amended by [0133](0133-ci-builds-two-apps-each-by-its-own-files.md)
- Date: 2026-12-11

## Context

The main developer works on Linux, where iOS cannot be built. The repository is private for now, where macOS runner minutes count ten times Linux minutes against the free allowance.

## Decision

A Linux job runs `./gradlew check` (unit tests, Android lint, ktlint, dependency license allow-list) and builds the Android debug and R8 release builds and the desktop app. A macOS job runs the shared tests on the iPhone simulator and builds the simulator app, but only when shared code, the iOS shell, the build or CI changed, or when started by hand. The Xcode project is generated from `iosApp/project.yml` with XcodeGen instead of committing a hand-edited `.xcodeproj`, so it can be written and reviewed on Linux. Actions are pinned to commit hashes, and the workflow token is read-only.

## Consequences

Docs-only changes do not spend macOS minutes. When the repository becomes public, Actions minutes are free and the path filter can be dropped. A Mac user runs `xcodegen generate` once before opening the project.

## Update, 2026-12-12: spend fewer minutes

M0 to M4 used about half the month's free minutes in two days, mostly on macOS. CI now:

- Runs the macOS job only on pushes to `develop` and `main` (merges), once when a pull request is opened or
  marked ready, and by hand, and only when files that reach the iPhone build changed (JVM-only tests do not).
  On the simulator it tests `engine` and `data`, compiles `location`, and builds the app, which compiles `ui`.
- No longer runs the shared tests a second time as Android host tests; they ran the same code on the same JVM.
- Runs the KosherJava comparison in full nightly (when `develop` changed that day) and when zmanim code, its
  tests or the library versions change; other runs compare a sample (`FORTYSEAH_ORACLE`).
- Skips CI for changes only to `docs/` and Markdown files.
- Times the speed tests in thread CPU time, so parallel tasks on the runner cannot fail them.

## Update, 2026-12-16: releases

A push to `main` now also signs and publishes a release from a separate job, the only one whose token may write
(ADR 0050). Every other job keeps the read-only token.

## Update, 2026-12-16: the repository is public

Actions minutes are now free, so CI is tuned for waiting time, not minutes:

- The Linux build runs as three jobs side by side, JVM, Android and iOS code, whose task lists together are
  `check` and the app builds. The iOS-code job runs on merges too, beside macOS, which compiles the same code: it
  costs no waiting time, and otherwise `develop` would never save its cache and every new branch would start it
  cold. macOS stays one job: GitHub is short of arm64 macOS runners, and cancels a job that gets none within about
  15 minutes ("not acquired by Runner of type hosted"), so a second job is a second chance to fail. Such a run is
  re-run by hand.
- Downloads are saved only after a successful build, and build outputs under a key per run attempt. The first
  run after the CI split failed early on `develop`, saved a nearly empty download cache that no later run could
  replace, and blocked its own re-run from saving its build outputs.
- Each job restores only its own caches, and saves only the build cache entries it read or wrote. Before, the
  build cache kept every entry of the past week (1.4 GB, about 3% of it used by any one run), the repository's caches
  passed GitHub's 10 GB limit, and the macOS caches were evicted before they were used again.
- The configuration cache is kept with the build cache, so unchanged build files are not configured again.
- A CI debug build is named for its pull request and run (`0.1.0+pr71.57`), or its run and commit before a pull
  request exists. The name is set lazily: read while configuring, the run number voided the configuration cache on
  every run.
- Simulator test runs are cached like JVM ones (the Kotlin plugin leaves them out), keyed on the test binary and
  the runner image, so a macOS run tests again only the modules whose code, or whose dependencies' code, changed.
- The nightly run is gone. The KosherJava comparison is deterministic, and every change that can move its result
  (zmanim code, its build file, the library versions) already runs it in full.
- `develop` finishes every run it starts (of merges waiting behind it, only the newest runs), so merges save the
  caches branches start from instead of cancelling each other.
- Each Linux job runs only when a file it reads changed: the workflow lists, per job, the files that cannot change
  its result, so a path it does not know runs every job. macOS on a merge uses the iOS job's list.
- Changes only to docs, Markdown and `docker/` start no run, except `docs/HELPERS.md` and `docs/presets/`, which
  tests read; `docs/presets/` is now also an input of `ui`'s JVM tests, so editing it runs `PresetsDocTest` again.
- A pull request's later pushes start no run of their own, and neither do `.gitignore`, `LICENSE` or Dependabot's
  settings.
- `Place.timeZone` is looked up once per place: on iOS each `TimeZone.of` reads and parses the zone's file, which
  made one simulator test take 106 seconds and every zman on an iPhone slower.
