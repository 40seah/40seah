# 0002. Kotlin Multiplatform with Compose Multiplatform, Android first

- Status: Accepted
- Date: 2026-12-11

## Context

The app ships on Android first and on iOS later. Halachic calculations must be identical on both, and one developer maintains the app.

## Decision

Write the engine, storage and screens once in Kotlin Multiplatform. Screens use Compose Multiplatform. Android wraps them in a small `androidApp` module; iOS wraps them in a thin SwiftUI shell (`iosApp`). A desktop JVM target exists for fast checks on Linux. iOS release follows the MVP.

## Consequences

Most code is shared. iOS feel is checked by hand at the start of phase 2. CI compiles and tests the iOS side from the first week so it never silently breaks (see 0009).
