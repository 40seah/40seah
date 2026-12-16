# 40seah

A private, local-first calendar for the laws of family purity. It shows at a glance whether a couple is
separated or permitted and what comes next, and works out zmanim, Hebrew dates, Shabbos and Yom Tov on the phone.

- **Private by design:** no accounts, no sign-in, no analytics. Entries stay on the phone. See the
  [privacy policy](PRIVACY.md).
- **Free and open source** under the GNU GPL v3.0.
- **Android first**, with iOS to follow on the same shared engine.

> Status: early development (milestones M5 to M9: Today, entry, calendar, zmanim, settings, first run, reminders, backup, export and app lock). Not ready for use.

## Project layout

| Module | What it is |
| --- | --- |
| `zmanim` | Pure Kotlin zmanim, Hebrew dates and the offline city list. Shared with a zmanim app to come, so no niddah rule or text goes in it (ADR 0039). |
| `engine` | Pure Kotlin halachic engine, built on `zmanim`. No platform code, so it is tested on any machine. |
| `data` | Local storage in SQLite (SQLDelight): the user's entries and settings, and the change log that backup and sync replay. |
| `design` | The design system in Compose Multiplatform: the theme, the shared pieces, and date and time text. Shared like `zmanim`. |
| `zmanim-ui` | The zmanim page, place search and the city list file. Shared like `zmanim`. |
| `diagnostics` | Bug reports for testers: debug mode, its log and a report the tester saves. Shared like `zmanim`. |
| `ui` | 40seah's own screens, built on `design` and `zmanim-ui` and used by every app below. |
| `androidApp` | The Android app (`app.fortyseah`). A thin wrapper that shows the `ui` screens. |
| `desktopApp` | A desktop window showing the same screens, for quick checks on a Linux machine. Not released. |
| `testkit` | Fixtures shared by every module's tests: places, a test clock and an empty store. Not shipped. |
| `tools/placelist` | Builds the city list that ships in the app from GeoNames data (the tool is not shipped). |
| `iosApp` | The SwiftUI shell for iPhone, generated with XcodeGen from `iosApp/project.yml`. |

Decisions and the reasons for them are in [`docs/adr/`](docs/adr/).

## Building on Linux

Gradle and the Android emulator run in a container, so the host needs only Docker, and KVM for the emulator. Run
everything through `docker/dev.sh`, never `./gradlew` on the host. [`docker/README.md`](docker/README.md) lists
every command.

```sh
docker/dev.sh gradle check              # unit tests, Android lint, ktlint, dependency license check
docker/dev.sh quick                     # ktlint and the JVM tests; run before every push
docker/dev.sh emulator start            # boot a headless phone
docker/dev.sh install                   # build and install on that phone, and start the app
docker/dev.sh screenshots               # screen tests; screenshots land in ui/build/screenshots
docker/dev.sh gradle ktlintFormat       # fix code style
```

To see the app, `docker/dev.sh shot <name>` saves a screenshot to `build/docker/shots/`, and `docker/dev.sh tour
<label>` screenshots the main screens in English, Hebrew and Yiddish.

To install on your own phone, build the debug APK with `docker/dev.sh gradle :androidApp:assembleDebug` and
install `androidApp/build/outputs/apk/debug/androidApp-debug.apk` with `adb install`. Every CI run also attaches
the debug APK as a downloadable artifact, `40seah-debug-<run>`. Its version in Settings › About reads
`0.1.0+<run>.<commit>`, so you can see which build a phone has.

## Building for iOS

iOS needs a Mac with Xcode. Linux machines skip the iOS targets, and CI builds them on a macOS runner.

```sh
brew install xcodegen
cd iosApp && xcodegen generate && open iosApp.xcodeproj
```

## Branches

All work branches off `develop`, and pull requests target `develop`. `main` receives only releases.

## Data

The city list in the app is built from [GeoNames](https://www.geonames.org/) data under
[CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). See [`tools/placelist`](tools/placelist/README.md).

## License

GNU General Public License v3.0. See [LICENSE](LICENSE). Contributions need a contributor license agreement;
see [CONTRIBUTING.md](CONTRIBUTING.md).
