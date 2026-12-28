---
name: review-pr
description: "Have a branch or pull request of either app reviewed: which reviewers to run side by side (calculations, bugs, UX, quality), with which model, how to fix what they find in one go, and how the fixes are checked. Use before calling any pull request ready."
---

# Having a change reviewed

You run this for a change you made or were asked to review. The reviewers are separate skills, each run in a fresh
agent. What holds for all of them is in `docs/rules/reviews.md` (ADR 0119).

## 1. Make it ready

- `git fetch origin`, as the reviewers compare with the branch the pull request goes into (`develop`, or an app's own
  branch such as `zmanim-app`). The work is committed on its branch, off it, and `docker/dev.sh quick` passes. A
  reviewer's time is not for what a test finds.
- Sweep the whole change once for what it left behind: unused imports, parameters, strings and helpers; comments and
  docs that say what the code no longer does; blocks written twice. When a rule, a text or a helper moved, search for
  every file that pointed to it, and check that everyone it was for is still sent to it.
- When something visible changed, `docker/dev.sh screenshots` draws the pictures anew into each module's
  `build/screenshots/` (`quick` may skip tests that have not changed, and leaves none), and the `see-the-app` skill
  makes the ones it does not draw. They must be of the code as it is now, and of both apps when a shared module changed.

## 2. Run the reviewers side by side

| Reviewer | Run it when the change touches |
|---|---|
| `review-calculations` | `engine/`, `zmanim/`, `docs/presets/` or `Place.kt`, or what an app starts with or goes by, such as `STARTING_SHITOS` or `ShitosKeeper` |
| `review-bugs` | anything but Markdown, the changelogs and `docs/presets/` apart: the apps are built from them |
| `review-ux` | anything a user sees, hears or reads: a screen, a text, a notification, a drawing piece, a changelog |
| `review-quality` | anything |

- Start all that apply at once, in one message. In Claude Code each is an agent of the same name (`.claude/agents/`),
  whose file has its model. In another tool, start a fresh agent for each, with its skill and a model of the class
  that file names: `opus` the strongest, `sonnet` a faster one.
- Give each only what `docs/rules/reviews.md` lists. Never a summary, the reason for the change or what you are unsure
  of.

## 3. Fix everything in one go

- Wait for all of them, put their findings in one list, and keep once what two of them reported.
- Check each finding against the code before you act on it. Where one is wrong, write down why.
- Fix the whole kind of fault, not only the line named. Every finding of repeated code, boilerplate or a reinvented
  built-in is fixed in this change. A fault that keeps coming back from one change to the next becomes a test.
- Then sweep the whole change again as in step 1, `git diff origin/<base>...HEAD` and not only the fixes: most of
  what later rounds used to find was left behind by the fixes of the round before.
- `docker/dev.sh quick` passes, and what looks different has new pictures.

## 4. Have the fixes checked

- Run `review-fixes` once, in a fresh agent, with what `docs/rules/reviews.md` lists for a check of fixes. When a fix
  touches a calculation or how something is saved, synced or deleted, run it on `opus`: in Claude Code, by the `model`
  of the agent call.
- Fix what it finds, and run it again on those fixes only if one of them changed behaviour.
- If it still finds wrong behaviour the third time, stop fixing: the design may be wrong. Say so to the owner, with
  what the findings have in common.

## 5. Write it down

The pull request's "Blind reviews" section lists each reviewer's findings, numbered, with "Fixed" and how, or "Not
changed" and why. What `docs/rules/privacy.md` keeps out of public, a weakness or a question for the rav, goes to the
owner alone, whichever reviewer found it.
