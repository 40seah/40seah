# 0054. Releases are squashed from develop into main, with the changelog as their notes

- Status: Accepted, amended by [0073](0073-whats-new-after-an-update.md)
- Date: 2026-12-16
- Amends: [0008](0008-branching.md), [0050](0050-releases-from-main.md)

## Context

Work flows from feature branches into `develop`, and from `develop` into `main` as a release (ADR 0008). The
repository allows only squash merges and deletes a pull request's branch once it is merged. Before the first release
pull request (0.1.1), nothing said how `develop` reaches `main`, and the release notes were the list GitHub generates,
which for a squashed release names only the release pull request. The owner decided on 16 December 2026 that `main`
reads one commit per release, that `develop` holds the full history, and that the notes come from a changelog.

## Decision

- **A release is one squashed commit on `main`.** A pull request from `develop` into `main` is squashed, so `main`
  reads one commit per release from 0.1.1 on; its history up to 0.1.0 is `develop`'s. Feature pull requests are
  squashed into `develop`, as before.
- **Only `develop` goes into `main`.** The workflow `.github/workflows/release-source.yml` runs the check "Release from
  develop", required on `main`, which fails a pull request into `main` from any other branch, so `main` never holds
  work that `develop` lacks. It has no paths filter and no job condition, so the check is never skipped. It guards
  against mistakes: a pull request runs its own copy of the workflow, so it cannot stop someone who edits that file.
- **The release notes are the changelog.** `CHANGELOG.md` holds a section per version, headed `## <versionName>`. The
  release job reads the section at the release commit through the API, without a checkout, and stops before
  signing if it is missing.
- **The release is recorded in `develop`.** After the release is published, the job "Record the release in develop"
  (`develop-sync` in `ci.yml`) records `main`'s commit as merged into `develop` with `git merge -s ours`, which
  changes no file. The next release pull request's changes then show only what is new since. It first checks that the
  release came from this repository's `develop`, that `main`'s commit has exactly that commit's files, and that
  `develop` still holds it; otherwise it fails rather than drop anything. It is a job of its own, without the
  signing key, so it can be re-run alone. It is the second job that may write to the repository, beside the
  release job (ADR 0050): it pushes to `develop` only.
- **`develop` cannot be deleted or force-pushed.** A ruleset blocks both, with no bypass. As the default branch,
  `develop` is never deleted by the automatic deletion of merged branches either. It still has no review rule.

## Consequences

- The check "Release from develop" is required in `main`'s branch protection, a setting outside the repository.
- A release needs its `CHANGELOG.md` section on `develop`, beside the version bump (CONTRIBUTING.md, step 5).
- The bot's push to `develop` starts no CI run, which is harmless, since it changes no file. The push needs
  `develop` to accept direct pushes: a rule requiring pull requests, linear history or status checks on `develop`
  would stop it.
- A release pull request's commit list still includes earlier releases' commits, since only a merge commit on
  `main` would make them part of its history; its changes and the changelog show what the release holds.
