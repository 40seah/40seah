# Contributing to 40seah

Thank you for helping. 40seah is a free community app, and it handles some of the most private data a couple has,
so the bar for privacy and correctness is high.

## Before you start

- **Contributor license agreement.** Every contribution needs a signed contributor license agreement (CLA) before
  it can be merged. The CLA text and the bot that collects signatures will be set up before the first outside
  pull request is accepted.
- **Halachic rules** change only with a source and with test cases. Every rule is a setting with a default; a
  change to a default needs review by the project's rav.
- **Speed tests** measure CPU time with `fastestCpuTime` (in `engine/src/jvmTest`), never wall-clock time or a
  fixed number of samples: CI runs many Gradle tasks at once, which only ever slows a run down, so the test passes
  as soon as one run fits the budget and fails only when none does. Budgets go through `scaledBudget`, which
  scales them by how much slower the machine runs a fixed reference workload than the machine the budgets were
  set on, so a slower CI runner does not fail them while a real slowdown in the code still does. Other tests
  never depend on timing: they take the time from a fixed clock.
- Open an issue first for anything larger than a small fix, so the approach can be agreed before you write code.

## Workflow

1. Branch from `develop` and open your pull request against `develop`. Nothing is pushed or merged to `main`
   except releases.
2. Turn on the pre-push hook once per clone: `git config core.hooksPath .githooks`. Before each push it runs
   `./gradlew quick`: ktlint and every test that runs on the JVM (the engine, storage, place lookup and shared
   screens). With a warm Gradle daemon that takes seconds, and only for the modules you changed.
   `./gradlew ktlintFormat` fixes most style problems. `./gradlew check` adds Android lint and the license
   check.
3. CI is the gate, and it stays short by not repeating work (see "What runs where" below). Push a finished piece
   of work in one push: every push to a branch starts a run and cancels the one before it.
4. Record any decision that affects the architecture, privacy or rules as a new file in `docs/adr/`.

## What runs where

| Check | Before a push (`quick`) | CI, every push | CI, merges to develop and nightly |
| --- | --- | --- | --- |
| ktlint | yes | yes | yes |
| JVM tests (engine, data, location, ui, city list tool) | yes | yes | yes |
| KosherJava comparison | sample | sample, full when zmanim code changes | full nightly |
| Database migration check | yes | yes | yes |
| Android lint, license check | | yes | yes |
| Debug app build, iOS code compiles | | yes | yes |
| Release build with R8 | | | yes |
| iOS simulator tests and the iPhone app (macOS) | | when iOS-specific code changes | yes |

CI keeps two caches that every branch reads and writes: downloads (Gradle, libraries, Kotlin/Native) and Gradle's
build cache. A module whose inputs did not change is not compiled, linted or tested again, so a run costs about
what the change touches. Each run lists its slowest tasks and tests in the job summary; if a test shows up there
for no good reason, make it faster or move it to the nightly run.

## Keep it DRY: use the helpers

Add a thing in one place and let the rest follow from it. Before you copy a block, look for the helper that
already does it, and if there is none, write one and use it in both places.

- **A new halachic rule** is one field with its default in `HalachicSettings` (in `TimeRules`,
  `SeparationRules` or `VestosRules`) and one line in `SettingsCodec.rules`. That line gives it its stored key,
  its Custom card, its editor (toggle, number, choice or twilight) and its place in the list. Choice options come
  from the enum, so there is no second list to keep in step. The card's text is found by name: add
  `rule_<key>` and one `option_<value>` per option, with dots and dashes as underscores, to the English, Hebrew and
  Yiddish `strings.xml`. `SettingsTest` and `RuleTextTest` fail if any of these is missing.
- **Engine tests** build histories with `History` and the helpers next to it in
  `engine/src/commonTest/.../rules/History.kt`: `sighting`, `sightings`, `hefsek`, `mikvah`, `cycle`, `decide`,
  `customVestos`, `customSeparation`, `customTime`, `monthsLater`, `hebrewDay`, and `Reason.code()` for short
  expectations. Add new helpers there rather than in one test file.
- **Golden fixtures** use the JSON format in `engine/src/jvmTest/resources/fixtures/README.md`; one fixture per
  rule a rav should be able to check by reading it.
- **On-screen text** is always a string resource, never a literal in code, and is added to all three languages in
  the same change.

## Privacy and security rules

- No analytics, crash reporting, advertising or other third-party SDKs that send data off the phone.
- No new permission without a stated reason in the pull request.
- No secrets or release signing keys in the repository, ever. Release signing happens outside CI. The only
  keystore allowed is the public Android debug key, which signs test builds and nothing users install.
- New dependencies must be under a license compatible with GPL-3.0 (the license check enforces an allow-list).

## Wording

- Never call the seven days "clean". Use "the seven days" or "seven days".
- Notifications and anything visible on a locked screen must not reveal what the app is about.

## Reporting security problems

Please do not open a public issue. Use GitHub's private vulnerability reporting for this repository.
