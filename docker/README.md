# Develop in Docker

Gradle and the app run in a container, never on the host. `docker/dev.sh` is the only entry point. Nothing else
calls `docker compose`.

## What you need

- Linux on x86_64, with Docker (Compose v2).
- `/dev/kvm`, and your user in the `kvm` group, for the emulator. Without KVM the Gradle commands still work and the
  emulator commands stop with a message.
- Network access for the first build (several GB of tools and dependencies) and for the tour's place search.

No JDK or Android SDK is needed on the host. Files the container writes into your worktree belong to your own
user. Everything it produces goes under `build/docker/` in the worktree, which Git ignores.

## Commands

Run them from any folder of a worktree as `docker/dev.sh <command>`. The first command builds the image and starts
the container; every command starts it when it is not running.

| Command | Does |
|---|---|
| `image` | builds the image |
| `up` / `down` | starts or removes this worktree's container |
| `shell` | opens a shell in the container (the default with no command) |
| `gradle <args>` | runs `./gradlew <args>` in the worktree |
| `quick` | `./gradlew quick`: ktlint and the JVM tests. Run it before every push |
| `ci` | what CI's Linux job runs: `check :androidApp:assembleDebug` |
| `screenshots` | the JVM screenshot tests; images land in `ui/build/screenshots/` |
| `selftest` | shellcheck on these scripts and the Python tests of `ui.py` |
| `emulator start` / `stop` / `wipe` | boots the emulator headless and waits for it; stops it; deletes the phone |
| `install` | `:androidApp:installDebug`, then starts the app |
| `app reset en\|he\|yi` | clears the app's data, sets its language and grants the notification permission |
| `ui ls` | lists what is on screen, with positions and whether each can be tapped |
| `ui tap <text> [n]` | taps the nth element with that text or description |
| `ui pos <text> [n]` | prints the position of that element, and fails if it is not on screen |
| `ui type <text>` | types text |
| `ui at <x> <y>` | taps a position, for elements that have no text |
| `ui swipe <x1> <y1> <x2> <y2> [ms]` | swipes |
| `ui back` / `home` | presses Back or Home |
| `ui lock` / `unlock` | locks the phone; unlocks it and enters the PIN when one is set |
| `phone pin on` / `off` | sets the test PIN (1234) or clears it |
| `phone lockscreen all\|private\|hidden` | what notifications show on the lock screen |
| `date "YYYY-MM-DD HH:MM"` | sets the phone's clock and restarts the app |
| `shot <name>` | screenshot with a store-style status bar, to `build/docker/shots/<name>.png` |
| `record start <name>` / `stop` | records the screen to `build/docker/recordings/<name>.mp4` |
| `tour <label> [--lang en\|he\|yi]` | screenshots the main screens, in all three languages unless `--lang` picks one |
| `compare <before> <after>` | puts the screens of two tours side by side |
| `logcat` | the app's log |

Notes:

- `ui tap` and `ui pos` take the text on screen or `@<resource name>` (for example `@tab_calendar`), which is read
  in the app's current language from the repo's string files. One script then works in English, Hebrew and Yiddish.
- `emulator start` boots Android 35 (Google APIs, x86_64) on a Pixel 7 profile, 1080 x 2400. API 37 crash-loops
  under software graphics.
- The test phone has no PIN until you run `phone pin on`. Android hides notification text on the lock screen only
  when a PIN is set and `phone lockscreen` is `hidden` or `private`.
- `record` names use only letters, digits, `-` and `_`. Android ends a recording after 180 seconds. `record stop`
  also writes one frame per second to `recordings/<name>/` and a contact sheet, `recordings/<name>.png`.
- `compare` writes one image per screen to `build/docker/compare/<before>-<after>/` and prints that folder. It
  fails when either tour is missing. A screen found in only one tour, or at different sizes, is listed in
  `missing.txt` in that folder.
- A label is `<label>` for a tour in this worktree, or `<worktree>:<label>` for one in another worktree.

## Reviewing a UI change

The tour enters synthetic data (three made-up start dates and a place search). It takes about 5 minutes for three
languages and 1.5 minutes with `--lang en`.

```sh
# in a worktree on develop
docker/dev.sh emulator start && docker/dev.sh install && docker/dev.sh tour before
# in the branch's worktree
docker/dev.sh emulator start && docker/dev.sh install && docker/dev.sh tour after
docker/dev.sh compare develop-wt:before after
```

Then read one image per screen and language from `build/docker/compare/`. Hebrew and Yiddish are laid out right to
left, so check those too. For one-off checks, use `ui`, `shot` and `record`, and read a recording through its
frames.

## Several worktrees

Each worktree has its own container, emulator and phone (project `fortyseah-<worktree folder>`). They share one
network container, `fortyseah-net`, so the emulators pick free ports on their own and Gradle's cache locks work
across them. Nothing is published on host ports.

## Where things live

- `build/docker/` in the worktree: `shots/`, `recordings/`, `tour/<label>/<lang>/`, `compare/`, `logs/`.
- Docker volumes `fortyseah-gradle` (Gradle and Kotlin/Native caches) and `fortyseah-sdk-images` (emulator system
  images) are shared by every worktree. Each worktree also has a `<project>_state` volume with its phone and
  emulator state.
- To delete the shared caches, stop every worktree's container with `down`, then run
  `docker volume rm fortyseah-gradle fortyseah-sdk-images`. The next build downloads them again.
- To delete one worktree's phone, run `docker/dev.sh emulator wipe`, or remove its `<project>_state` volume after
  `down`.
- Python writes no bytecode in the container, so no `__pycache__` appears in the worktree.
