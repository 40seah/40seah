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

- **Back on another tab goes to Today.** `AppModel.back()` closes what is open first, then a day card open on the
  Calendar tab (`closeDay()`), then selects Today. Only on Today, with nothing open, is Back left to the phone,
  which closes the app on Android.
- **`canGoBack`** (formerly `hasOverlay`) is true whenever Back has something to do in the app, now including any
  tab but Today. The first run's back arrow still reads it.
- **One handler, in shared code.** `App` calls `NavigationBackHandler` with `canGoBack` and `back()`, so Android's
  Back and the iPhone's back swipe take the same path. `MainActivity` no longer has its own.
- **The library is declared.** `org.jetbrains.androidx.navigationevent:navigationevent-compose` 1.1.0, the version
  Compose Multiplatform 1.13 resolves, is in `libs.versions.toml` and `ui`'s dependencies, since the app now calls it
  directly. It is Apache-2.0.
- **Tests.** `backOnAnotherTabGoesToTodayAndOnlyTodayLeavesBackToThePhone` and
  `backClosesADayOpenOnTheCalendarThenGoesToToday` in `AppModelTest` replace `pickingATabYourselfLeavesBackToThePhone`.

## Consequences

- On Android, Back from Calendar, Zmanim or Settings shows Today; a second Back closes the app. Checked on the
  emulator: each tab's Back showed Today, Today's Back left the app, and a day card and a setting card each closed
  before the tab went to Today.
- On iPhone, the swipe from the left edge does the same, by Compose Multiplatform's default
  (`enableBackGesture`). It is not yet checked on a phone; it is to be checked when the iPhone app is next built on
  a Mac. On Today it does nothing, as iOS apps do not close themselves.
- A sheet or screen added later, such as the glossary's, goes into `canGoBack` and `back()`, and Back closes it on
  both platforms.
