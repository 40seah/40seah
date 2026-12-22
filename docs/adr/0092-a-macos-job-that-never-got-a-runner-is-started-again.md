# 0092. A macOS job that never got a runner is started again

- Status: Accepted
- Date: 2026-12-22
- Amends: [0009](0009-ci-and-ios-project.md)

## Context

GitHub is short of arm64 macOS runners, and cancels a job that gets none within about 15 minutes. The run turns red
though nothing failed, and someone has to re-run the job by hand (ADR 0009). It happened twice on `develop` on
22 December 2026. The owner decided that day to have it done automatically.

## Decision

- **One retry.** `.github/workflows/retry-macos.yml` starts after every CI run. When the first attempt failed only
  because the macOS job never got a runner, it starts that job again, once. A second miss stays red.
- **Never over a real failure.** It does nothing unless every other job passed or was skipped, since the run would stay
  red and could not be re-run by hand until the retry ended.
- **Never over a newer run.** A retry joins CI's concurrency group again, where it could cancel the run of a newer push.
  It does nothing, with a warning, when a newer CI run in that group has not finished.
- **A write token, kept small.** The job has `actions: write` and nothing else, and a pull request from a fork can start
  it. So it checks out and downloads nothing, and gets the run's id and branch name through the environment, never as
  part of the script. A re-run keeps the rights of the run it repeats.

## Consequences

- A red `develop` more often means a real failure. A green one can come up to an hour later than the first attempt.
- On `main` the release does not wait for macOS, and no job depends on macOS, so a retry never publishes again.
- When a newer run has not finished, the older one stays red. The newer one runs macOS only if its own changes ask for
  it, so iOS code can stay untested on `develop` until the older run is re-run by hand or the next release runs macOS.
- A merge, or a release on `main`, pushed while a retry runs waits for it, up to about an hour, as it would for a
  re-run by hand.
- A fork's pull request whose run had to be approved first may start at a second attempt, which is not retried.
- GitHub runs this workflow only from `develop`, so a change to it takes effect after it is merged.
