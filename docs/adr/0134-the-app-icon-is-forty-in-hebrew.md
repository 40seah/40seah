# 0134. The app icon is forty in Hebrew letters

- Status: Accepted
- Date: 2026-12-28
- Amends: [0055](0055-iphone-builds-on-a-mac.md) (the iPhone icon)

## Context

The icon was a plain violet-gray ring on a cream tile, put in as a placeholder with the first code. It said nothing
about the app, as it must, but it looked unfinished and its thin line was lost on a light home screen. The owner asked
for a better one, and on 28 December 2026 picked this from eight drawings.

## Decision

- **The icon is מ׳, the number forty,** in cream on a violet disc on a cream tile, with the geresh in gold. It says no
  more than the name under it. The cream, the violet and the round shape stay, so she still finds it.
- **The letters are drawn as outlines,** so no font is needed, and are heavy enough to read at 32 pixels.
- **One color.** On a phone that tints its icons (`ic_launcher_monochrome.xml`) the letters are cut out of the disc.
- **It is drawn once.** `androidApp/src/main/res/drawable/ic_launcher_background.xml` and `ic_launcher_foreground.xml`
  are the icon. The build copies them among `ui`'s resources, and `AppMark` draws them on Welcome and in the picture of
  a locked phone. `LauncherIconTest` draws the iPhone's from them, and README.md says how to copy it.
- **`AppMark` moves from `design` to `ui`,** since the letters are 40seah's and a zmanim app has an icon of its own.
- **The notification icon stays a plain ring** (`ic_stat_reminder.xml`, ADR 0015).

## Consequences

- After an update the icon on the home screen changes.
- A change to the drawing needs the iPhone's image drawn again by hand.
