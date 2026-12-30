# 0055. The iPhone app builds and uploads from a Mac, outside Docker

- Status: Accepted, amended by [0056](0056-iphone-signing-devices-and-versions-in-project-yml.md)
  and [0134](0134-the-app-icon-is-forty-in-hebrew.md) (the icon)
  and [0167](0167-a-plain-icon-on-the-phone-and-a-choice-of-seven.md) (the icons she can pick)
- Date: 2026-12-16
- Amends: [0052](0052-docker-development-environment.md)

## Context

ADR 0052 runs Gradle and the app only in Docker, on Linux. The iPhone app needs Xcode, which runs only on macOS, and
its build runs Gradle to compile the shared Kotlin framework. CI builds it on a macOS runner without signing. The owner
decided on 16 December 2026 to send the iPhone app to TestFlight with a paid Apple developer account, from a Mac.
App Store Connect rejects an upload without an app icon, and `iosApp` had none.

## Decision

- **The iPhone app is the one exception to ADR 0052.** On a Mac, Xcode runs Gradle on the host through the build
  phase in `iosApp/project.yml` (`./gradlew :ui:embedAndSignAppleFrameworkForXcode`), which needs JDK 21 there.
  Everything else still runs only through `docker/dev.sh`.
- **Uploads are manual, from Xcode.** Product › Archive, then Distribute App › App Store Connect › Upload, with
  automatic signing. README.md lists the steps. CI does not sign or upload the iPhone app.
- **Versions.** `MARKETING_VERSION` in `iosApp/project.yml` equals Android's `versionName`;
  `CURRENT_PROJECT_VERSION` rises with every upload.
- **The icon** is Android's placeholder ring, drawn at 1024 px with no transparency, in
  `iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/AppIcon.png` and set by `ASSETCATALOG_COMPILER_APPICON_NAME`.
  Like Android's, it says nothing about what the app is for. README.md shows the command that draws it.

## Consequences

- The signing team is chosen in Xcode and is not in the repository, so `xcodegen generate` clears it and it is
  picked again after each run.
- The export-compliance answer is given in App Store Connect for each build until `ITSAppUsesNonExemptEncryption`
  is set in `project.yml`, which is the owner's call. The app's only encryption is CryptoKit's AES-GCM, which iOS
  provides, for the export file.
