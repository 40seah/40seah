# 40seah

A private, local-first calendar for the laws of family purity. It shows at a glance whether a couple is
apart or permitted and what comes next, and works out zmanim, Hebrew dates, Shabbos and Yom Tov on the phone.

- **Private by design:** no accounts, no sign-in, no analytics. Entries stay on the phone unless you choose to share,
  back up or export them, or, as a tester, save a full report. See the [privacy policy](PRIVACY.md).
- **Free and open source** under the GNU GPL v3.0.
- **Android and iPhone**, on one shared engine.

## Get the app

<a href="https://play.google.com/store/apps/details?id=app.fortyseah"><img alt="Get it on Google Play" height="60" src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png"></a>
<a href="https://apps.apple.com/us/app/40seah-mikvah-calendar/id6848382223"><img alt="Download on the App Store" height="40" src="https://toolbox.marketingtools.apple.com/api/v2/badges/download-on-the-app-store/black/en-us"></a>

On Google Play the app is invite only for now. To get an invite, email [invite@40seah.org](mailto:invite@40seah.org)
with the email address of the Google account you use on Google Play. Once you're added, join the test at
<https://play.google.com/apps/testing/app.fortyseah> with that account, then install the app from the Google Play
link above.

<sub>Google Play and the Google Play logo are trademarks of Google LLC. Apple, the Apple logo and App Store are trademarks of
Apple Inc., registered in the U.S. and other countries.</sub>

> Status: early development (milestones M5 to M9: Today, entry, calendar, zmanim, settings, first run, reminders, backup, export and app lock). The store versions are early releases.

## Project layout

| Module | What it is |
| --- | --- |
| `places` | Pure Kotlin places, with the offline city list's file and search. Shared with the zmanim app, so no niddah rule or text goes in it (ADRs 0039, 0107). |
| `zmanim` | Pure Kotlin zmanim, Hebrew dates and the groups of minhagim, built on `places`. Shared like `places`. |
| `store` | The phone's database in SQLite (SQLDelight): its tables, the change log that backup and sync replay, and the settings. Shared like `places`. |
| `engine` | Pure Kotlin halachic engine, built on `zmanim`. No platform code, so it is tested on any machine. |
| `data` | What 40seah keeps in the `store`: the user's entries and minhag, with export and partner sharing. |
| `design` | The design system in Compose Multiplatform: the theme, the shared pieces, date and time text, and the phone's display settings and language. Shared like `places`. |
| `calendar-ui` | The month calendar, with Hebrew months, holidays and their times, its settings and the frame of a day's card. Shared like `places`. |
| `zmanim-ui` | The zmanim page, the user's place (finding, keeping and picking it) and the city list file. Shared like `places`. |
| `diagnostics` | Reporting a problem: the page, and for testers debug mode, its log and a full report they save. Shared like `places`. |
| `shell` | An app's frame apart from its features: its theme, how its pages move, its back stack, the clock its screens are drawn by, What's new, Settings' frame with its search, the language card, the app's version, and setting and showing its notifications. Shared like `places`. |
| `ui` | 40seah's own screens, built on `design`, `calendar-ui`, `zmanim-ui`, `diagnostics` and `shell` and used by every 40seah app below. |
| `androidApp` | The Android app (`app.fortyseah`). A thin wrapper that shows the `ui` screens. |
| `luach-ui` | The screens of the zmanim app, Zmanim & Jewish Calendar, built on the shared modules alone (ADR 0132). |
| `zmanimApp` | That app for Android (`app.fortyseah.zmanim`): a thin wrapper like `androidApp`, and its home screen widgets (ADR 0160). Not released yet. |
| `desktopApp` | A desktop window showing the same screens, for quick checks on a Linux machine. Not released. |
| `testing` | Fixtures shared by every module's tests: places, a test clock and an empty store. Not shipped. |
| `testkit` | 40seah's own fixtures, on top of `testing`: made-up histories and pairs of phones. Not shipped. |
| `screenkit` | What screen tests share to draw off screen, 40seah's and the zmanim app's. Not shipped. |
| `tools/placelist` | Builds the city list that ships in the app from GeoNames data (the tool is not shipped). |
| `iosApp` | The SwiftUI shell for iPhone, generated with XcodeGen from `iosApp/project.yml`. |
| `relay` | The sync server for partner sharing, which holds sealed calendars it cannot read. TypeScript with no packages. |

Decisions and the reasons for them are in [`docs/adr/`](docs/adr/).

## Building on Linux

Gradle and the Android emulator run in a container, so the host needs only Docker, and KVM for the emulator. Run
everything through `docker/dev.sh`, never `./gradlew` on the host. [`docker/README.md`](docker/README.md) lists
every command.

```sh
docker/dev.sh gradle check              # unit tests, Android lint, ktlint, dependency license check
docker/dev.sh ci                        # what CI's Linux jobs check; run before every push
docker/dev.sh quick                     # ktlint and the JVM tests alone, while you work
docker/dev.sh emulator start            # boot a headless phone
docker/dev.sh install                   # build and install on that phone, and start the app
docker/dev.sh screenshots               # screen tests; images land in each module's build/screenshots
docker/dev.sh gradle ktlintFormat       # fix code style
```

To see the app, `docker/dev.sh shot <name>` saves a screenshot to `build/docker/shots/`, and `docker/dev.sh tour
<label>` screenshots the main screens in English, Hebrew and Yiddish.

To install on your own phone, build the debug APK with `docker/dev.sh gradle :androidApp:assembleDebug` and
install `androidApp/build/outputs/apk/debug/androidApp-debug.apk` with `adb install`. Every CI run also attaches
the debug APK as a downloadable artifact, `40seah-debug-<run>`. The zmanim app is `:zmanimApp:assembleDebug`, and
`zmanim-debug-<run>` in CI. The version in Settings › About reads
`0.1.0+<run>.<commit>`, so you can see which build a phone has.

## Building for iOS

iOS needs a Mac with Xcode and JDK 21, the one place the build runs outside Docker: Xcode runs Gradle to compile
the shared code. Linux machines skip the iOS targets, and CI builds them on a macOS runner.

```sh
brew install xcodegen
brew install --cask temurin@21
cd iosApp && xcodegen generate && open iosApp.xcodeproj
```

The app is iPhone only. `iosApp/project.yml` holds the owner's team and signs Release builds, which are what
Product › Archive makes, with the App Store profile `40seah App Store` (ADR 0056). That profile needs no registered
iPhone. To build for a phone on another team, change `DEVELOPMENT_TEAM` and the profile's name there. The
simulator needs no signing.

Once, before the first upload:

1. In Xcode, open Settings › Apple Accounts › your team › Manage Certificates, then + › Apple Distribution.
2. On developer.apple.com, under Certificates, Identifiers & Profiles, register the App ID `app.fortyseah`. Then add
   a profile of type Distribution › App Store Connect for it, with that certificate, named `40seah App Store`.
3. In Xcode, open Settings › Apple Accounts and click Download Manual Profiles.
4. In App Store Connect, add the app under Apps › New App, with the bundle ID `app.fortyseah`.

For each upload:

1. Raise `CURRENT_PROJECT_VERSION` in `iosApp/project.yml`, because every upload needs a new build number. Keep
   `MARKETING_VERSION` equal to Android's `versionName`. Then run `xcodegen generate`.
2. In Xcode, choose "Any iOS Device (arm64)", then Product › Archive.
3. In the Organizer, choose Distribute App › App Store Connect › Upload.
4. When App Store Connect has processed the build, add it to the version for review, or to a TestFlight group.

App Store screenshots are 1206 × 2622, as the iPhone 18 Pro simulator saves them (Cmd-S), with no alpha channel:
`magick shot.png -alpha off shot.png`.

The iPhone's icons, in `iosApp/iosApp/Assets.xcassets`, are Android's, drawn at 1024 px with no transparency (ADRs 0134
and 0167). After a change to `androidApp/src/main/res/drawable/ic_launcher_*.xml`, draw them again, on Linux with
ImageMagick:

```sh
docker/dev.sh gradle :ui:jvmChecksTest --tests "*LauncherIconTest" --rerun
for image in ui/build/screenshots/icon-*.png; do
  icon=$(basename "$image" .png); icon=${icon#icon-}
  magick "$image" -alpha off -strip "iosApp/iosApp/Assets.xcassets/$icon.appiconset/$icon.png"
done
```

Google Play's icon is uploaded in the Play Console, apart from the app: it stays the מ׳, though the app starts with the
ring on the phone.

## Branches

All work branches off `develop`, and pull requests target `develop`. `main` receives only releases.

## Data

The city list in the app is built from [GeoNames](https://www.geonames.org/) data under
[CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). See [`tools/placelist`](tools/placelist/README.md).

The daily learning in the zmanim app, but for the daf, goes by [Hebcal](https://www.hebcal.com/)'s schedules, through
[limudim-kotlin](https://github.com/jewnix/limudim-kotlin) under the BSD 2-Clause license.

## License

GNU General Public License v3.0. See [LICENSE](LICENSE). Contributions need a contributor license agreement;
see [CONTRIBUTING.md](CONTRIBUTING.md).
