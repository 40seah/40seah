# 0065. Navigation on Navigation 3: one back stack in AppModel

- Status: Accepted, amended by [0069](0069-a-shailah-opens-on-the-entry-screen-like-every-entry.md) and
  [0070](0070-close-for-a-task-back-for-a-place.md), amended by
  [0099](0099-pages-slide-and-a-held-back-moves-the-page.md), amended by
  [0114](0114-the-model-is-one-part-for-each-job.md),
  amended by [0115](0115-an-apps-frame-in-a-module-of-its-own.md)
- Date: 2026-12-18
- Amends: [0062](0062-the-app-s-tabs-in-material-s-navigation-suite.md),
  [0063](0063-back-goes-to-today-from-the-other-tabs-and-works-on-iphone.md)

## Context

`Screens` in `App.kt` drew exactly one thing through a `when`, in a fixed order: the lock, the first run, the entry,
the shailah card, the shailah list, the bedikah week, a setting card, else the tab frame. Whatever it did not draw was
thrown away. Back from a card landed at the top of Settings, and nested cards (Minhag, Custom, a rule) lost their
scroll the same way. Back had been fixed case by case (ADR 0063), and every new page still depended on that shape.
Many explanation pages and sheets are coming, a glossary reached from several places among them.

Navigation 3 gives one back stack the app owns, saved state for each page, and Back with the iPhone's swipe in one
place. The owner approved this design on 18 December 2026, picking the approach below because it is the closest to
stock and has the fewest moving parts.

## Decision

- **One back stack, in the model.** `AppModel.pages` is a list of `Page` (`ui/.../Page.kt`): `Home(tab)`,
  `Setting(card)`, `Entry`, `Answer`, `ShailahList` and `BedikahWeek`. Today is its root, a picked tab sits over it,
  and pages stack in the order they open. `AppModel.tab` is the last `Home`. The stack lives in the model, not in
  composition (`rememberNavBackStack`), because the model makes navigation decisions itself (one open shailah opens
  its card, the list closes with its last shailah) and stays testable without drawing (ADR 0014). `open(card)` still
  goes back to a card already open rather than stacking it twice.
- **A draft and its page cannot disagree.** `DraftCountdown` pushes its page when its draft opens and removes it when
  the draft closes, whoever closes it: `save`, `cancel`, `deleteEditing`, a shailah answered, or a countdown saving on
  `leaveApp`. A tab or a day picked while a draft's page is still sliding in cancels the draft with its page, so a
  draft is never left without one.
- **One `NavDisplay`, inside the frame (approach B).** `App` draws the stack with Navigation 3's `NavDisplay` inside
  `TabFrame`. Two stacks, one for the tabs and one over the frame, were considered and dropped: two lists, two
  displays and Back handed between them. So was a scene class of our own that draws the frame around tab pages: more
  parts, less stock.
- **The frame hides its tabs (amends ADR 0062).** `TabFrame` gains `showTabs`, which drives Material's
  `NavigationSuiteScaffoldState` (`show()` and `hide()`). Its tabs show exactly when the top page is a `Home`. Only tab
  pages take the frame's padded modifier; full-window pages draw edge to edge with their own padding, as before. Wide
  windows look as before: a full-window page covers the rail.
- **Back has one path.** `NavDisplay`'s `onBack` is `AppModel.back()`, which closes the top page by the same function
  its own button calls (`cancel`, `closeShailahList`, `closeBedikahWeek`, `closeCard`), and on another tab goes to
  Today. With only Today on the stack, Back is the phone's. `PageHeader` no longer listens to Back, and `OnBack` is
  removed from `:design`, which no longer depends on navigationevent. Material's `ModalBottomSheet` (the day card, the
  list's confirmation) still answers Back itself, since it is composed inside a page.
- **Outside the stack.** The lock screen is still drawn instead of everything else, and Back behind it is the phone's.
  The pages are wrapped in `rememberSaveableStateHolder()`, so lock and unlock return to the same page with its
  scroll; the lock is never drawn over the pages, which would leave them in the accessibility tree. The first run
  stays an app state: its steps (`AppModel.setupSteps`, the steps up to the one showing) are drawn by a small
  `NavDisplay` of their own, whose Back is `stepBack`.
- **Transitions.** Tab pages switch at once, as tabs do on both phones: their entries carry `NavDisplay`'s
  `transitionSpec`, `popTransitionSpec` and `predictivePopTransitionSpec` metadata with no animation. Every other page,
  the sheet-like ones too, comes and goes with `NavDisplay`'s stock transitions, as the owner decided on 18 December
  2026. These are the library's, like Material's own sheets, so they do not go through `motion` (ADR 0036, 0037).
  When the phone asks for less motion, every page comes and goes at once (`motionOf` in `App.kt`) and the bar or rail
  snaps instead of sliding, as `motion` does for the app's own motion.
  While a page slides away, the entry screen and the shailah card keep drawing their last draft.
- **A held Back pauses the countdown.** Android's predictive back and the iPhone's swipe can be held. A countdown
  saving meanwhile would remove the page and the gesture's end would pop the one under it. `CountdownArea` pauses the
  countdown once navigationevent's `transitionState` shows a gesture in progress, as any other touch does, so Back
  then cancels and nothing is saved. Android tells the app a gesture has started only to an app that opts into
  predictive back, so the manifest sets `android:enableOnBackInvokedCallback`. Without it, on the emulator, a Back
  held over a counting entry let it save and then left the app.
- **Saved state.** What a page keeps with `rememberSaveable`, scroll included, survives a page above it, the lock and
  the activity being recreated (a language or dark-mode change). State kept with plain `remember` does not.
- **Not restored after the process ends.** The app reopens on Today, as before; drafts, the day card and another city
  on Zmanim are not restored either. To add it later: `@Serializable` page keys, and the stack saved with the
  activity's state.
- **The library.** `org.jetbrains.androidx.navigation3:navigation3-ui` 1.2.0, the release for Compose Multiplatform
  1.13, in `libs.versions.toml` and `ui`'s dependencies. It brings Google's multiplatform `navigation3-runtime` 1.2.0
  and the navigationevent version already declared. All are Apache-2.0.
- **Tests.** `AppModelTest`: `pickingATabPutsItOverTodayAndTodayAlone`, `pagesStackInTheOrderTheyOpen`,
  `aDraftsPageIsOnTheStackExactlyWhileItsDraftIsOpen`, `movingTheShailahCardKeepsOneCardOnTheStack`,
  `answeringTheLastOpenShailahFromTheListClosesTheCardAndTheList`, `backClosesTheTopPageAsItsButtonDoes` and
  `holdingBackPausesTheCountdownSoBackSavesNothing`. `SavedPagesTest`, on the drawn app (`drawingApp`):
  `settingsIsWhereItWasLeftAfterACardOverIt`, `aCardUnderAnotherKeepsItsScroll`,
  `pagesComeBackFromSavedStateWithTheirScroll` and `theLockKeepsEachPagesState`. `TabFrameTest`:
  `aFrameWithItsTabsHiddenGivesThePageTheWholeWindow`. `SettingsModelJvmTest`:
  `firstRunStepsAreTheStepsUpToTheOneShowing`. `PageMotionTest`:
  `onlyTabsSwitchAtOnceUnlessThePhoneAsksForLessMotion`. Every `pressBack` test of ADR 0063 keeps its meaning.

## Consequences

- Back from a card, or from a card over another, shows the page under it where it was left. Back, Android's
  predictive back, the iPhone's edge swipe and Escape on the desktop all go through `NavDisplay`.
- The bar or rail hides and returns with Material's animation rather than sliding with its page, and Android's
  predictive back shows the tab page without its bar until Back completes.
- A new page is a `Page` case, opened by pushing it and drawn in `App`'s `PageContent`; it gets Back, saved state
  and transitions with nothing more. A page's state that should survive a page above it is kept with
  `rememberSaveable`.
- `PastPeriodsCard`'s periods and the discreet text field in `NotificationCards` are kept with `remember`; nothing
  opens over them, and the lock already dropped them.
- The iPhone is compiled in CI; the swipe is to be checked on a phone when the app is next built on a Mac. A list and
  its detail side by side on a wide window is a later decision with its own record.
