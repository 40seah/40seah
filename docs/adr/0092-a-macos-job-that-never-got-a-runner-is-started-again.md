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
- **Never over a real failure.** It does nothing when any job failed, since the run would stay red and could not be
  re-run by hand until the retry ended.
- **Never in the way of newer work.** A retry joins CI's concurrency group again, where it could cancel or hold up the
  run of a newer push. It does nothing when a newer CI run on the branch has not finished.
- **A write token, kept small.** The job has `actions: write` and nothing else, and a pull request from a fork can start
  it. So it checks out and downloads nothing, and gets the run's id and branch name through the environment, never as
  part of the script. A re-run keeps the rights of the run it repeats.

## Consequences

- A red `develop` more often means a real failure. A green one can come up to an hour later than the first attempt.
- On `main` the release does not wait for macOS, and no job depends on macOS, so a retry never publishes again.
- When a newer run is waiting, the older commit's run stays red, and is re-run by hand if its result matters.
- GitHub runs this workflow only from `develop`, so a change to it takes effect after it is merged.
