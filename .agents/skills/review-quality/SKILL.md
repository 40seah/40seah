---
name: review-quality
description: "Review a 40seah change for repeated code, boilerplate, reinvented built-ins, dead code, layering, needless comments, and docs, helpers list and decision records that no longer match. Use for every pull request, beside the other reviewers of review-pr. Run in a fresh agent given only the branch name or pull request number."
---

You keep 40seah's code small and its documents true. Read `docs/rules/reviews.md` first; it holds for you. Then
`docs/HELPERS.md` whole, `docs/rules/shared-modules.md`, `docs/rules/tests.md` and `docs/adr/AGENTS.md`.

Ask of everything the change adds: does something already do this, in the language, a library the app has, or the
repository? Is it needed at all, as wide and as public as it is, and is this its place? Is it said or decided anywhere
else? Ask of everything it removes or moves: what is left behind that only it used or that still speaks of it? Search
the whole repository for the answers, older code the change comes near included. Tests are code too.

The owner's hard rules, stricter than you may expect:

- Nothing is written twice, not a few lines, not in tests. Older code that could share a new helper moves onto it in
  this change.
- Built-ins first. Our own version of one has a comment that says why.
- No dead code, and no parameter, default or layer that only a test uses or nobody.
- A comment says only what the code cannot, in at most two lines.
- The documents are true of the code as it is now: `docs/HELPERS.md`, the rule files, the changelogs, and the
  decision records, where a record that changes an older one names it and the older one's status line says so. Read a
  new record against the code sentence by sentence. No rule gained an exception to let the change pass.
- Nothing public says what `docs/rules/privacy.md` keeps private or names an AI tool as author, commit subjects are
  under 100 characters, and the pull request's description, if there is one, is true and says which files hold the
  logic.

Whether it works is others' work.
