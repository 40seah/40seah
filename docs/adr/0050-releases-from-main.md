# 0050. Releases are signed and published by CI on a push to main

- Status: Accepted; builds on [0008](0008-branching.md), amends [0009](0009-ci-and-ios-project.md), amended by [0054](0054-releases-squashed-from-develop.md)
- Date: 2026-12-16

## Context

`main` is the release branch (ADR 0008). The owner decided on 16 December 2026 that a merge to `main` should
publish a release with the app, with no manual build or signing step, and that the version is bumped by hand on
`develop`, never by CI. Google Play signs the app for users with its own key (Play App Signing); the key we hold is
the upload key, which Play can replace if it leaks.

## Decision

- A push to `main` runs the usual CI build and tests. Its Linux job builds the release APK, as on every merge, and
  also the Play bundle (AAB), both unsigned. It restores neither CI cache, so the release is compiled from clean:
  `develop` is the default branch and is not protected, so what its runs leave in the caches is not reviewed.
- A separate `release` job, which runs only after that job passes, signs both with the upload key (apksigner for
  the APK, jarsigner for the bundle, as Google documents), checks both signatures, tags the commit
  `v<versionName>` and publishes a GitHub pre-release with both files (pre-releases until the app is public, like
  `v0.1.0`). Its generated notes start at the previous `v*` tag, so a city list release in between does not cut
  them short. It runs none of the repository's code, and it is the only job with write access.
- The upload key lives only in the GitHub environment `release`, whose deployment branches are limited to `main`,
  as four secrets: `RELEASE_KEYSTORE_BASE64` (the keystore file, base64), `RELEASE_KEYSTORE_PASSWORD`,
  `RELEASE_KEY_ALIAS` and `RELEASE_KEY_PASSWORD`. GitHub, not the workflow file, keeps it from other branches. The
  Gradle build never sees the key, so F-Droid's own build and every local build are unchanged.
- The job fails with a clear error, before signing, if a secret is missing or the tag `v<versionName>` exists, so a
  merge to `main` without a version bump publishes nothing.
- A release run on `main` that has started always finishes, so a release is never left half published.
- The release does not wait for the iPhone job: only the Android app is released for now.

## Consequences

- The environment `release` must be created, with its branch limit, before the first merge to `main`: if the job
  runs first, GitHub creates the environment itself, with no limit.
- Each release needs `versionName` and `versionCode` bumped together on `develop` before it is merged to `main`:
  Play rejects a `versionCode` it has seen, though only at upload. Upload to Play stays manual, from the AAB on
  the release.
- The APK on GitHub is signed with the upload key, while Play installs carry Google's app signing key, so a phone
  cannot move between the two without uninstalling, which loses its data. F-Droid signs with its own key too.
- A leaked upload key can be replaced on Play, but anyone holding it could sign an update that GitHub APK installs
  accept. A separate key for the GitHub APK would limit that to those installs, at the cost of four more secrets.
