# 0063. Back goes to Today from the other tabs, and works on iPhone

- Status: Accepted; `PageHeader` listening to Back, the tab frame's `OnBack` and `OnBack` itself superseded by
  [0065](0065-navigation-on-navigation-3-one-back-stack-in-appmodel.md); amended by
  [0069](0069-a-shailah-opens-on-the-entry-screen-like-every-entry.md)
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

- **The page on top answers Back.** `PageHeader` (`design/.../parts/CardParts.kt`), which draws every page's own
  Back or Close (setting cards, first-run steps, the entry screen, the shailah card and list, the bedikah week), now
  also listens to the phone's Back through `OnBack` and does the same thing. Back and the on-screen arrow cannot
  differ, and a new page gets Back by having a header. Material's `ModalBottomSheet`, which the day card uses,
  answers Back itself.
- **Back on another tab goes to Today.** The tab frame in `App` calls `OnBack` while the tab is not Today. Only on
  Today, with nothing open, is Back left to the phone, which closes the app on Android.
- **Nothing behind the lock.** The lock screen has no header, so while it is up Back is the phone's. Before, the
  model's Back acted on the screens behind the lock, and could cancel an entry no one could see.
- **Another city on Zmanim is no longer a Back step.** Since the first screens, Back on Zmanim first went back to the
  home city; no record said why. The city is shown on the same screen and switched by its own toggle, like the day
  on show, and Android's guidance is that Back moves between screens rather than undoing a change within one. The
  owner decided on 18 December 2026 to drop it: Back on Zmanim goes to Today, and the city stays until its toggle is
  switched off.
- **The model keeps no Back list.** `AppModel.hasOverlay` and `back()`, which repeated in their own order the layers
  `Screens` draws, are gone; the first run's Back is `AppModel.stepBack`. `closeDay()` clears the day itself, and
  `backToToday()` is gone.
- **One handler, in shared code.** `OnBack` wraps `NavigationBackHandler`, so Android's Back, the iPhone's back swipe
  and Escape in the desktop window take the same path. `MainActivity` no longer has its own. This changes ADR 0025's
  "the back button through `BackHandler`": Compose Multiplatform deprecates its shared `BackHandler` for
  `NavigationBackHandler`, the built-in used now.
- **The library is declared.** `org.jetbrains.androidx.navigationevent:navigationevent-compose` 1.1.0, the version
  Compose Multiplatform 1.13 resolves, is in `libs.versions.toml`, in `design`'s dependencies and in `ui`'s tests. It
  is Apache-2.0.
- **Tests press Back on the drawn app.** `pressBack` (`TestSupport.jvm.kt`) draws `App` and sends a Back through the
  library, and tells whether the app left it to the phone. In `AppModelTest`:
  `backOnAnotherTabGoesToTodayAndOnlyTodayLeavesBackToThePhone`, `backOnTheCalendarClosesTheDayBeforeGoingToToday`,
  `backOnZmanimGoesToTodayAndKeepsAnotherCity`, `backCancelsAnOpenEntryLikeItsCloseButton`, and
  `aDayShownFromTodayOpensItsCardAndBackReturnsToToday`. In `LockAndExportTest`: `backBehindTheLockIsLeftToThePhone`.
  In `SettingsModelJvmTest`, `cardsOpenAndBackClosesThemInOrder` runs on the Settings tab, and
  `backFromLanguageReturnsToWelcome` presses Back. `pickingATabYourselfLeavesBackToThePhone` is gone.

## Consequences

- On Android, Back from Calendar, Zmanim or Settings shows Today; a second Back closes the app. Checked on the
  emulator: each tab's Back showed Today, Today's Back left the app, a day card and a setting card each closed
  before the tab went to Today, and another city on Zmanim stayed.
- On iPhone, the swipe from the left edge does the same, by Compose Multiplatform's default
  (`enableBackGesture`). It is not yet checked on a phone; it is to be checked when the iPhone app is next built on
  a Mac, with whether a swipe from the edge on the day card or a shailah card from the list still moves to the next
  one rather than closing it. On Today it does nothing, as iOS apps do not close themselves.
- In the desktop window, Escape now cancels an open entry, closes a card or goes to Today.
- A page added later gets Back from its `PageHeader`, and a sheet from Material's; anything else that opens over the
  tabs calls `OnBack` itself.
