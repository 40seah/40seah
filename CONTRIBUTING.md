# Contributing to 40seah

Thank you for helping. This repository holds two free community apps: 40seah, which handles some of the most private data
a couple has, and Zmanim & Jewish Calendar, "the zmanim app". The bar for privacy and correctness is high in both.

**The hard rules are at the top of [AGENTS.md](AGENTS.md),** for people as for coding agents: which modules are whose, no
boilerplate and always DRY, built-ins first, KosherKotlin first, one source of truth for every calculation, and a change
for one app leaves the other as it was. Read them first. Each app's own rules are in
[docs/rules/40seah.md](docs/rules/40seah.md) and [docs/rules/zmanim-app.md](docs/rules/zmanim-app.md).

## Before you start

- **Contributor license agreement.** Every contribution needs a signed contributor license agreement (CLA) before
  it can be merged, so that the project, which is under GPL-3.0, can change its license if a store's terms need it. The
  CLA text and the bot that collects signatures will be set up before the first outside
  pull request is accepted.
- **Halachic rules** change only with a source and with test cases, as [AGENTS.md](AGENTS.md#halachic-rules) says.
- **Speed tests** measure CPU time with `fastestCpuTime` (in `testing/src/jvmMain`), never wall-clock time or a
  fixed number of samples: CI runs many Gradle tasks at once, which only ever slows a run down, so the test passes
  as soon as one run fits the budget and fails only when none does. Budgets go through `scaledBudget`, which
  scales them by how much slower the machine runs a fixed reference workload than the machine the budgets were
  set on, so a slower CI runner does not fail them while a real slowdown in the code still does. Other tests
  never depend on timing: they take the time from a fixed clock.
- Open an issue first for anything larger than a small fix, so the approach can be agreed before you write code.

## Workflow

1. Branch from `develop` and open your pull request against `develop`, or against an app's own branch while it has one
   (AGENTS.md). Nothing is pushed or merged to `main` except releases.
2. Run Gradle and the app only through `docker/dev.sh`, never on the host (see
   [docker/README.md](docker/README.md)); the iPhone app is the exception and builds on a Mac (README.md). Run
   `docker/dev.sh ci` before each push: what CI's Linux jobs check on a branch (see "What runs where" below). What
   has not changed since it last passed is not run again. The pre-push hook runs it too, in seconds when it has just
   passed; turn it on once per clone with `git config core.hooksPath .githooks`.
   While you work, `docker/dev.sh quick` runs ktlint and the JVM tests alone, and
   `docker/dev.sh gradle ktlintFormat` fixes most style problems.
3. CI checks every pull request again, and it stays short by not repeating work (see "What runs where" below). Push a
   finished piece of work in one push: every push to a branch starts a run and cancels the one before it (except on
   `develop` and `main`).
4. Record any decision that affects the architecture, privacy or rules on its topic's page in `docs/decisions/`.
5. To release 40seah, bump `versionName` and `versionCode` in `androidApp/build.gradle.kts`, `MARKETING_VERSION` (equal to
   `versionName`) and `CURRENT_PROJECT_VERSION` in `iosApp/project.yml`, and add the version's section to
   `CHANGELOG.md`, `CHANGELOG.he.md` and `CHANGELOG.yi.md` on `develop` (the app shows it after an update). A version whose micro number is not 0 is a beta, and What's new says so. Then the owner
   opens a pull request from `develop` to `main` and squashes it.
   CI tags the commit `v<versionName>` and publishes a GitHub release with the signed APK, the Play bundle and the
   changelog section as its notes. It never changes the version; if that tag exists or the
   section is missing, the release job fails and publishes nothing.
   The zmanim app is not released yet. Its version is in `zmanimApp/build.gradle.kts` and its changelogs are in
   `zmanimApp/`, and a release of 40seah leaves both alone.

## What runs where

| Check | Before a push (`docker/dev.sh ci`) | CI, every push | CI, merges to `develop` and `main` |
| --- | --- | --- | --- |
| ktlint | yes | yes | yes |
| JVM tests (places, zmanim, store, engine, data, design, calendar-ui, zmanim-ui, diagnostics, shell, ui, luach-ui, city list tool) | yes | yes | yes |
| Two phones syncing over the relay itself (`RealRelayTest`) | by hand ([docker/README.md](docker/README.md#the-relay)) | yes | yes |
| KosherJava comparison | full | sample, full when zmanim code changes | the same |
| Database migration check | yes | yes | yes |
| Relay tests (Deno, in a container) | yes | when `relay/` or `ci.yml` changes | the same |
| Android lint, license check | yes | yes | yes |
| Debug app build, iOS code compiles | yes | when their code changes | when their code changes |
| Release build with R8 | | | yes |
| Pull request into `main` comes from `develop` (required) | | pull requests into `main` | |
| Signed release, tag and GitHub release, then the release recorded in `develop` | | | merges to `main` only |
| iOS simulator tests and the iPhone app (macOS) | | when iOS-specific code or CI changes | when code that reaches the iPhone changes |

The Linux checks run as four jobs side by side, each only when a file it reads changed: JVM (`quick` and the
desktop app), one for each Android app (lint, the license check and its builds) and iOS code (compiled on Linux). A
change to one app's own modules does not build the other. Changes only to docs, Markdown and the `docker/`
developer tools start no run, except `docs/HELPERS.md`, `docs/presets/` and `docs/rules/yiddish.md`, which tests read;
the app is built from `docs/presets/presets.md`, so it builds Android too. Each job keeps two caches: downloads
(Gradle, libraries, Kotlin/Native), and build outputs
(Gradle's build and configuration caches). A module whose inputs did not change is not compiled, linted or tested
again (on the iPhone simulator too), so a run costs about what the change touches, and each job saves only the
build cache entries it used. A release run on `main` uses neither cache, so the release is built from clean. Each
run lists its slowest tasks and tests in the job summary; if a test shows up there for no good reason, make it
faster or run its long form only with `FORTYSEAH_ORACLE=full` or on the JVM (`thorough`).

## One design

Every screen is built from the same pieces, so screens cannot drift apart.

- **Distances, corners and fixed sizes** come from `Space`, `Corner` and `Sizes` in `design/.../theme/Tokens.kt`;
  text sizes from `MaterialTheme.typography`; colors from `LocalPalette`. A screen never writes a number of dp or
  sp. A new value goes in `Tokens.kt`, once, with a line on what it is for.
- **Lists** are `Section`s of `ListRow`s (or rows built on `RowFrame`) from `design/.../parts/Lists.kt`: a heading over
  a rounded card, a hairline between rows, an icon tile, the value and a chevron at the end. A screen never draws
  its own divider or card.
- **Icons** are `LineIcon`s, drawn on one grid with one stroke (`design/.../theme/LineIcon.kt`).
- `DesignRulesTest` fails on a number of dp, sp or em, a divider or a corner of a screen's own. Drawings, whose
  numbers are their geometry, are listed there; screens not moved yet are listed with their count, which only
  goes down.

## Shared helpers before boilerplate

Keep the code DRY: one piece of knowledge lives in one place.

- **Look before you write.** Read [docs/HELPERS.md](docs/HELPERS.md) before writing any code: it lists every
  shared helper, from the design pieces to the test fixtures. Before adding a row, a button, a dialog, a formatter,
  a settings accessor, a conversion or a test fixture, find the one that already does it there and use it.
- **The second copy is the signal.** When you are about to write the same few lines a second time, move them into
  a helper and call it from both places, in the same pull request. Do not leave the copy for later.
- **Put the helper where both callers can reach it,** at the lowest module that makes sense
  (docs/rules/shared-modules.md has the order), and give it a name that says what it is for. What both apps use goes in
  the shared modules, which hold no niddah rule or text (`SharedModulesTest`).
- **Lists that must stay in step are one list.** If adding a rule, a setting or a type means editing several
  `when` blocks or tables, carry the data on one definition instead.
- **Not every likeness is duplication.** Two things that look alike but change for different reasons stay
  separate; do not add a parameter or a layer for a caller that does not exist yet.
- **Keep the list current.** A pull request that adds, renames or removes a shared helper updates
  [docs/HELPERS.md](docs/HELPERS.md); `HelpersDocTest` fails when a shared file's helper is missing from it.
- **Comments only for what the code cannot say.** A comment explains something not obvious from the names and the
  code, such as a halachic source or why a built-in was not used, in at most two lines. Longer explanations go in
  `docs/`; `CommentLengthTest` fails on a longer comment.

## Review checklist

Every pull request is reviewed against this list before it merges, by someone who did not write it: a reviewer for each
kind of fault, side by side, as the `review-pr` skill in `.agents/skills/` says. A finding on built-ins,
boilerplate or DRY is fixed in the same pull request.

1. **Correct.** It does what its description says, with tests for what changed, and in the other app nothing changes that
   the description does not name. A halachic rule change has a source and test cases.
2. **One source of truth.** Every halachic fact and time comes from one function of the app's calculator (`engine` for
   40seah, `zmanim` for the zmanim app); nothing outside it works it out again, and nothing inside it is computed twice.
3. **Built-ins first.** Nothing is written by hand that the Kotlin standard library, kotlinx, Compose and Material,
   the platform or a library the app already uses does. Where our own version stays, a comment beside it says why.
   Zmanim, Hebrew dates and their names are KosherKotlin's, but for what docs/decisions/zmanim.md keeps ours.
4. **No boilerplate, always DRY,** as AGENTS.md and "Shared helpers before boilerplate" say, in the new code and in
   existing code that could now share a helper with it. docs/HELPERS.md is up to date.
5. **No needless comments.** Every comment says something the code cannot, in at most two lines.
6. **One design.** Screens use the shared tokens and pieces (above).
7. **Text, privacy and security.** The rules below hold, and every new line of on-screen text is in English, Hebrew
   and Yiddish, as [docs/rules/text.md](docs/rules/text.md) says.
8. **Decisions are recorded.** A change to the architecture, privacy or rules changes its page in `docs/decisions/`.
9. **Easy to review.** The description says where the real changes are: which files hold the logic.

## Privacy and security rules

- No analytics, crash reporting, advertising or other third-party SDKs that send data off the phone.
- No new permission without a stated reason in the pull request.
- No secrets or release signing keys in the repository, ever. The upload key lives only in the GitHub
  environment `release`, which only `main` may use, and signs outside the Gradle build. The only
  keystore allowed in the repository is the public Android debug key, which signs test builds and nothing users
  install.
- New dependencies must be under a license compatible with GPL-3.0 (the license check enforces an allow-list).

## Wording

- Use common parlance for halachic terms.
- Write Yiddish in the words and spelling of [docs/rules/yiddish.md](docs/rules/yiddish.md).
- What of 40seah may show on a locked phone is under ["Discretion"](docs/rules/40seah.md#discretion) in its own
  rules.

## Reporting security problems

Please do not open a public issue. Use GitHub's private vulnerability reporting for this repository.
