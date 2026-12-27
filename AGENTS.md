# Instructions for coding agents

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
> where a decision record chose another answer (such as ADRs 0077 and 0105), with a comment beside it saying why
> (ADR 0121).

> **CRITICAL: one source of truth for every calculation.** The engine is the only place that works out a halachic
> fact or a time: which day or onah a moment belongs to, a day's number in a count, a deadline, when she is
> separated, which cycle's seven days hold a date, what comes next. Each question has exactly one function there,
> and every other answer is derived from it. Today, the calendar, day cards, the entry screen, reminders and
> notifications read only `Engine.snapshot` (ADR 0074) and format its facts. Outside the engine, never opt in to
> `EngineOnly`, compare a civil date with a halachic one, or combine periods, onahs or cycles to decide something.
> When the snapshot lacks a fact, add it in the engine and move every caller onto it in the same change. The compiler
> refuses the engine's `@EngineOnly` raw parts (the timeline, the status, the rule functions) outside the modules
> `fortyseah.calculators` lists, `SingleSourceTest` checks more, and reviewers reject any change that works out a
> fact a second time.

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

- Branch from `develop` and open pull requests against `develop`. Never push or merge to `main`.
- Run Gradle and the app only through `docker/dev.sh`, never on the host, except the iPhone app, which builds on a
  Mac (README.md). Run `docker/dev.sh quick` before pushing, and push finished work in one push: every push starts
  a CI run.
- Before calling a pull request ready, have it reviewed against the
  [review checklist](CONTRIBUTING.md#review-checklist) by reviewers who see only the diff and the repository, not
  the author's reasoning: follow the `review-pr` skill, which runs one for each kind of fault side by side, and fix
  every finding.
- A commit's subject is under 100 characters, and nothing names an AI tool as author.
- All on-screen text goes in the resource files, in English, Hebrew and Yiddish.
- Use common parlance for halachic terms (ADR 0066). Nothing visible on a locked phone may say what the app is for.
- In English text, write "vest" (plural "vestos") and "vest kavua" for וסת, never "veses" or "veset", and "Shabbat" (and "Motzei Shabbat") for שבת, never "Shabbos" (ADR 0077). Resource keys and code names keep their current spelling.
- Record decisions that affect architecture, privacy or halachic rules in `docs/adr/`.

## Halachic rules

- A rule where anyone holds otherwise is a setting, valued in every preset, with its sources, in the one table of
  rulings, `docs/presets/presets.md` (ADR 0083); only what nobody disputes is fixed in code (ADR 0041), or what the
  owner fixed until it becomes a setting, marked so in its row (ADR 0082). The other
  files there are written from it. Do not change a Chassidish value without saying so in the pull request, with its
  source; `SettingsTest.theChassidishDefaultsAreUnchangedByThisRelease` fails if you do.
- A rule change needs a source and test cases. Fixtures are synthetic and say so; never commit a real history.
- Other apps (for example Luach) may be read for behaviour, but their code is never copied: every contribution must
  be ours to license under the contributor agreement.

## Rules for each part

Each module, and `docs/adr` and `docs/presets`, has its own AGENTS.md with the rules for that part, and links in
the shared rule files under `docs/rules/` that it needs. Read it before you change a file there; some tools load it
on their own. Three rule files apply everywhere:

- Tests, in every module: @docs/rules/tests.md
- Privacy, permissions, dependencies and build files: @docs/rules/privacy.md
- Yiddish, before you write a single Yiddish word anywhere: @docs/rules/yiddish.md

## Skills

The project's skills are in `.agents/skills/`, in the Agent Skills format; `.claude/skills` links to the same
folder. Use them:

- `find-helper` before writing a helper, a piece of a screen, a formatter or a fixture.
- `rule-change` for any change to a halachic rule, setting or preset.
- `new-adr` for a decision record.
- `see-the-app` to look at a visible change in the app.
- `review-pr` before a pull request is ready. It runs the reviewers: `review-calculations`, `review-bugs`, `review-ux`,
  `review-quality`, and `review-fixes` once their findings are fixed.
