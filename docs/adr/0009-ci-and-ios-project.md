# 0009. CI on GitHub Actions and a generated Xcode project

- Status: Accepted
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
