# 0056. The iPhone app's signing, devices and versions are set in project.yml

- Status: Accepted, amended by [0102](0102-her-calendar-on-his-phone-read-only.md)
- Date: 2026-12-16
- Amends: [0055](0055-iphone-builds-on-a-mac.md)

## Context

ADR 0055 kept the signing team out of the repository and left the export-compliance answer to each build. The owner
uploaded the first iPhone build (0.1.1, build 1) on 16 December 2026 and had to fix four things by hand in Xcode, each
of which `xcodegen generate` would undo:

- XcodeGen writes its own Info.plist with version 1.0 and build 1, so `MARKETING_VERSION` and
  `CURRENT_PROJECT_VERSION` never reached the app, and the first archive said 1.0 (1).
- Automatic signing makes a development profile, which needs a registered iPhone. The owner has none.
- App Store Connect refused the upload. An app that runs on iPad must support all four orientations for iPad
  multitasking, and this app is portrait only.
- App Store Connect asked the export-compliance question for the build. The owner answered "None of the algorithms
  mentioned above".

The owner decided the same day to keep all four in the repository.

## Decision

- **Versions.** `project.yml`'s Info.plist properties set `CFBundleShortVersionString` to `$(MARKETING_VERSION)`
  and `CFBundleVersion` to `$(CURRENT_PROJECT_VERSION)`, so the settings ADR 0055 names are the ones that ship.
- **Team.** `DEVELOPMENT_TEAM` is the owner's team, `SDBT7D99PP`. A team ID is not a secret: every app the team
  signs carries it. A contributor on another team changes it, and the Release profile's name, to build for a phone.
- **Release signing.** The Release configuration, which Product › Archive uses, signs manually with the Apple
  Distribution certificate and the App Store Connect profile named `40seah App Store`, for device builds only. That
  kind of profile needs no registered device. Debug keeps automatic signing, and CI's simulator build signs nothing
  (`CODE_SIGNING_ALLOWED=NO`).
- **iPhone only.** `TARGETED_DEVICE_FAMILY` is `1`, and `SUPPORTS_MAC_DESIGNED_FOR_IPHONE_IPAD` and
  `SUPPORTS_XR_DESIGNED_FOR_IPHONE_IPAD` are `NO`. An iPad can still run the iPhone app.
- **Encryption.** `ITSAppUsesNonExemptEncryption` is `false`. On iPhone the only encryption is the export file's,
  done by iOS itself: CryptoKit's AES-GCM and CommonCrypto's PBKDF2 (`ExportCipher.ios.kt`, `CryptoKitAesGcm.swift`).
  This matches the owner's answer for build 1.
- **Privacy policy.** PRIVACY.md covers the iPhone app too. On iPhone there is no lookup by Google, and the database,
  with the entries and settings, is kept out of iCloud backup (`Driver.ios.kt`).

## Consequences

- `xcodegen generate` keeps the team, the signing, the devices and the versions, so nothing is picked again in Xcode.
- Each upload still raises `CURRENT_PROJECT_VERSION` by hand. README.md lists the one-time certificate, profile and
  App Store Connect steps.
- The Apple Distribution certificate and its profile expire after a year, the first on 16 December 2027. They are
  renewed on developer.apple.com, without a change here unless the profile's name changes.
- Supporting iPad means landscape layouts and iPad screenshots. That is left for later, with a new record.
- Whether the App Store offers the app on Apple silicon Macs and Vision Pro is set in App Store Connect, not here.
- A change that brings encryption iOS does not supply sets `ITSAppUsesNonExemptEncryption` again, with a new record.
