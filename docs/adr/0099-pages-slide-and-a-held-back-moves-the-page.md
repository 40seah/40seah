# 0099. Pages slide, and a held Back moves the page

- Status: Accepted,
  amended by [0115](0115-an-apps-frame-in-a-module-of-its-own.md),
  amended by [0132](0132-the-zmanim-app.md)
- Date: 2026-12-25
- Amends: [0065](0065-navigation-on-navigation-3-one-back-stack-in-appmodel.md)

## Context

ADR 0065 turned all motion off for the tabs' pages and left every other page to Navigation 3's stock transitions, a
fade on Android and a slide on the iPhone. The owner recorded what that did on Android: while Back was held on
Settings, Today was drawn through it until the finger lifted. While Back is held, Navigation 3 draws both pages, and a
tab's page had no background of its own, so with no motion the two lay on top of each other. The owner decided on 25
December 2026 that a held Back moves the page, and that pages slide.

## Decision

- **No page shows through another.** `TabFrame` gives its page the page's color with `wholePage`, now the one modifier
  that `CardPage`, `SheetPage` and the lock screen fill their room with too. This holds with the phone's animations off
  too: the page then stays until Back completes.
- **A held Back moves the page with the finger,** away from the edge it came from, on every page: a tab's, a card's and
  the first run's steps. Let go early, it slides back. The motion is even (`underFinger`), as the theme's springs would
  run ahead of the finger.
- **Pages slide when tapped open or closed,** in from the end of the line and back out to it, so mirrored in Hebrew and
  Yiddish. The page beneath stays in place and fades a little; the one on top never fades, or both would show. The pace
  is the theme's `slowEffectsSpec`, which does not bounce.
- **A tapped tab still switches at once** (`TAPPED_AT_ONCE`), and Back from another tab still goes to Today (ADR 0063).
- **A day's card is not drawn until its entry is closed.** Its sheet is a window over the whole app, so it would cover
  an entry sliding in, or one a held Back moves.
- **The iPhone keeps Navigation 3's own slide,** which is the phone's (`Platform.pagesSlide`). Its tabs' pages now
  follow the edge swipe too.
- **One place.** `pageMotion` in `PageMotion.kt` gives both back stacks, the app's pages and the first run's steps,
  their motion. The first run used to ignore the phone's setting for less motion; it now keeps it.
- **Tests.** `PageMotionTest`, on the pixels of the drawn app.

## Consequences

- A page added to either stack slides with nothing more to write, but must paint its whole room with `wholePage`, as
  every page piece does.
- The tabs still come back only once Back from a card completes, as in ADR 0065.
- The iPhone's motion is checked only by eye, on a phone or its simulator.
