# 0110. Location and what an app asks of the phone are shared

- Status: Accepted, amended by [0112](0112-the-month-calendar-in-a-module-of-its-own.md),
  [0132](0132-the-zmanim-app.md),
  [0146](0146-setting-and-showing-notifications-is-in-the-shell-module.md) and
  [0163](0163-an-onah-after-a-trip-is-a-setting.md)
- Date: 2026-12-26
- Amends: [0039](0039-shared-modules-for-a-zmanim-app.md),
  [0040](0040-iphone-platform.md),
  [0091](0091-one-location-and-every-entry-confirmed.md),
  [0106](0106-one-location-page-for-every-screen.md),
  [0107](0107-places-and-storage-in-modules-of-their-own.md)

## Context

The location page is shared (ADR 0106), but what is behind it was in 40seah's `AppModel`: finding her place, keeping it,
asking about it when the phone's clock moves, and searching. A zmanim app needs the same. What the app asks of the phone
was one interface, `Platform`, with one large class on each phone, so another app could use none of it without all of it.

The owner decided on 26 December 2026 that this is the second step after ADR 0107, with nothing changed on screen or in
what is stored.

## Decision

- **`LocationKeeper`** in `:zmanim-ui`, beside the location page, is the whole of ADR 0091's one location: `Location`
  as kept, `foundPlace`, `chooseDefaultPlace`, the travel question and its window, and the search.
  An app makes one and hands it to the page.
- **What an app adds is `LocationRules`:** when she may be asked and told, whether a move calls for a caution, and what
  to do when her place was learned late. 40seah's are in `AppModel`; the caution, that the seven days end sooner, comes
  from the engine's snapshot. The travel window draws whatever caution its app passes.
- **Its settings are `PlaceSetting`,** with the keys they had. `PhoneSettings.kt` keeps only 40seah's own, and
  `PhoneSettingsTest` reads both lists.
- **`Platform` is made of small parts.** The ones any app needs are in the shared modules, each with its Android and
  iPhone class: `PhoneLocator` in `:zmanim-ui`, `PhoneDisplay` and `PhoneLanguage` in `:design`. Reminders, backup,
  files, the scanner and the lock stay in `:ui`, in `Platform.kt`, until a second app needs them. Android's permission
  prompt, which location and notifications share, is `PermissionPrompt` in `:design`. What finding her takes on both
  phones is written once, in `FindingLocator`.
- **A screen takes the part it uses,** not all of `Platform`. `AndroidPlatform` and `IosPlatform` put the parts
  together by delegation and hold only what is 40seah's.

## Consequences

- Nothing changes for users. The settings' keys, the texts and what the phone is asked for are as they were.
- One thing is put right on a phone that shows another's calendar: a place found there is compared with this phone's own
  place, not with the city of that calendar, so "Still in ..." is kept or forgotten by where the phone itself was.
- The zmanim app gets location by making a `LocationKeeper` with its own rules, and its phone classes by naming the
  parts it wants.
- Android's lint, which ran on `:androidApp` alone, now reads the shared modules' Android code too.
- `LocationKeeperTest` holds the keeper by rules that are not 40seah's; `LocationTest` still holds it inside the app.
- The month calendar is still 40seah's. It is to be shared in a later change.
