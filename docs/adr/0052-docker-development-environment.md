# 0052. Gradle and the app run only in Docker, through docker/dev.sh

- Status: Accepted, amended by [0055](0055-iphone-builds-on-a-mac.md),
  amended by [0159](0159-the-checks-run-before-a-push-and-shared-fixtures-stand-alone.md)
- Date: 2026-12-16

## Context

Builds on the host depended on each machine's JDK, Android SDK and emulator, and several worktrees on one machine
fought over the emulator and adb. Agents and reviewers also need a way to run the app and look at its screens
without a desktop. The owner decided on 16 December 2026 how the project is built and run locally.

## Decision

- Gradle and the app run only through `docker/dev.sh`, never on the host. `docker/README.md` lists the commands.
- One image serves every worktree. Each worktree gets its own container, with its own emulator, phone and Gradle
  daemons; all of them join one network container, `fortyseah-net`, which also runs the one adb server, and they
  share the Gradle and system image caches.
- Only Linux on x86_64 with KVM is supported for the emulator; without KVM the Gradle commands still work.
- The emulator runs Android 35 (Google APIs, x86_64), since API 37 crash-loops under software graphics. The
  emulator, platform-tools and system image versions are pinned, with checksums, in the Dockerfile.
- The pre-push hook is unchanged for now: it still runs `./gradlew quick` on the host.

## Consequences

- The host needs only Docker, and KVM for the emulator. The first build downloads several GB.
- Contributors on macOS or Windows cannot run the emulator this way.
- A contributor who turns on the pre-push hook still needs a JDK on the host, or pushes with `--no-verify` after
  `docker/dev.sh quick` has passed.
- Moving to a newer emulator or system image is a change to the Dockerfile's pins, reviewed like any other.
