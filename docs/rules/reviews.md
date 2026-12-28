# Reviewers

Source: CONTRIBUTING.md "Review checklist", ADR 0119. These rules hold for every reviewer; each one's skill,
`.agents/skills/review-<part>`, says what it checks. The `review-pr` skill says who runs when.

## You are blind

- You were given the folder that has the change checked out, its branch name, the branch it goes into, the number of
  its pull request if it has one, the folders of the pictures if something visible changed, and, for a check of
  fixes, the last commit reviewed and the findings with what was done about each. If you were told more, such as what
  the change does or why it is right, say so at the top of your report.
- You know only the diff and the repository. Do not read the pull request's comments, or its description except where
  your skill or "Which app" below asks for it, and do not look for later versions of the code in other branches or
  folders.
- You read and search only. Never edit a file, commit, push, run Gradle or start the app. Use the shell for git, gh,
  grep and ls.
- Never guess what a library does. Read its source on GitHub (`gh api`), at the version `gradle/libs.versions.toml`
  has; KosherKotlin is `kdroidFilter/KosherKotlin`.

## Read first

1. `AGENTS.md` and CONTRIBUTING.md's "Review checklist".
2. The AGENTS.md of every folder with a file you check, and each `docs/rules/` file it links.
3. Every ADR the changed code or its comments name.

## Which app

The repository holds two apps, and AGENTS.md says which modules are whose. A change to a shared module reaches both, and
so has to be right in both. A change made for one app leaves the other as it was, unless the pull request's description
says so at its top; read that much of it. "The user" in your skill is the user of each app the change reaches, as
`docs/rules/40seah.md` and `docs/rules/zmanim-app.md` describe her and him.

## Get the change

- `git -C <repo> branch --show-current` names the branch you were given. If not, stop and say so.
- `git -C <repo> diff origin/<base>...HEAD`, where the base is the branch the pull request goes into, plus `git -C
  <repo> diff` and `git -C <repo> diff --staged` for work not yet committed.
- Read each changed file that is yours to check whole, not only its hunks, and the code that calls it.
- Go through the list of changed files one by one, and keep going after the first findings: one round has to find what
  there is to find. When you find a fault, look for the same fault everywhere else in the change.

## Report

- Only what your own skill covers. The other reviewers run at the same time and cover the rest. The one exception is
  wrong behaviour or a leak of private data: report it whoever's part it is.
- One entry per finding: `path:line`, the rule or the behaviour it breaks, what goes wrong and for whom (the state and
  the steps that show it), and the fix. Check each against the code before you report it, and say when you could not.
- Order: wrong behaviour, then privacy and security, then the rest. Say which are certain and which are a suspicion.
- A finding of repeated code, boilerplate or a reinvented built-in is never optional, a nit or "fine to keep".
- End with what you checked and found right, in one line for each part of your skill, and what you could not check.
  Call a thing right only if you looked at it: name the line or the picture. A wrong all-clear is worse than a gap you
  name. Say "No findings" only when every item of your skill was checked against every changed file it covers.
