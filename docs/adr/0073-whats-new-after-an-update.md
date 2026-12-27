# 0073. What's new shows once after an update, from changelogs in three languages

- Status: Accepted, amended by [0090](0090-a-release-whose-micro-number-is-not-0-is-a-beta.md),
  amended by [0115](0115-an-apps-frame-in-a-module-of-its-own.md)
- Date: 2026-12-20
- Amends: [0054](0054-releases-squashed-from-develop.md)

## Context

A release's notes were only on GitHub, in English, as the version's section of `CHANGELOG.md` (ADR 0054). Someone who
updated the app had no way to learn what changed without leaving it. The owner asked on 20 December 2026 for a card
that shows the changelog when the app is opened after an update, with a link to the changelog on GitHub at its foot,
and chose the same day to write the notes in English, Hebrew and Yiddish.

## Decision

- **Three changelogs.** `CHANGELOG.md` stays the English source and the GitHub release notes. `CHANGELOG.he.md` and
  `CHANGELOG.yi.md` beside it hold the same `## <versionName>` sections in Hebrew and Yiddish. A release adds its
  section to all three (CONTRIBUTING.md, step 5). `VersionsTest` checks that every file has `CHANGELOG.md`'s
  sections item for item, a section for `androidApp`'s `versionName`, and no Markdown in an item; `StringsTest` holds
  them to ADR 0066's words.
- **Bundled, never copied by hand.** `ui/build.gradle.kts` adds the three files to the module's
  `aliasLanguageResources` copy, the generated folder Compose's resources are read from, under `files/`. Raw files
  take no language qualifier, so each language keeps its own file name. The app reads them with `Res.readBytes`.
  CI runs the JVM tests and the Android build when a changelog changes.
- **Once, after an update.** `AppModel.whatsNew` gives the update to show while the stored version, the device-scope
  key `whats-new-seen`, differs from the running one (`Platform.release`, the version without CI's `+` suffix), once
  the first run is done and the app is unlocked. Finishing the first run stores the running version, so a new phone
  never sees it. Closing the card stores it too (`sawWhatsNew`). `WhatsNewModelTest` checks each case, on Today too.
  The key stays on the phone and is never logged or synced, as every key that is not shared (ADR 0012).
- **The card.** `WhatsNewSheet` in `ui/.../today/` is a `BottomSheet` with a title, drawn over Today. It lists the
  `- ` items of every release since the stored version, newest first (`WhatsNew.notes`), each version under its own
  heading when there are several; only the running one when the stored version is not in the file or there is none.
  It reads only the language's file, which `VersionsTest` keeps complete. With nothing to show it closes at once,
  which stores the version. Its foot, "All changes on GitHub", opens the language's changelog in
  the browser through `linkOpener`, the helper the About card's links now share. Settings, About has a What's new row
  that opens the card for the running version, where the phone has one.

## Consequences

The first time Today opens after an update, the card shows what changed in the app's language. Phones updating from
0.1.2 have no stored version, so they see the running version's notes once. Nothing is sent: the link opens the
browser only when tapped, as About's links do. Each release now needs its notes in Hebrew and Yiddish, and the
Yiddish needs a native speaker's review. Items are one line each and plain text: the card shows no Markdown.
