# 0063. Back goes to Today from the other tabs, and works on iPhone

- Status: Accepted
- Date: 2026-12-18
- Amends: [0025](0025-built-ins-first.md)

## Context

A tester reported that swiping back left the app instead of going to the previous screen. On the emulator, Back
on the Calendar, Zmanim or Settings tab, with nothing open, closed the app. Back already closed what was open over
the tabs, one at a time: an entry, the shailah card, a setting card, another city on Zmanim, a first-run step, and
the calendar opened from a Today line. Nothing caught it on a tab the user had picked herself; a test,
`pickingATabYourselfLeavesBackToThePhone`, held that, though no record decided it.

Android's guidance for a bottom bar is that Back returns to the start destination before it leaves the app. The
handler was also Android's `BackHandler` in `MainActivity`, so on iPhone nothing listened to the back swipe at all.
Compose Multiplatform's own shared `BackHandler` is deprecated for the navigation event library's
`NavigationBackHandler`, which it already brings in for its sheets and dialogs.

The owner asked on 18 December 2026 that Back be fixed on its own, before the glossary of terms, whose sheet will
rely on it.

## Decision

- **Back on another tab goes to Today.** Back closes the top thing open, one at a time, then a day card open on the
  Calendar tab, then selects Today. Only on Today, with nothing open, is Back left to the phone, which closes the app
  on Android.
- **Another city on Zmanim is no longer a Back step.** Since the first screens, Back on Zmanim first went back to the
  home city; no record said why. The city is shown on the same screen and switched by its own toggle, like the day
  on show, and Android's guidance is that Back moves between screens rather than undoing a change within one. Left
  behind on other tabs it also made Back seem to do nothing, and kept Back on Today from leaving the app. The owner
  decided on 18 December 2026 to drop it: Back on Zmanim goes to Today, and the city stays until its toggle is
  switched off. The day on show already worked this way.
- **Nothing behind the lock.** While the lock screen is up, Back is the phone's. Before, it acted on the screens
  behind the lock, and could cancel an entry no one could see.
- **One list.** `AppModel.backStep()` returns what Back does now, or null. `canGoBack` (formerly `hasOverlay`) is
  `backStep() != null`, and `back()` runs it, so the two cannot drift apart. The first run's back arrow reads
  `canGoBack`. `closeDay()` now clears the day itself, and `backToToday()` is gone.
- **One handler, in shared code.** `App` calls `NavigationBackHandler` with `canGoBack` and `back()`, so Android's
  Back, the iPhone's back swipe and Escape in the desktop window take the same path. `MainActivity` no longer has its
  own. This changes ADR 0025's "the back button through `BackHandler`": Compose Multiplatform deprecates its shared
  `BackHandler` for `NavigationBackHandler`, the built-in used now.
- **The library is declared.** `org.jetbrains.androidx.navigationevent:navigationevent-compose` 1.1.0, the version
  Compose Multiplatform 1.13 resolves, is in `libs.versions.toml` and `ui`'s dependencies, since the app now calls it
  directly. It is Apache-2.0.
- **Tests.** In `AppModelTest`: `backOnAnotherTabGoesToTodayAndOnlyTodayLeavesBackToThePhone`,
  `backOnTheCalendarClosesTheDayBeforeGoingToToday`, `backOnZmanimGoesToTodayAndKeepsAnotherCity`, and
  `theAppHandsThePhonesBackToTheModel`, which sends a Back through the navigation event library to a drawn `App`. In
  `LockAndExportTest`: `backBehindTheLockIsLeftToThePhone`. They replace `pickingATabYourselfLeavesBackToThePhone`.
  `SettingsModelJvmTest.cardsOpenAndBackClosesThemInOrder` now runs on the Settings tab: the cards close first.

## Consequences

- On Android, Back from Calendar, Zmanim or Settings shows Today; a second Back closes the app. Checked on the
  emulator: each tab's Back showed Today, Today's Back left the app, and a day card and a setting card each closed
  before the tab went to Today.
- On iPhone, the swipe from the left edge does the same, by Compose Multiplatform's default
  (`enableBackGesture`). It is not yet checked on a phone; it is to be checked when the iPhone app is next built on
  a Mac. On Today it does nothing, as iOS apps do not close themselves.
- In the desktop window, Escape now cancels an open entry, closes a card or goes to Today.
- A sheet or screen added later, such as the glossary's, is one more line in `backStep()`, and Back closes it on
  every platform.
