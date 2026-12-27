# 0119. A reviewer for each part of the app, side by side

- Status: Accepted
- Date: 2026-12-27
- Amends: [0053](0053-agent-instructions-for-every-tool.md), and where the reviewers' checks are written in
  [0066](0066-common-parlance-for-halachic-terms.md), [0074](0074-one-source-of-truth-for-every-calculation.md) and
  [0089](0089-yiddish-in-everyday-spoken-words.md)

## Context

One reviewer read every change against the whole checklist, in a fresh agent. Changes took two to five rounds, one
after the other, and most of what the later rounds found was left behind by the fixes of the round before. On 27
December 2026 the owner asked for several reviewers, each for a part of the app and each with a skill and a model that
suit its work, to make reviews faster and better.

## Decision

- **Four reviewers, at the same time.** `review-calculations` when the engine, `zmanim` or `docs/presets` changes, and
  it takes in what `review-halacha` checked, which is gone. `review-bugs` and `review-quality` (repeated and dead
  code, built-ins, documents) for every change, `review-bugs` not for Markdown alone that the app is not
  built from. `review-ux` when something visible changes, from real pictures in the three languages. What holds for
  all of them is once, in `docs/rules/reviews.md`.
- **A skill is general.** It says what its reviewer is for, how to go about it, and the owner's rules that the code
  alone does not tell. It never lists faults found before: a reviewer is to hunt, not to tick off. A fault that keeps
  coming back becomes a test.
- **One round of fixes, and one check of them.** The findings are fixed together, the whole change is swept for
  leftovers, and `review-fixes` reads only the fixes. `review-pr` is now the skill of whoever has a change reviewed:
  who runs when, how to fix, and when to stop and think the design over.
- **What they check is in skills, the model in a file for each.** The skills in `.agents/skills/` stay the same for
  every tool. A model can be set only in a tool's own format, so `.claude/agents/` has a file of a few lines for each
  reviewer: its model, its tools and the skill it loads. Nothing about what to check is written there. This takes back
  what 0053 decided, that reviewers are skills and not subagent files.

## Consequences

A review takes the time of its slowest reviewer. It uses more in all, since four agents read the change.
`review-fixes` has no share in the blindness of the others: it is given the findings, to see that each is fixed. A
tool other than Claude Code does not read the agent files itself, so `review-pr` says to take the model from them.
