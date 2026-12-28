# 0137. The agent files are for two apps

- Status: Accepted
- Date: 2026-12-28
- Amends: [0053](0053-agent-instructions-for-every-tool.md), and where the rules are written in
  [0025](0025-built-ins-first.md), [0066](0066-common-parlance-for-halachic-terms.md),
  [0074](0074-one-source-of-truth-for-every-calculation.md) and [0121](0121-kosherkotlin-first.md)

## Context

The repository holds two apps (ADR 0132), and its AGENTS.md files, rule files and skills described one. They told every
agent that only the engine works out a time, that a locked phone never says what the app is for and that the user is
"she". None of that holds for the zmanim app. On 27 December 2026 the owner asked for all of them to be restructured for
two apps, and approved the plan.

## Decision

- **A rule is in one of three places,** by whose it is, and is written once:
  - for both apps, in the root AGENTS.md or a shared file of `docs/rules/`,
  - for 40seah, in `docs/rules/40seah.md`: the engine as its only source, its halachic rules, its words, what stays
    private on a locked phone, and sharing,
  - for the zmanim app, in `docs/rules/zmanim-app.md`: what it is built from, `zmanim` as its calculator, its names and
    colors, and that it sends nothing.
- **AGENTS.md opens with a map** of which modules are whose. Each module's AGENTS.md links the file the map names
  for it, so an agent reads only the rules of what it changes. Where a shared module holds what 40seah counts by, shows
  or logs, its rules send the reader to 40seah's. A rule for one module stays in that module's file, as ADR 0053 has it.
- **One source of truth is a rule of both apps.** Each has one calculator, `engine` or `zmanim`.
- **A new hard rule:** a change for one app leaves the other as it was, unless the pull request says so at its top.
- **What holds for every shell** is in `docs/rules/app-shells.md`.
- **The hard rules stand in AGENTS.md alone.** CONTRIBUTING.md had them word for word, and now links them. The words ADR
  0066 settled moved from `docs/rules/text.md` to `docs/rules/40seah.md`.
- **The reviewers think of the user of each app a change reaches,** and look at both apps when a shared module changed
  (`docs/rules/reviews.md`). `see-the-app` says how to open either.

## Consequences

- Nothing changes in either app.
- The words of both apps in Yiddish stay one list, and `docs/HELPERS.md` stays one list of helpers.
- A rule that turns out to be for both apps moves to a shared file. It is never copied into the other app's.
- The zmanim app's iPhone shell brings its own AGENTS.md, which links `app-shells.md` and `zmanim-app.md`.
