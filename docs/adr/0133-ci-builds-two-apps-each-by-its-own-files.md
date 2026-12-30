# 0133. CI builds two apps, each by its own files

- Status: Accepted, amended by [0153](0153-each-app-is-released-when-its-version-is-new.md)
- Date: 2026-12-28
- Amends: [0009](0009-ci-and-ios-project.md), [0061](0061-each-module-tests-its-own-screens.md)

## Context

The repository now holds two apps (ADR 0132). Building and testing both for every change would make each pull request
wait for the app it does not touch. 40seah's screen tests are the slowest part of a run, and the tests that read the
project's own files were in the same task, so any file at all drew every screen again.

## Decision

- **Each Android app has a job of its own,** beside the JVM and iOS code jobs. A change to only `luach-ui` or
  `zmanimApp` skips 40seah's, and one to only `androidApp`, `ui`, `data` or `engine` skips the zmanim app's. A shared
  module, a build file or a path the lists do not know runs both. Each job uploads its own debug APK.
- **The checks of the project's files are a test run of their own,** `:ui:jvmChecksTest`, the tests in
  `app.fortyseah.ui.checks`. The files they read are their input, and no longer an input of the screen tests in
  `:ui:jvmTest`, which Gradle leaves out when nothing 40seah's screens are built from has changed. `quick` runs both.
- **`docker/dev.sh` works on either app.** `APP=zmanim` before a command makes `install` and the phone commands work on
  the zmanim app.

## Consequences

- A change to the zmanim app alone runs its own tests, the checks and its own build.
- Only 40seah's job makes a release, as before. The zmanim app's release comes with its own decision; its tags begin
  with `zmanim-v`, which its problem report already names.
- A new test that reads the project's files goes in the `checks` package, or a change to such a file does not rerun it.
