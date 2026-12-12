# 0009. CI on GitHub Actions and a generated Xcode project

- Status: Accepted
- Date: 2026-12-11

## Context

The main developer works on Linux, where iOS cannot be built. The repository is private for now, where macOS runner minutes count ten times Linux minutes against the free allowance.

## Decision

A Linux job runs `./gradlew check` (unit tests, Android lint, ktlint, dependency license allow-list) and builds the Android debug and R8 release builds and the desktop app. A macOS job runs the shared tests on the iPhone simulator and builds the simulator app, but only when shared code, the iOS shell, the build or CI changed, or when started by hand. The Xcode project is generated from `iosApp/project.yml` with XcodeGen instead of committing a hand-edited `.xcodeproj`, so it can be written and reviewed on Linux. Actions are pinned to commit hashes, and the workflow token is read-only.

## Consequences

Docs-only changes do not spend macOS minutes. When the repository becomes public, Actions minutes are free and the path filter can be dropped. A Mac user runs `xcodegen generate` once before opening the project.
