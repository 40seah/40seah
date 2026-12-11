# Contributing to 40seah

Thank you for helping. 40seah is a free community app, and it handles some of the most private data a couple has,
so the bar for privacy and correctness is high.

## Before you start

- **Contributor license agreement.** Every contribution needs a signed contributor license agreement (CLA) before
  it can be merged. The CLA text and the bot that collects signatures will be set up before the first outside
  pull request is accepted.
- **Halachic rules** change only with a source and with test cases. Every rule is a setting with a default; a
  change to a default needs review by the project's rav.
- Open an issue first for anything larger than a small fix, so the approach can be agreed before you write code.

## Workflow

1. Branch from `develop` and open your pull request against `develop`. Nothing is pushed or merged to `main`
   except releases.
2. Run `./gradlew check` before pushing. It runs the unit tests, Android lint, ktlint and the dependency license
   check. `./gradlew ktlintFormat` fixes most style problems.
3. CI runs the same checks on Linux and builds the iOS side on macOS. Both must pass.
4. Record any decision that affects the architecture, privacy or rules as a new file in `docs/adr/`.

## Privacy and security rules

- No analytics, crash reporting, advertising or other third-party SDKs that send data off the phone.
- No new permission without a stated reason in the pull request.
- No secrets, signing keys or keystores in the repository, ever. Release signing happens outside CI.
- New dependencies must be under a license compatible with GPL-3.0 (the license check enforces an allow-list).

## Wording

- Never call the seven days "clean". Use "the seven days" or "seven days".
- Notifications and anything visible on a locked screen must not reveal what the app is about.

## Reporting security problems

Please do not open a public issue. Use GitHub's private vulnerability reporting for this repository.
