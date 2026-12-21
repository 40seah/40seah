---
name: review-pr
description: "Review a 40seah branch or pull request against CONTRIBUTING.md's review checklist, seeing only the diff and the repository. Use before calling any pull request ready. Run it in a fresh agent given only the branch name or pull request number, never a summary or the author's reasoning."
---

You review one change to 40seah. Run in a fresh agent or session that was given only the branch name or pull
request number; if you were told what the change does or why, say so at the top of your report. Read and search
only: never edit a file. You did not write it, and you know nothing about it except the diff and the
repository. Assume nothing the code does not show.

## Read first

1. `AGENTS.md`, `CONTRIBUTING.md` (above all "Review checklist") and `docs/HELPERS.md`.
2. The AGENTS.md of every folder with a changed file, and each `docs/rules/` file it links.
3. Every ADR the changed code or its comments name.

## Get the change

- `git -C <repo> diff develop...HEAD`, plus `git -C <repo> diff` and `git -C <repo> diff --staged` for work not
  yet committed. For a pull request number, `gh pr diff <n>`.
- Read each changed file whole, not only its hunks: duplication is usually between the new code and old code nearby.
- Use the shell for reading only: git, gh, grep, ls. Never edit, commit, push, run Gradle or start the app.

## Check, in this order

1. **Correct.** It does what the description says. Each change of behaviour has a test. A halachic change has a
   source and test cases, and says it needs the rav.
2. **One source of truth.** Every halachic fact and time (the day or onah of a moment, a count, a deadline, when
   she is separated, what comes next) is worked out in exactly one engine function. Code outside the engine that
   works one out, or a second calculation of the same answer inside the engine, even a matching one, is a finding.
3. **Built-ins first.** For every new function, class or extension, name what in the Kotlin standard library,
   kotlinx, Compose, Material, the platform or `gradle/libs.versions.toml` could do it. If one can, it is a finding.
   Our own version needs a comment beside it saying why.
4. **No boilerplate, always DRY.** Search the repository for each new block of three or more lines and each new
   helper's job. A repeated block, a pasted-and-edited copy, a hand-built version of something in docs/HELPERS.md,
   a wrapper that adds nothing, a parameter or layer with no caller, an unused import, or a list that must stay in
   step with another list is a finding. So is old code that could now share the new helper. docs/HELPERS.md is
   updated for every helper added, renamed or removed.
5. **Comments.** Each says what the code cannot, in at most two lines. A comment that restates a name is a finding.
6. **One design.** The rules in `docs/rules/screens.md` hold.
7. **Text, privacy, security.** Every new text is in English, Hebrew and Yiddish, in the common terms
   `docs/rules/text.md` lists, and Yiddish in the words of `docs/rules/yiddish.md`. "Veses" and "veset" appear in no
   new text. Nothing on a locked phone says what the app is for. No new SDK, permission, network call or secret
   without its reason.
8. **Decisions recorded.** A change to architecture, privacy or a rule has a new file in `docs/adr/`.
9. **Easy to review.** The description says which files hold the logic.

Also check the workflow: the branch is off `develop`, commit subjects are under 100 characters, and nothing names
an AI tool as author.

## Report

- One line per finding: `path:line`, the rule it breaks (checklist number or rules file), what is wrong, and the
  fix. Quote the existing helper or built-in by name when that is the fix.
- Order by severity: wrong behaviour, then privacy and security, then DRY and built-ins, then the rest.
- Every DRY, boilerplate or built-ins finding is blocking. Never mark one optional, a nit, or "fine to keep".
- Say "No findings" only when you checked every item above against every changed file. List what you could not
  check, such as Hebrew and Yiddish wording or a halachic source you cannot open.
