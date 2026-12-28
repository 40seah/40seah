# Contributing to 40seah

Thank you for helping. 40seah is a free community app, and it handles some of the most private data a couple has,
so the bar for privacy and correctness is high.

> **Hard rule: no boilerplate, always DRY.** No pull request merges with a repeated block, a pasted-and-edited
> copy, a hand-built version of a shared piece, a wrapper that adds nothing, or an unused import. Every review
> finding of this kind is fixed in the same pull request, never kept "on purpose" or left for later. Look for a
> shared helper before writing code, and when code you touch could share one with existing code, extract it and
> move both onto it. **Read [docs/HELPERS.md](docs/HELPERS.md), the list of every shared helper, before writing any
> code.** `UnusedImportsTest`, `DesignRulesTest` and `HelpersDocTest` check part of this; reviewers check the rest.

> **Hard rule: built-ins first.** Before writing a helper, check whether the Kotlin standard library, kotlinx,
> Compose and Material, the platform (Android or iOS) or a library the app already uses does the job, and use that.
> Write our own only when the built-in cannot do what the app needs, and say why in a comment beside it. Reviewers
> check every change for reinvented wheels.

> **Hard rule: KosherKotlin first.** For the time of a zman, a Hebrew date, or the name of a parsha, a holiday, a
> fast, a month or a zman, look in KosherKotlin's code, at the version the app uses, before you write, decide or ask
> the owner anything. Use what it has: never a second calculation, a typed list of its names, or a table from its
> numbers to names. A question to the owner says which of the choices it has. Ours stays only where it has none, or
> where a decision record chose another answer (such as ADR 0105), with a comment beside it saying why (ADR 0121).

> **Critical: one source of truth for every calculation.** Only the engine works out a halachic fact or a time
> (the day or onah of a moment, a count, a deadline, when she is separated, what comes next), each in one function
> that every other answer is derived from. Screens, reminders and notifications only read and format its answers.
> A missing answer is added to the engine, never worked out beside it.

## Before you start

- **Contributor license agreement.** Every contribution needs a signed contributor license agreement (CLA) before
  it can be merged. The CLA text and the bot that collects signatures will be set up before the first outside
  pull request is accepted.
- **Halachic rules** change only with a source and with test cases. A rule where anyone holds otherwise
  is a setting, valued in every preset, with its sources, in the table `docs/presets/presets.md` (ADR 0083);
  only what nobody disputes is fixed in code (ADR 0041), or what the owner fixed until it becomes a setting, marked
  so in its row (ADR 0082). A change to either needs review by the project's rav, which the
  owner arranges privately (`docs/rules/privacy.md`).
- **Speed tests** measure CPU time with `fastestCpuTime` (in `testkit/src/jvmMain`), never wall-clock time or a
  fixed number of samples: CI runs many Gradle tasks at once, which only ever slows a run down, so the test passes
  as soon as one run fits the budget and fails only when none does. Budgets go through `scaledBudget`, which
  scales them by how much slower the machine runs a fixed reference workload than the machine the budgets were
  set on, so a slower CI runner does not fail them while a real slowdown in the code still does. Other tests
  never depend on timing: they take the time from a fixed clock.
- Open an issue first for anything larger than a small fix, so the approach can be agreed before you write code.

## Workflow

1. Branch from `develop` and open your pull request against `develop`. Nothing is pushed or merged to `main`
   except releases.
2. Run Gradle and the app only through `docker/dev.sh`, never on the host (see
   [docker/README.md](docker/README.md)); the iPhone app is the exception and builds on a Mac (README.md). Run
   `docker/dev.sh quick` before each push: ktlint and every test that runs on the JVM (zmanim and place lookup,
   the engine, storage and the screens). `docker/dev.sh gradle ktlintFormat` fixes most style problems.
   `docker/dev.sh gradle check` adds Android lint and the license check.
   The pre-push hook (turn it on once per clone with `git config core.hooksPath .githooks`) still runs
   `./gradlew quick` on the host; skip it with `git push --no-verify` after `docker/dev.sh quick` has passed.
3. CI is the gate, and it stays short by not repeating work (see "What runs where" below). Push a finished piece
   of work in one push: every push to a branch starts a run and cancels the one before it (except on `develop`
   and `main`).
4. Record any decision that affects the architecture, privacy or rules as a new file in `docs/adr/`.
5. To release, bump `versionName` and `versionCode` in `androidApp/build.gradle.kts`, `MARKETING_VERSION` (equal to
   `versionName`) and `CURRENT_PROJECT_VERSION` in `iosApp/project.yml`, and add the version's section to
   `CHANGELOG.md`, `CHANGELOG.he.md` and `CHANGELOG.yi.md` on `develop` (the app shows it after an update, ADR
   0073). A version whose micro number is not 0 is a beta, and What's new says so (ADR 0090). Then the owner
   opens a pull request from `develop` to `main` and squashes it.
   CI tags the commit `v<versionName>` and publishes a GitHub release with the signed APK, the Play bundle and the
   changelog section as its notes (ADRs 0050 and 0054). It never changes the version; if that tag exists or the
   section is missing, the release job fails and publishes nothing.

## What runs where

| Check | Before a push (`quick`) | CI, every push | CI, merges to `develop` and `main` |
| --- | --- | --- | --- |
| ktlint | yes | yes | yes |
| JVM tests (places, zmanim, store, engine, data, design, calendar-ui, zmanim-ui, diagnostics, shell, ui, luach-ui, city list tool) | yes | yes | yes |
| Two phones syncing over the relay itself (`RealRelayTest`) | by hand ([docker/README.md](docker/README.md#the-relay)) | yes | yes |
| KosherJava comparison | sample | sample, full when zmanim code changes | the same |
| Database migration check | yes | yes | yes |
| Relay tests (Deno, in a container) | | when `relay/` or `ci.yml` changes | the same |
| Android lint, license check | | yes | yes |
| Debug app build, iOS code compiles | | when their code changes | when their code changes |
| Release build with R8 | | | yes |
| Pull request into `main` comes from `develop` (required) | | pull requests into `main` | |
| Signed release, tag and GitHub release, then the release recorded in `develop` | | | merges to `main` only |
| iOS simulator tests and the iPhone app (macOS) | | when iOS-specific code or CI changes | when code that reaches the iPhone changes |

The Linux checks run as four jobs side by side, each only when a file it reads changed: JVM (`quick` and the
desktop app), one for each Android app (lint, the license check and its builds) and iOS code (compiled on Linux). A
change to one app's own modules does not build the other (ADR 0133). Changes only
to docs, Markdown and the `docker/` developer tools start no run, except `docs/HELPERS.md` and `docs/presets/`,
which tests read; the app is built from `docs/presets/presets.md`, so it builds Android too. Each job keeps two
caches: downloads (Gradle, libraries, Kotlin/Native), and build outputs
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
  (docs/rules/shared-modules.md has the order), and give it a name that says what it is for. What the zmanim app
  shares goes in the shared modules, which hold no niddah rule or text (ADR 0039; `SharedModulesTest`).
- **Lists that must stay in step are one list.** If adding a rule, a setting or a type means editing several
  `when` blocks or tables, carry the data on one definition instead.
- **Not every likeness is duplication.** Two things that look alike but change for different reasons stay
  separate; do not add a parameter or a layer for a caller that does not exist yet.
- **Keep the list current.** A pull request that adds, renames or removes a shared helper updates
  [docs/HELPERS.md](docs/HELPERS.md); `HelpersDocTest` fails when a shared file's helper is missing from it.
- **Comments only for what the code cannot say.** A comment explains something not obvious from the names and the
  code, such as a halachic source or why a built-in was not used, in at most two lines. Longer explanations go in
  `docs/` or an ADR; `CommentLengthTest` fails on a longer comment.

## Review checklist

Every pull request is reviewed against this list before it merges, by someone who did not write it: a reviewer for each
kind of fault, side by side, as the `review-pr` skill in `.agents/skills/` says (ADR 0119). A finding on built-ins,
boilerplate or DRY is fixed in the same pull request.

1. **Correct.** It does what its description says, with tests for what changed. A halachic rule change has a source
   and test cases.
2. **One source of truth.** Every halachic fact and time comes from one engine function; nothing outside the engine
   works it out again, and nothing inside it is computed twice.
3. **Built-ins first.** Nothing is written by hand that the Kotlin standard library, kotlinx, Compose and Material,
   the platform or a library the app already uses does. Where our own version stays, a comment beside it says why.
   Zmanim, Hebrew dates and their names are KosherKotlin's, but for what ADR 0121 lets stay ours.
4. **No boilerplate, always DRY,** as above, in the new code and in existing code that could now share a helper with
   it. docs/HELPERS.md is up to date.
5. **No needless comments.** Every comment says something the code cannot, in at most two lines.
6. **One design.** Screens use the shared tokens and pieces (above).
7. **Text, privacy and security.** The rules below hold, and every new line of on-screen text is in English, Hebrew
   and Yiddish.
8. **Decisions are recorded.** A change to the architecture, privacy or rules has a new file in `docs/adr/`.
9. **Easy to review.** The description says where the real changes are: which files hold the logic.

## Privacy and security rules

- No analytics, crash reporting, advertising or other third-party SDKs that send data off the phone.
- No new permission without a stated reason in the pull request.
- No secrets or release signing keys in the repository, ever. The upload key lives only in the GitHub
  environment `release`, which only `main` may use, and signs outside the Gradle build (ADR 0050). The only
  keystore allowed in the repository is the public Android debug key, which signs test builds and nothing users
  install.
- New dependencies must be under a license compatible with GPL-3.0 (the license check enforces an allow-list).

## Wording

- Use common parlance for halachic terms: "seven clean days", שבעה נקיים, די זיבן ריינע טעג (ADR 0066).
- Write Yiddish in the words and spelling of [docs/rules/yiddish.md](docs/rules/yiddish.md).
- Notifications and anything visible on a locked screen must not reveal what the app is about.

## Reporting security problems

Please do not open a public issue. Use GitHub's private vulnerability reporting for this repository.
