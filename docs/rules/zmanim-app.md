# The zmanim app's own rules

Source: ADRs 0126, 0127, 0132, 0133 and 0135, PRIVACY.md "Zmanim & Jewish Calendar". `SharedModulesTest`,
`PermissionsTest`, `LuachPaletteTest` and `ZmanNamesTest` check part of this.

Zmanim & Jewish Calendar, "Zmanim" under its icon, shows the zmanim of a day and the Hebrew calendar. Its user is "he" in
code comments, documents and texts.

## What it is built from

- Its own modules, `luach-ui` and `zmanimApp`, are built on the shared modules alone. They never depend on `engine`,
  `data` or `ui`, and hold nothing of 40seah's: not its subject, its words, its colors or its icon.
- What it needs of 40seah's code is first moved to a shared module, never copied, and 40seah stays as it was.
- Its model is `LuachModel`, and `LuachSetting` lists what it keeps on the phone.

## `zmanim` works out everything it shows

- What today is (`CalendarDay`, `Observances.kt`), what the sun does that day (`HalachicClock.sunDay`), each time by its
  shita and the minute it is told to are all worked out in `zmanim`. A screen puts the answers in order and gives them
  words.
- Whose shitos he goes by is `ShitosKeeper`'s to say (ADR 0135). Every list of times takes its `clock` and `shitos`.
- No time is made up. A time the day does not have says why, and where the sun does not set or rise the page sends him
  to a rav (ADRs 0127 and 0132).
- The app tells and does not rule: Help gives its sources, and a shita the library warns of is shown with that warning
  (ADR 0135).

## Words and look

- A zman's English name is this app's own, "Sof zman Krias Shema", written once in `ENGLISH_ZMAN_NAMES`
  (`LuachTexts.kt`), with its words for how each is found. Every screen asks `zmanName`, and `zmanText` for how one is
  found (ADR 0132).
- Its colors are `luachPalette`, never 40seah's. A new one has to pass `LuachPaletteTest`.
- Nothing has to be discreet. Its label, its icon and what shows on a locked phone may say what it is for.

## Privacy

- It cannot send anything. It has no `INTERNET` permission, and the manifest takes it out even if a library asks for it.
  Nothing that needs a network goes in.
- It asks for approximate location and nothing else. Another permission needs the owner's word first.
- It is neither backed up nor copied to a new phone.
- PRIVACY.md has its whole policy in a section of its own, which changes with what the app does.
