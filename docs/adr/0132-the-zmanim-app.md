# 0132. The zmanim app, a second app from the shared modules

- Status: Accepted, amended by [0135](0135-whose-shitos-he-goes-by.md),
  [0138](0138-one-frame-for-both-apps-zmanim-tab.md), [0139](0139-the-zmanim-apps-today.md),
  [0148](0148-alerts-before-a-zman.md),
  [0153](0153-each-app-is-released-when-its-version-is-new.md), [0160](0160-home-screen-widgets.md),
  [0173](0173-the-zmanim-app-has-no-siddur-tab-until-there-is-a-siddur.md)
- Date: 2026-12-28
- Amends: [0014](0014-screens-theme-and-languages.md), [0039](0039-shared-modules-for-a-zmanim-app.md),
  [0062](0062-the-app-s-tabs-in-material-s-navigation-suite.md),
  [0099](0099-pages-slide-and-a-held-back-moves-the-page.md),
  [0110](0110-location-and-phone-services-in-the-shared-modules.md),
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
- **It cannot send anything.** It asks for approximate location and no other permission, and the internet one is taken
  out even if a library asks for it. Android neither backs it up nor copies its files to a new phone
  (`PermissionsTest`).
- **What both apps need is written once.** 40seah's theme, its page motion, its one Android activity and what its model
  knows of being on screen became `AppTheme`, `PageStack`, `AppActivity` and `AppState` (`:shell`), and its check for
  travel `CheckTravel` (`:zmanim-ui`). Both apps are built on them. What the two Android builds share
  (signing of debug builds, R8, the baseline profile, lint, the license check) is in the root `build.gradle.kts`.
- **A look of its own.** `luachPalette` gives the shared pieces blue in place of 40seah's colors, and the owner
  chose the icon, a clock with Hebrew letters. Its texts call the user "he".
- **The zmanim have the names luchos give them,** such as "Sof zman Krias Shema" and "Tzeis hakochavim". The library's
  `ZmanType` names them in plain English, which 40seah shows; for this app the owner chose the names people know from a
  luach. They are written once in `ENGLISH_ZMAN_NAMES`, and every screen gets them, with "shkiah" and "chatzos" in the
  line under a time, through `LocalZmanNames`. Hebrew and Yiddish use the shared texts, but for degrees, which this app
  gives alone in every language: "8.5°".
- **A new phone starts with KosherKotlin's own tzeis,** 8.5 degrees, with the usual candle lighting, 18 minutes before
  sunset, and with the Gra's times where he has one (`LUACH_RULES`, `LUACH_SHITOS`). 40seah's own starting times stay as
  they are.
- **Far north and south it goes by what the sun does** (ADR 0127), by `HalachicClock.luachBySun`. A time the day does not
  have says so in words, the times of Erev Pesach among them, and the page sends him to a rav. Where the sun does not
  set, a weekday has no shkiah or tzeis, and only candle lighting and Havdalah have the times ADR 0127 gives that day;
  in a day that is dark throughout, only chatzos and chatzos halaylah have a time (`SunDay.gives`). Kiddush Levana is on
  the date `kiddushLevanaIn` has it. 40seah's page is as it was.
- **A time that falls after 12 AM names its date,** so that nobody takes it for the night before.
- **One time is always next.** After 12 AM today's page still has what is left of the night before, and once its own
  times are over it has tomorrow's first (`rowsNow`).
- **Zmanim that passed are folded** under one row on today's page, and the next one says how long is left.
- **Saved places.** He can keep cities and go from one to another. The place itself is kept as 40seah keeps it, by
  `LocationKeeper`, but for one thing: a city he picked stays when the phone finds him elsewhere, until he picks "Use
  current location" (`keepsPicked`).

## Consequences

- Nothing changes in 40seah: its screens are drawn from the same pieces with the same colors, words and times.
- The Siddur tab says "Coming soon". The Today page, alerts, widgets, the compass and the iPhone app come later, and so
  does choosing whose shitos to go by.
- The app is not released yet: CI builds it, and no store has it.
