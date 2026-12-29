# 0040. The iPhone's platform: shared Kotlin, CryptoKit through Swift, and backup off by default

- Status: Accepted, amended by [0093](0093-reminders-keep-coming-when-the-app-is-not-opened.md), amended by [0102](0102-her-calendar-on-his-phone-read-only.md),
  amended by [0110](0110-location-and-phone-services-in-the-shared-modules.md),
  amended by [0146](0146-setting-and-showing-notifications-is-in-the-shell-module.md)
- Date: 2026-12-14

## Context

The iPhone app showed the shared screens with nothing from the phone behind them: no location, notifications, app
lock, export or language choice. The main developer works on Linux, the owner has a Mac but no iPhone, and testers
use TestFlight. Since Kotlin 2.1, Kotlin/Native compiles and type-checks iOS code against Apple's frameworks on Linux
(`-Pkotlin.native.enableKlibsCrossCompilation=true`), but only a Mac links the app or runs Swift.

## Decision

- **The `Platform` interface is filled in Kotlin**, in `ui/src/iosMain` (`IosPlatform`, `IosReminders`,
  `MainViewController.kt`), so almost all of it is type-checked on Linux and shares code with Android:
  `LocationFixes` (fixes to places), `scheduledReminders` (the schedule in words), `checkOffReminder` (a reminder's
  Done), `appLanguageOf`, `ExportFile.MAX_BYTES` and `passphraseText` (the text both phones derive the key from),
  and the `Platform.onReturn` and `onLeave` hooks, where each phone refreshes its location and reminders. The Swift
  shell stays thin.
- **AES-GCM comes from CryptoKit**, which only Swift can call: `CryptoKitAesGcm.swift` implements `AesGcm` and the
  app hands it in through `startApp`. PBKDF2 and HMAC (CommonCrypto), random bytes and partner sharing's P-256 key
  agreement (Security, ADR 0051) are called from Kotlin, so the shared key-derivation vectors (`KeyDerivationTest`)
  run on the iPhone simulator too. `AesGcm` keeps its own name in Swift through `@ObjCName`, so the `Shared`
  framework need not export all of `:data`.
  ADR 0016's format and parameters are unchanged.
- **Notifications are scheduled ahead.** iOS shows local notifications while the app is closed but never wakes it
  for one, so the whole schedule is set each time the app leaves the screen, and after a Done. iOS keeps at most
  64, the soonest first. On a locked phone iOS shows the app's name and "Reminder" when previews are hidden, which is
  iOS's default; a user who sets previews to Always sees the text, which the app cannot prevent.
- **Done needs the phone unlocked**, as on Android, where the button is only on the private version.
- **Language** is kept per app in `AppleLanguages`, the same value the app's page in Settings writes; choosing one
  in the app draws the screens again.
- **App lock** uses Face ID, Touch ID or the passcode, and covers the app while it is in the app switcher.
- **Backup is off by default.** iOS includes an app's files in iCloud Backup unless they are marked, so the
  database folder is excluded until the Backup card is built for iPhone. The owner decided on 14 December 2026 that
  iPhone backup will use iCloud's standard encryption, where Apple holds the keys unless the user turns on Advanced
  Data Protection; Android keeps backing up only when the backup is end-to-end encrypted.
- **Privacy manifest**: no tracking and no data collected; the API reasons are Compose Multiplatform's (file
  timestamps, boot time, as JetBrains lists them) and the app's own UserDefaults.

## Consequences

The iPhone app has everything Android has except backup and the opt-in Apple place lookup, which come next.
A schedule set ahead lasts the eight days `Reminders.schedule` covers: after that, reminders stop until the app is
opened again, where Android rolls its schedule daily. Background app refresh could roll it on iOS too.
Swift and the app's linking are checked only on a Mac: the macOS CI job or the owner's.
