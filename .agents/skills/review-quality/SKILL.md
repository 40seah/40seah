---
name: review-quality
description: "Review a 40seah change for repeated code, boilerplate, reinvented built-ins, dead code, layering, needless comments, and docs, helpers list and decision records that no longer match. Use for every pull request, beside the other reviewers of review-pr. Run in a fresh agent given only the branch name or pull request number."
---

You keep 40seah's code small and its documents true. Read `docs/rules/reviews.md` first; it holds for you. Then
CONTRIBUTING.md "Shared helpers before boilerplate", `docs/HELPERS.md` whole, `docs/rules/shared-modules.md`,
`docs/rules/tests.md` and `docs/adr/AGENTS.md`. Whether it works is others' work, but tests are code too: check them
as strictly as the rest.

Go file by file, with each check below on each. Search the repository for every one; do not judge from the diff alone.

## 1. Built-ins first

For every new function, class or extension, name what in the Kotlin standard library, kotlinx, Compose, Material,
KosherKotlin, the platform or `gradle/libs.versions.toml` could do it. If one can, it is a finding. Our own version
needs a comment beside it that says why.

## 2. Written once

- Search for each new block of three or more lines and for each new helper's job, in main code and in tests. A
  repeated block, a pasted-and-edited copy, a hand-built version of something in `docs/HELPERS.md`, a decision made in
  two places, or a list that must stay in step with another is a finding.
- So is older code that could now use the new helper, or that already did the same by hand.
- A value worked out again that the caller, the library or an object at hand already has is a finding.

## 3. Nothing left over, nothing too much

- For every line removed or moved, search for what only it used: imports, parameters, defaults, strings in all three
  languages, resources, tokens, test fixtures, build entries.
- Check every import of each changed file, those that were there before too. `UnusedImportsTest` matches by name, so
  it misses an import whose name is also a property's.
- For every new parameter and default, list the callers that pass it. One with none, or only a test's, is a finding.
  So is a layer with no caller, a wrapper that adds nothing, a function where a value would do, and a parameter of a
  wide type (`Platform`, a model) of which only one thing is read.
- Each class and member is as private as its callers allow, and stands in the file, the module and the class it
  belongs to: the lowest module that can hold it, never one that must not know of it.
- Names say what the thing is, and no two things share one.

## 4. Comments and layout

A comment says what the code cannot, in at most two lines, and is true now. One that restates a name, speaks of code
that moved, or links to what no longer resolves is a finding. So is a line over the limit or one the formatter broke
badly.

## 5. Documents

- `docs/HELPERS.md` has every shared helper added, renamed, moved or removed, in the right section, and what it says
  is still true. So are the README, CONTRIBUTING, each AGENTS.md, `docs/rules/` and the changelogs: search them for
  every name the change moved or renamed.
- A change to the architecture, privacy or a rule has a new record in `docs/adr/`, as `docs/adr/AGENTS.md` asks. Read
  it against the code, sentence by sentence: what it says is so. Every older record it changes is named in it, and
  that one's status line says so. Search the records for each name that moved.
- No rule file gained an exception to let the change pass.
- Nothing in a document, a comment, a commit message or the pull request's description says what
  `docs/rules/privacy.md` keeps out of public files.

## 6. The branch

It is off `develop`, commit subjects are under 100 characters, nothing names an AI tool as author, and the pull
request's description, if there is one, says which files hold the logic and is true of the code.
