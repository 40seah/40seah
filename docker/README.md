# Develop in Docker

Gradle and the app run in a container, never on the host, except the iPhone app, which needs a Mac (README.md).
`docker/dev.sh` is the only entry point. Nothing else calls `docker compose`, except the sync server in `relay/`,
which has its own Compose files ([The relay](#the-relay)).

## What you need

- Linux on x86_64, with Docker (Compose v2).
- `/dev/kvm`, and your user in the `kvm` group, for the emulator. Without KVM the Gradle commands still work and the
  emulator commands stop with a message.
- Network access for the first build (several GB of tools and dependencies) and for the tour's place search.

No JDK or Android SDK is needed on the host. Files the container writes into your worktree belong to your own
user. Screenshots, recordings, tours and logs go under `build/docker/` in the worktree, which Git ignores.

## Commands

Run them from any folder of a worktree as `docker/dev.sh <command>`. Every command first builds the image if the
Dockerfile changed and starts this worktree's container. Compose recreates the container when its image or
`compose.yaml` changed, which also stops its emulator.

| Command | Does |
|---|---|
| `image` | builds the image, then starts the container on it |
| `up` / `down` | starts (or brings up to date) or removes this worktree's container |
| `shell` | opens a shell in the container (the default with no command) |
| `gradle <args>` | runs `./gradlew <args>` in the worktree |
| `quick` | `./gradlew quick`: ktlint and the JVM tests, while you work |
| `ci` | what CI's Linux jobs run on a branch, together: JVM, each Android app with its lint and license check, iOS code and the relay's tests (see `.github/workflows/ci.yml`). Run it before every push; the pre-push hook does too |
| `screenshots` | every module's JVM screenshot tests; images land in each module's `build/screenshots/` (for some, `gradle :<module>:jvmTest --tests ...`) |
| `selftest` | shellcheck on these scripts and the Python tests of `ui.py` |
| `emulator start` / `stop` / `wipe` | boots the emulator headless and waits for it; stops it; deletes the phone |
| `install` | builds and installs 40seah's debug app, then starts it |
| `devicetest` | the tests that need a phone, so CI does not run them: of Android's key store and crypto (`data/src/androidDeviceTest`), of an app's alarms (`shell/src/androidDeviceTest`), and of how 40seah's reminders and the zmanim app's alerts and widgets are set and shown (`androidApp` and `zmanimApp`, `src/androidTest`). It sets the phone's clock to a day of the sample histories |
| `app reset en\|he\|yi` | clears the app's data, sets its language and grants it the notification permission |
| `app restart` / `pid` / `activity` | stops the app and starts it again; prints its process id; prints the activity its icon opens |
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
| `view` / `view stop` | shows the phone in your browser, to tap and type on, and prints its address; stops it |
| `bench <label> [scenario]` | counts and times the app on a synthetic history, into `build/docker/bench/<label>/` |

Notes:

- The phone commands (`install`, `devicetest`, `logcat`, `ui`, `phone`, `date`, `shot`, `record`, `app`, `tour` and
  `bench`) only reach this worktree's emulator, and stop with a message when it is not running.
- `install` and the phone commands work on 40seah. For the zmanim app, set `APP=zmanim` before the command:
  `APP=zmanim docker/dev.sh install`. `tour` and `bench` are 40seah's alone.
- `ui tap` and `ui pos` take the text on screen or `@<resource name>` (for example `@tab_calendar`), which is read
  in the app's current language from the repo's string files. One script then works in English, Hebrew and Yiddish.
- `emulator start` boots Android 35 (Google APIs, x86_64) on a Pixel 7 profile, 1080 x 2400. API 37 crash-loops
  under software graphics. The emulator, platform-tools and system image versions are pinned, with checksums, in
  the Dockerfile.
- The test phone has no PIN until you run `phone pin on`. Android hides notification text on the lock screen only
  when a PIN is set and `phone lockscreen` is `hidden` or `private`.
- `shot`, `record` and `tour` names use only letters, digits, `-` and `_`. Android ends a recording after 180 seconds. `record stop`
  also writes one frame per second to `recordings/<name>/` and a contact sheet, `recordings/<name>.png`.
- `view` mirrors the phone with scrcpy onto a virtual display inside the container, served by noVNC. Start the
  emulator first, then open the address it prints, such as `http://172.24.0.2:6080/vnc.html?...&password=...`: a
  click taps, a drag swipes, right-click is Back, middle-click is Home, and the keyboard types. The address is
  `fortyseah-net`'s on Docker's bridge network, which a Linux host reaches directly, so no host port is opened
  (Docker Desktop and WSL cannot reach it). Each run makes a new password, carried in the address, so other
  containers and other pages in the browser cannot use the phone; still run `view stop` when done. Each
  worktree's emulator gets its own port, 6080 for the first. Stopping the emulator stops the view, so run `view`
  again after `emulator start`. A black page means a piece failed: its log is `build/docker/logs/view-*.log`.
- `compare` takes `<label>` for a tour in this worktree, or `<worktree>:<label>` for one in another checkout of
  the repository. `<worktree>` is that checkout's folder name as `git worktree list` shows it, the main checkout
  included: `40seah:before` for a clone in `~/github/40seah`.
- `compare` writes one image per screen to `build/docker/compare/<before>-<after>/`, with `_` for `:` (so
  `40seah_before-after/`), and prints that folder. It fails when either tour is missing. A screen found in only
  one tour, or at different sizes, is listed in `missing.txt` in that folder.

## The pictures of the widget picker

The phone's list of widgets shows the zmanim app's by pictures in `zmanimApp/src/main/res/drawable*-nodpi`, one for each
language. A phone test draws them. After a change to how a widget looks at first, take them again with the emulator on:

```sh
docker/dev.sh devicetest "-Pandroid.testInstrumentationRunnerArguments.tests_regex=.*thePickerShowsItAsItIsAtFirst.*"
cp -r zmanimApp/build/outputs/connected_android_test_additional_output/debugAndroidTest/connected/*/drawable* zmanimApp/src/main/res/
```

The test fails when a picture is not of the right size, and takes them all the same.

## Reviewing a UI change

The tour enters synthetic data (three made-up start dates and a place search). It takes about 5 minutes for three
languages and 1.5 minutes with `--lang en`.

```sh
# in the main checkout, on develop (its folder here is 40seah)
docker/dev.sh emulator start && docker/dev.sh install && docker/dev.sh tour before
# in the branch's worktree
docker/dev.sh emulator start && docker/dev.sh install && docker/dev.sh tour after
docker/dev.sh compare 40seah:before after
```

Then read one image per screen and language from `build/docker/compare/40seah_before-after/`. Hebrew and Yiddish are laid out right to
left, so check those too. For one-off checks, use `ui`, `shot` and `record`, and read a recording through its
frames.

## Benchmarks

`bench` measures the app from outside, with nothing added to its code, on a synthetic 10-year history of regular
cycles in Brooklyn that `docker/tools/bench.py` writes into the database the app makes. It runs six scenarios
(switching tabs, swiping months, pulling down the calendar strip, toggling Hebrew months, searching a place, and a
minute with no input) and a cold start, then writes `report.txt`:

- Calls: how often the engine's timeline and status, the settings read and the place search run, counted with
  `jdb` breakpoints in the debug build. Each status runs a timeline too, counted in the timeline column. Counts
  hold on any phone, give or take one recompute: a scenario may catch a minute tick, and the cold start varies by
  one.
- Times: cold start to first screen (`am start -W`, 10 starts) and frame times (`dumpsys gfxinfo`, 5 runs) of
  the release build, signed with the debug key and compiled with its baseline profile (`speed-profile`), so every
  build is timed in the same state. The emulator's times only compare one build with another.

All scenarios take about 15 minutes; `bench <label> <scenario>` runs one, with the cold start. The run replaces
the app on the emulator with the release build and the synthetic history: `install` puts the debug build back
over it, keeping the history, and `app reset en` clears the history. The history ends just before the phone's date
when `bench` runs, so set `date` first to move it.

## Several worktrees

Each worktree has its own container, emulator, phone and Gradle daemons, in the Compose project
`fortyseah-<worktree folder>`: lowercased, with every character but letters, digits, `-` and `_` turned into `-`
(`release-0.1.1` becomes `fortyseah-release-0-1-1`, so `a.b` and `a-b` would share one). They share one network
container, `fortyseah-net`, so the emulators pick free ports on their own and Gradle's cache locks work across
them. Nothing is published on host ports.

A worktree's container may use 16 GB of memory and no swap. Past that the kernel kills a process in it, normally the
largest: a build then fails with "Gradle build daemon disappeared unexpectedly", or the emulator is gone. A Gradle
daemon idle for one minute stops and gives its memory back. `quick`, `ci` and `screenshots` take turns over all
worktrees: a second one waits for the first to end. `gradle <args>` does not wait.

That limit is for each container. To set one for all of them together, on a machine whose Docker uses systemd's cgroups
(`docker info` says `Cgroup Driver: systemd`), run this once. It holds after a restart too; `sudo systemctl revert
fortyseah.slice` takes it away.

```sh
sudo systemctl set-property fortyseah.slice MemoryMax=40G
```

Past it, too, the kernel kills a process in one of them.

The one adb server runs in `fortyseah-net`, so removing a worktree's container never cuts off another's phone.
`fortyseah-net` keeps the image it started on, since recreating it would cut every worktree off the network. After
a change to the platform-tools pin, run `down` in every worktree, then `docker rm -f fortyseah-net`.

## The relay

The sync server ([relay/README.md](../relay/README.md)) is run with `docker compose` itself. Its tests, which
`docker/dev.sh ci` runs too, are `docker compose -f relay/compose.yaml run --rm test`. To put it where the dev
containers reach it, at `http://127.0.0.1:8787` inside them, run `docker/dev.sh up` first, then:

```sh
docker compose -f relay/compose.yaml -f relay/compose.dev.yaml up -d --build relay
docker compose -f relay/compose.yaml -f relay/compose.dev.yaml down
```

While it runs, the app's own client is tested against it with this, which skips nothing:

```sh
docker/dev.sh gradle :data:jvmTest --tests '*RealRelayTest' -Pfortyseah.relay=http://127.0.0.1:8787
```

It joins `fortyseah-net`, so there is one relay for every worktree: the one from the worktree that ran `up` last.

`SharingHistoriesTest` needs no relay. It plays a few hundred random histories of two phones; after a change to sharing,
play many more with this:

```sh
docker/dev.sh gradle :data:jvmTest --tests '*SharingHistoriesTest' -Pfortyseah.histories=40000
```

## Where things live

- `build/docker/` in the worktree: `shots/`, `recordings/`, `tour/<label>/<lang>/`, `compare/`, `logs/`.
- Docker volumes `fortyseah-gradle` (Gradle and Kotlin/Native caches) and `fortyseah-sdk-images` (emulator system
  images) are shared by every worktree; `dev.sh` creates them. Each worktree also has a `<project>_state` volume with its phone and
  emulator state.
- To delete the shared caches, stop every worktree's container with `down`, then run
  `docker volume rm fortyseah-gradle fortyseah-sdk-images`. The next build downloads them again.
- To delete one worktree's phone, run `docker/dev.sh emulator wipe`, or remove its `<project>_state` volume after
  `down`.
- Python writes no bytecode in the container, so no `__pycache__` appears in the worktree.
