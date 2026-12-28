# 0132. The zmanim app, a second app from the shared modules

- Status: Accepted
- Date: 2026-12-28
- Amends: [0039](0039-shared-modules-for-a-zmanim-app.md), [0062](0062-the-app-s-tabs-in-material-s-navigation-suite.md),
  [0099](0099-pages-slide-and-a-held-back-moves-the-page.md), [0110](0110-location-and-phone-services-in-the-shared-modules.md),
  [0115](0115-an-apps-frame-in-a-module-of-its-own.md), [0121](0121-kosherkotlin-first.md),
  [0127](0127-what-today-is-and-the-days-of-the-far-north.md)

## Context

The shared modules (ADRs 0039, 0107, 0110, 0112 and 0115) were taken out of 40seah so that a zmanim app could be built
on them. The owner decided on 27 December 2026 what that app is: free, for everyone who davens by zmanim, with nothing
of 40seah's subject in it. This is its first version: the zmanim of a day, the calendar, saved places and Settings.

## Decision

- **The name.** Zmanim & Jewish Calendar, "Zmanim" under its icon, `app.fortyseah.zmanim` on Android. By the owner's
  decision the name says what the app is in the words people search for.
- **Two modules.** `:luach-ui` holds its screens and `:zmanimApp` is its Android shell, as `:ui` and `:androidApp` are
  40seah's. Neither depends on `:engine`, `:data` or `:ui`, and `SharedModulesTest` keeps 40seah's words out of both.
- **It cannot send anything.** It asks for approximate location and no other permission, not even the internet
  (`PermissionsTest`). It is left out of Android's backup.
- **What both apps need is written once.** 40seah's theme, its page motion and its check for travel became `AppTheme`,
  `PageStack` (`:shell`) and `CheckTravel` (`:zmanim-ui`), which both apps draw with. What the two Android builds share
  (signing of debug builds, R8, the baseline profile, lint, the license check) is in the root `build.gradle.kts`.
- **A look of its own.** `luachPalette` gives the shared pieces blue and gold in place of 40seah's colors, and the owner
  chose the icon, a clock with Hebrew letters. Its texts call the user "he".
- **The zmanim have the names luchos give them,** such as "Sof zman Krias Shema" and "Tzeis hakochavim". KosherKotlin
  names a function by its shita and not a zman by its name, so the English ones are written once in
  `ENGLISH_ZMAN_NAMES`, and every screen gets them through `LocalZmanNames`. Hebrew and Yiddish use the shared texts.
- **A new phone starts with a printed luach's times:** nightfall at 8.5 degrees, candle lighting 18 minutes before
  sunset, and the Gra's times (`STARTING_RULES`, `STARTING_SHITOS`). 40seah's own starting times stay as they are.
- **Far north and south it goes by what the sun does** (ADR 0127). A time the day does not have says so in words, and
  the page sends him to a rav. 40seah's page is as it was.
- **Zmanim that passed are folded** under one row on today's page, and the next one says how long is left.
- **Saved places.** He can keep cities and go from one to another. The place itself is kept as 40seah keeps it, by
  `LocationKeeper`.

## Consequences

- Nothing changes in 40seah: its screens are drawn from the same pieces with the same colors, words and times.
- The Siddur tab says "Coming soon". The Today page, alerts, widgets, the compass and the iPhone app come later, and so
  does choosing whose shitos to go by.
- The app is not released yet: CI builds it, and no store has it.
