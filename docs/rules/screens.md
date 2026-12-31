# Screens: one design

Source: CONTRIBUTING.md "One design", docs/HELPERS.md "Design pieces", docs/decisions/screens.md.
`DesignRulesTest`, `ContrastTest` and `FitTextTest` check part of this. Every line here is a hard rule.

## Values

- Never write a number of dp, sp or em, or build a `Dp(` or `TextUnit(`, outside `theme/Tokens.kt`, `theme/Theme.kt`
  and `theme/LineIcon.kt`. Use `Space`, `Corner` and `Sizes`. A missing value goes into `Tokens.kt`, once, with
  a line on what it is for, and into docs/HELPERS.md.
- Fully rounded ends use Compose's `CircleShape`. Never `RoundedCornerShape(<number>)`.
- Text sizes come only from `MaterialTheme.typography`. Never set a font size. Nothing is under 12 sp.
- Never put an opacity or alpha on text. Muted text is `textMuted`, an off control is `textDisabled`.
- Colors come only from `LocalPalette`. Never write a `Color(0x...)` in a screen. A new color goes in `Palette`, with a
  value for each app: 40seah's, which `ContrastTest` reads, and the zmanim app's in `luachPalette`, which
  `LuachPaletteTest` does. The exceptions are the sky of the zmanim app's banner and widgets, whose colors are in
  `SkyColors`, and its widgets' cards, whose `colors.xml` that test holds to the palette.
- Right to left: ask `layoutIsRtl`, never `LocalLayoutDirection`. Mirrored icons and swipes come from the shared
  pieces (`LineIcon.FORWARD`/`BACK`, `Modifier.swipeToMove`).

## Pieces

- Lists are `Section`s of `ListRow`s, or rows on `RowFrame`. Never draw a divider, a card or a shadow of your own.
  A raised surface is `Modifier.raised`.
- Every tap is `Modifier.press`, a shared button (`MainButton`, `QuietButton`, `IconAction`, `LinkLine` and the
  rest), a shared chip or a shared row. A choice or switch row uses Compose's `selectable` or `toggleable`.
- Outside `parts/` and `theme/`, never import a Material 3 piece other than `MaterialTheme` and `Text`, nor
  `clickable`, `combinedClickable`, `selection.*`, `pointerInput`, `detectTapGestures`, `shadow`,
  `dropShadow` or `innerShadow`.
- A page that is a task to finish or cancel, such as 40seah's entry screen, is a `SheetPage`, with Close. A place one
  goes into, such as a setting card or a list, is a `CardPage`, with Back. One of a few pages gone through in order, as
  in setup, is a `StepPage`; pages also swiped between, as in the tour, are a `StepPager`. A step that asks first uses
  `askFirst`.
- Icons are `LineIcon`s shown with `LineIconView`. Never a `Canvas` or an image file for an icon. 40seah's own
  icons are `AppIcon`, and `AppMark` on Welcome, from the launcher's layers.
- Text that must fit uses `OneLine` or `WholeWords`. Never shrink text by hand. The one exception is the calendar's
  weeks, whose text `WeekLines` sizes, never under its normal size.
- Motion: never import `tween`, `spring` or `keyframes` in a screen. Take the spec from
  `MaterialTheme.motionScheme` and pass it through `motion`, so it stops when the phone asks for less motion.
  What a held gesture moves takes `underFinger`, a drawing that plays through once takes `playing` and stands still for
  less motion, and a back stack is drawn with `PageStack`, whose pages stop for it themselves. Nothing
  animates without end.
- A piece that is missing is added to `parts/` or `theme/` in the lowest module that can hold it, with the screen
  that first uses it, and listed in docs/HELPERS.md in the same change. Never write it inside a screen first.
- A page never works out whether it fits: it scrolls, with `FillOrScroll`. The exceptions are the calendar, the headings
  of the Zmanim page (`Sizes.HeadingsWindow`) and the foot of 40seah's entry page (`Sizes.PinnedFootRoom`).

## Logic

- Screen logic is plain Kotlin in `model/` with no Compose import, so it is tested without drawing.
- Every write to the store goes through the app's model or a part of it, or for the user's place through its
  `LocationKeeper`, on the main thread. A new job of the model is a part of its own (docs/HELPERS.md), which
  takes the parts it needs.
- What a screen reads from the store it reads in a `remember(model.revision)`, which the store raises as it saves. Never
  raise it for a write.
- A `when` over an enum that other screens also switch on is a sign the data belongs on the enum. Look in
  docs/HELPERS.md "Shared definitions" first.

## Before you call it done

- `docker/dev.sh ci` passes.
- A visible change is seen in English, Hebrew and Yiddish, light and dark: use the `see-the-app` skill, or
  `docker/dev.sh screenshots`.
