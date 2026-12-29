# 0062. The app's tabs in Material's navigation suite

- Status: Accepted, amended by [0065](0065-navigation-on-navigation-3-one-back-stack-in-appmodel.md),
  amended by [0132](0132-the-zmanim-app.md),
  amended by [0141](0141-a-tab-tapped-again-goes-back-to-today.md)
- Date: 2026-12-17
- Amends: [0036](0036-one-tap-and-shared-controls.md), [0037](0037-soft-depth-and-expressive-motion.md),
  [0039](0039-shared-modules-for-a-zmanim-app.md)

## Context

The app's four tabs sat in an 80 dp bar along the foot of every window (`TabBar` in `:ui`, on Material's
`NavigationBar`). On a phone on its side that bar took a fifth of the height, and on a tablet or an unfolded foldable
it ran the width of a large screen. Material's navigation suite (`NavigationSuiteScaffold`) picks the frame from the
window's size class: a 64 dp short bar on a phone, with the labels beside the icons when the window is at least 600 dp
wide and under 480 dp tall, and a rail at the start of a larger window. Google's guidance uses window size classes for
exactly this, the app's frame. The zmanim app to come needs the same frame (ADR 0039).

## Decision

- **One frame for every app, in `:design`.** `TabFrame` is `NavigationSuiteScaffold` around an app's tabs, each a
  `FrameTab` (a name and an icon; 40seah's `Tab` is one). It gives the screen the room left, clear of the system bars,
  an open keyboard and a camera's cutout (`safeDrawingPadding`), where the old bar's `Scaffold` kept it clear of the
  system bars alone.
  The bar's own insets leave out a camera's cutout at the side, so the whole frame keeps clear of it, with the page's
  color under it, and no tab's name runs under the camera. It is the only piece that reads the window's size class.
- **A tab's name grows only so far.** It grows with the phone's font size to 1.3 times its normal size, the most at
  which all four names fit across an upright phone in every language (the Yiddish for Settings is the longest), as
  the calendar's columns cap theirs. Past it, a word would break across two lines.
- **Colors from the theme.** The theme's `secondary` is its text color, which Material gives the chosen tab's name, and
  also a focus ring's outer edge and a dialog's icon. The rail is given the page's surface color by name.
- **No shadow on the bar.** The bar no longer casts the app's shadow, as ADR 0037 had it: only the scaffold's
  lower-level layout takes a modifier for the bar, and it would leave the insets to be handled by hand. `softShadow`,
  which only the bar used, is gone; `raised` keeps the shadow for cards.
- **Dependencies.** Compose Multiplatform's `material3-adaptive-navigation-suite`, versioned with Compose, Apache-2.0.
  It brings Material's `adaptive` and `window-core` and, on Android, `androidx.window`, all Apache-2.0.
- **Tested in its windows.** `TabFrameTest` draws the frame on a phone upright, on a phone on its side either way
  (its camera, and three-button navigation, at either side) and on a tablet, and checks where the tabs and the page
  stand and that nothing is cut off or under the camera. `:screenkit` gains the test windows and their insets for it.

## Consequences

- The bar on a phone is 16 dp shorter; on a phone on its side its labels stand beside the icons; tablets and unfolded
  foldables get a rail.
- `TabBar` leaves `:ui`'s shared pieces (ADR 0036) and the tab bar leaves `:ui` for `:design` (ADR 0039).
- How each page lays itself out in a short window is its own record.
