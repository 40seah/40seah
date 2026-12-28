# 0064. Pages scroll where the room is short

- Status: Accepted, amended by [0113](0113-the-calendar-never-scrolls-and-its-times-always-show.md),
  amended by [0120](0120-a-mikvah-may-be-entered-before-its-night.md),
  amended by [0142](0142-the-pull-down-is-seen-and-heard-and-a-short-page-opens-on-a-time.md)
- Date: 2026-12-18
- Amends: [0018](0018-readable-type-and-calendar.md), [0020](0020-status-first-on-today.md),
  [0021](0021-calendar-sheet-and-quick-settings-strip.md), [0037](0037-soft-depth-and-expressive-motion.md)

## Context

The app was laid out for a phone held upright. On a Pixel 7 on its side, Today's 280 dp button and the lines under it
were cut off, since the page did not scroll. The calendar showed about one week: only its weeks scrolled, at 72 dp each,
while the sheet's heading and key stayed fixed, so on the smallest phone on its side at the largest text the fixed
parts took about 228 of the page's 232 dp. The app must work on phones on their side down to 320 by 568 dp, on
tablets, foldables and split screens, at font sizes up to 2, in English, Hebrew and Yiddish.

The owner decided on 18 December 2026 what "nothing cut off" means: every part can be reached, not every part is in
view at once.

An earlier attempt (the branch `pages-fit-their-room`) changed a page's arrangement by estimating whether it fitted;
it was dropped.

## Decision

- **No page asks whether it fits.** No page estimates a layout's height or measures text to pick a layout. What does
  not fit scrolls, one scroll level a page. A page may change its arrangement only on constants of its room, read
  above anything that resizes it; nothing does so yet.
- **One layout for a page with a part that fills.** `FillOrScroll` (`design`, `parts/FillOrScroll.kt`) is one scroll
  level: an optional top part, which scrolls with the rest, then the parts above and below a middle part, which gets the
  height they leave but at least a floor. The page is as tall as the room or the sum of its parts, so it scrolls only
  while the middle is at its floor. Where the middle takes less than it is given, the three stand together in the room
  under the top part. It takes the room's height from a `BoxWithConstraints` outside the scroll. Compose's scrolling
  `Column` cannot do this: once the rest overflow, a weighted child gets no height and a least height on it is clamped
  to none (`FillOrScrollTest` pins that behaviour).
- **Today.** The date line and the past-periods offer are the top part, the status word above, the round button the
  middle and the status lines below. The button takes the height left, from 72 dp (`Sizes.SmallRoundButton`) to
  280 dp (`Sizes.RoundButton`), so it is 280 dp on an upright phone and the page scrolls only when it is at 72 dp.
- **The round button at any size.** Between its small and full sizes the button is the full one scaled: its face, its
  ring's width and inset. Its label stays inside the face (90% of its width) and grows with the phone's font size as
  far as the day card's small button lets its own, in proportion to the face, and never below normal. The large
  label's 1 sp letter spacing is gone, so both label styles measure alike at the smallest size and the label fits at
  every size between. The label is hidden from screen readers with `hideFromAccessibility` rather than cleared from
  the semantics, so tests read its layout.
- **The status word fits.** It is `WholeWords`, so at large text on a narrow page it steps down a size rather than
  break inside "Separated". The offer's two buttons are a `FlowRow`, so Not now goes under Add where both do not fit.
- **The calendar's month sheet is one scroll level,** on the same layout. The handle, heading and weekdays are above,
  the key below, and the weeks the middle, each taking an equal share. Their floor is the week floor times the month's
  weeks, so where the sheet is short the whole sheet scrolls and the heading scrolls away; there is no inner scroll.
  The week floor follows the text size, inside the grid's font cap (1.5): the larger of `Sizes.Touch` and the day's
  circle with the taller of its two second-line styles, about 54 dp at normal text and 71 dp at 1.5. `Sizes.WeekRow`
  is gone.
- **The parsha under the week.** On the Hebrew grid a week's parsha is a line of its own under its days, at Shabbos's
  end, rather than the Shabbos square's second line: a square is too narrow for names such as Mishpatim, which were
  cut with an ellipsis. The week floor there has one line more. The Shabbos square's second line is then the civil
  date, as every other day's. The owner asked on 18 December 2026 for a way to show names that do not fit a square.
- **The day's week in view.** When the month first settles in the pager, the selected day's week, or else today's, is
  scrolled into view with `bringIntoViewRequester`, after one frame, since a request before the row is placed is
  dropped. Only on the page the pager has settled on, since a neighbouring month's request would move the pager, and
  only once, since a later request could scroll back past the top and open the pull-down strip.
- **Compose's spring for that scroll.** The owner ruled out scrolling to an offset worked out by hand, which could
  have followed `motion`. `LocalBringIntoViewSpec` is then the one way to change how the scroll into view moves, and
  its animation spec is deprecated at Compose 1.13 ("Animation spec customization is no longer supported"). A spec
  that jumps, `snap()` or a zero-length `tween`, scrolls twice the distance, so it cannot follow the phone's
  reduce-motion setting. That scroll keeps Compose's own spring, an exception to ADR 0037. `FillOrScrollTest` pins
  it, so a Compose release that fixes it is noticed.
- **Tested in every window.** `:screenkit` gains the small and smallest phones on their side, half of a split screen
  upright and on its side, a seven-inch tablet and an open foldable, and draws a page in the room the tab frame gives
  it (`asPage`, `pageRoom`, rounded down). Today, the calendar (five- and six-week months, civil and Hebrew, with and
  without the other calendar's dates) and the zmanim page are whole or a scroll away in every window, at font sizes 1
  and 2, in every language. Other tests check that every day is at least 48 dp tall and a scrolling sheet's view
  holds a week (`TabsScreenshotTest`), today's week is in view on the smallest phone on its side with the pager and
  strip unmoved, the button's size and when the page scrolls, and that its label fits at 72, 100, 140 and 280 dp
  (`ScreenshotTest`).

## Consequences

- A phone on its side shows part of the month at a time, and the heading scrolls away.
- On the smallest phones on their side at large text, Today opens on the date and status, with the button a scroll
  away.
- Under reduce motion, the calendar's scroll to today's week still moves on Compose's spring.
- A layout that changes with the room, such as a heading beside the month, a reading width on tablets, and the entry
  sheet, dialogs, day card and first run in a short room are left for later.
