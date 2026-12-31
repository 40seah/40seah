# Instructions for coding agents

This repository holds two apps, built on the same shared modules. Each app's own rules are in one file, which the
AGENTS.md of its modules links; what is here, and in the other files of `docs/rules/`, holds for both.

| | Modules | Its own rules |
|---|---|---|
| 40seah, the calendar for the laws of family purity | `engine`, `data`, `ui`, `androidApp`, `iosApp`, `desktopApp`, `relay`, `docs/presets`, and for tests `testkit` | `docs/rules/40seah.md` |
| The zmanim app, Zmanim & Jewish Calendar | `luach-ui`, `zmanimApp` | `docs/rules/zmanim-app.md` |
| Both | `places`, `zmanim`, `store`, `design`, `calendar-ui`, `zmanim-ui`, `diagnostics`, `shell`, and for tests `testing` and `screenkit` | `docs/rules/shared-modules.md` |
| Both, and may know 40seah's types | `tools/placelist`, which builds the city list | the tool's README |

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
> where a page in docs/decisions/ gives another answer, with a comment beside it saying why.

> **CRITICAL: one source of truth for every calculation.** Each app has one calculator, the only place that works out
> a halachic fact or a time: `engine` for 40seah, built on `zmanim`, and `zmanim` itself for the zmanim app. Each question
> has exactly one function there, and every other answer is derived from it. Screens, reminders, notifications and widgets
> only read its answers and format them, and never work one out again, not even to the same result. When the calculator
> lacks a fact, add it there and move every caller onto it in the same change. The compiler refuses the calculators' raw
> parts (`@EngineOnly`) outside the modules `fortyseah.calculators` lists, `SingleSourceTest` checks more, and reviewers
> reject any change that works out a fact a second time.

> **Hard rule: a change for one app leaves the other as it was,** in what it shows, says, works out and stores, unless
> the pull request says at its top what changes there. A shared module reaches both apps, so look at both.

Read [CONTRIBUTING.md](CONTRIBUTING.md) first; everything there applies to you. The points agents most often miss:

## Keep it DRY

- Before writing a dialog, formatter, settings accessor, conversion or test fixture, search the codebase for an
  existing helper and use it. Start with [docs/HELPERS.md](docs/HELPERS.md), or the `find-helper` skill.
- If you are about to write the same few lines a second time, extract a helper and use it in both places in the
  same change. Never paste a block and edit it.
- When a new rule, setting or type would need edits to several parallel lists or `when` blocks, put the data on
  one definition instead.
- When you add, rename or remove a shared helper, update docs/HELPERS.md in the same change.
- Do not add layers, parameters or abstractions for callers that do not exist.
- Comment only what the code cannot say, in at most two lines; never restate a name. `CommentLengthTest` checks
  the length.

## One design

- Build screens from the shared pieces: `Space`, `Corner` and `Sizes` (`theme/Tokens.kt`), `Section` and
  `ListRow` (`parts/Lists.kt`), `LineIcon`, and the theme's typography and palette. Never write a number of dp or
  sp, a divider or a card of your own; add a missing value or piece to the shared files instead.
  `DesignRulesTest` checks this.

## Workflow

- Branch from `develop` and open pull requests against `develop`, or from and against an app's own branch, such as
  `zmanim-app`, while it has one. Never push or merge to `main`.
- Run Gradle and the app only through `docker/dev.sh`, never on the host, except the iPhone app, which builds on a
  Mac (README.md). Run `docker/dev.sh ci` before pushing, as the pre-push hook does, and push finished work in one
  push: every push starts a CI run.
- Before calling a pull request ready, have it reviewed against the
  [review checklist](CONTRIBUTING.md#review-checklist) by reviewers who see only the diff and the repository, not
  the author's reasoning: follow the `review-pr` skill, which runs one for each kind of fault side by side, and fix
  every finding.
- A commit's subject is under 100 characters, and nothing names an AI tool as author.
- All on-screen text goes in the resource files, in English, Hebrew and Yiddish, as `docs/rules/text.md` says.
- Use common parlance for halachic terms, and in English text write "Shabbos", never "Shabbat".
- Record a decision that affects the architecture, privacy or halachic rules on its topic's page in `docs/decisions/`,
  with the `record-decision` skill.

## Halachic rules

- A change to a halachic rule, to a shita or to what an app starts with needs a source and test cases. What 40seah
  counts by, in `zmanim` too, is changed as `docs/rules/40seah.md` says; the shitos of a zman that is shown, and the
  zmanim app's presets, as `zmanim/AGENTS.md` does.
- Other apps (for example Luach) may be read for behaviour, but their code is never copied: every contribution must
  be ours to license under the contributor agreement.

## Rules for each part

Each module, and `docs/decisions` and `docs/presets`, has its own AGENTS.md with the rules for that part, and links in the
rule files under `docs/rules/` that it needs (`tools/placelist` has only its README). Read it before you change a file
there; some tools load it on their own. Read the page of `docs/decisions/` on the subject too: it says why things are as
they are, and what is easily undone by mistake. Three rule files apply everywhere:

- Tests, in every module: @docs/rules/tests.md
- Privacy, permissions, dependencies and build files: @docs/rules/privacy.md
- Yiddish, before you write a single Yiddish word anywhere: @docs/rules/yiddish.md

A new rule is written once: for one module in its AGENTS.md, for one app in its file under `docs/rules/`, for both in a
shared file there. Nothing is written for one tool alone, but for the reviewers' models in `.claude/agents/`.

## Skills

The project's skills are in `.agents/skills/`, in the Agent Skills format; `.claude/skills` links to the same
folder. Use them:

- `find-helper` before writing a helper, a piece of a screen, a formatter or a fixture.
- `rule-change` for any change to a halachic rule, setting or preset of 40seah.
- `record-decision` when something is decided whose reason the code cannot tell.
- `see-the-app` to look at a visible change in the app.
- `review-pr` before a pull request is ready. It runs the reviewers: `review-calculations`, `review-bugs`, `review-ux`,
  `review-quality`, and `review-fixes` once their findings are fixed.

A skill is general: it never lists faults found before. A fault that keeps coming back becomes a test.
