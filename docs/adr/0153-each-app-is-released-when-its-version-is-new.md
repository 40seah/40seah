# 0153. Each app is released when its version is new

- Status: Accepted
- Date: 2026-12-29
- Amends: [0050](0050-releases-from-main.md), [0054](0054-releases-squashed-from-develop.md),
  [0132](0132-the-zmanim-app.md), [0133](0133-ci-builds-two-apps-each-by-its-own-files.md)

## Context

A push to `main` signs and publishes 40seah (ADR 0050). The zmanim app is in `develop` with a version, changelogs and an
upload key of its own, but nothing released it (ADR 0133). The owner approved the plan for two apps' releases on
27 December 2026: one merge can release one app or both.

## Decision

- **The version decides.** On a push to `main`, the job "Decide what to run" lists each app whose `versionName` has no
  tag yet: `v<versionName>` for 40seah, `zmanim-v<versionName>` for the zmanim app. If neither is new, it fails with a
  clear error, before anything is built.
- **One release job for each app on the list.** What differs between the apps is in that list, `releases` in `ci.yml`:
  the module, the changelog the notes are read from, the names of the files, the tag and the title, and the start of the
  secrets' names. The zmanim app's key is in the same `release` environment as 40seah's, in secrets that begin with
  `ZMANIM_RELEASE_`. Every Linux build and test of both apps passes before either is signed. After that, one app's
  failure does not stop the other, and its job is run again by hand.
- **The release is recorded in `develop` once,** after every app on the list is published, under all their tags.
- **An app's own job builds its release,** also when none of its files changed in the merge.

## Consequences

- The zmanim app's first version, 1.0.0, has no tag yet, so the first merge into `main` after this change publishes it,
  also one that is meant for 40seah.
- After that, to release one app, only its version and changelogs change. A merge that carries work on the other app
  without a new version for it does not release that work.
- The zmanim app is released for Android only. Its iPhone app is not made yet.
