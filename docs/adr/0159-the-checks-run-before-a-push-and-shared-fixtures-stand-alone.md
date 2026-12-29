# 0159. The checks run before a push, and the shared fixtures stand alone

- Status: Accepted
- Date: 2026-12-29
- Amends: [0024](0024-helper-list-and-shared-test-fixtures.md),
  [0039](0039-shared-modules-for-a-zmanim-app.md), [0052](0052-docker-development-environment.md),
  [0061](0061-each-module-tests-its-own-screens.md), [0107](0107-places-and-storage-in-modules-of-their-own.md)

## Context

CI's JVM job took 8 to 14 minutes, most of it for tests that draw every page, and a pull request waited for it though
the same tests had passed on the machine it was written on. Every change to 40seah's `engine` or `data` drew the zmanim
app's pages again too, since `:testkit`, which every module's tests used, depends on `:data`. Each run also kept all it
drew, some 450 MB, for two weeks. The pre-push hook ran only `quick`, on the host, where nothing is installed to run it
with (ADR 0052). The owner decided on 29 December 2026 to rely more on the checks run before a push, and to keep CI's.

## Decision

- **The pre-push hook runs `docker/dev.sh ci`:** every check of CI's Linux jobs on a branch, those for the desktop app,
  the licenses, the iOS code and now the relay included, and the KosherJava comparison always in full. Gradle leaves out
  what has not changed since it last passed, so after a run by hand the hook takes seconds. It runs for a push of
  documents too, as tests read some of them.
- **Full runs take turns** over every worktree of a machine (`quick`, `ci` and `screenshots`), and an idle Gradle daemon
  ends after a minute: several at once used up a machine's memory.
- **All worktrees' containers are in one slice,** `fortyseah.slice`, beside the 16 GB each may use. It has no limit
  until someone sets one, as docker/README.md says how; the owner chose 40 GB for a machine with 64.
- **Fixtures of either app are in `:testing`,** which depends on `:store` and holds no word of 40seah's: `TestPlaces`,
  `TestClock`, `emptyStore`, `settingsIn`, the clocks, `PhoneTest` and the timers. `:testkit` keeps what needs 40seah's
  types: `History`, `Couple`, `freshStore`. Only `engine`, `data`, `ui` and `androidApp` test with it.
- **`:testkit` adds to `:testing`'s package,** the one exception to a package for each module (ADR 0107): neither ships,
  and a test finds both kinds in one place. `SharedModulesTest` allows that package alone, and no file name twice.
- **The screen tests of both apps run in four processes,** as 40seah's did, one app after the other.
- **CI keeps the pictures only when the JVM job fails.**

## Consequences

- A slip is found on the machine it was made on, before CI starts.
- A change to `engine` or `data` no longer runs the tests of the shared modules or of the zmanim app.
- CI alone runs the iPhone's tests and app, the release build, and the sync with a real relay (`RealRelayTest`, which
  docker/README.md says how to run by hand).
