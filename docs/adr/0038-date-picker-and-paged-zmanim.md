# 0038. One date picker with Hebrew labels, and the zmanim page in days

- Status: Accepted, amended by [0141](0141-a-tab-tapped-again-goes-back-to-today.md),
  [0142](0142-the-pull-down-is-seen-and-heard-and-a-short-page-opens-on-a-time.md)
- Date: 2026-12-14

## Context

The calendar had no way to jump to a far month, and the zmanim page moved only a day at a time by its arrows, with
"Today" appearing under the date only once you had moved. The owner asked for both pages to work alike: a pull-down
with a date picker, and swiping between pages.

We looked for a built-in picker that knows the Hebrew calendar. Material's picker (Compose 1.13, and Android's
Material 1.5) works only in the civil calendar: its calendar model is internal and built on `java.time` on Android
and kotlinx-datetime elsewhere, it counts 12 months a year, and it has no slot for a day's square. Android's own
pickers are civil too; it has the Hebrew calendar (ICU `HebrewCalendar`) only for arithmetic. iOS's `UIDatePicker`
does have a month-and-year wheel (iOS 17.4) that runs on the Hebrew calendar, but nothing on Android matches it. The
only Hebrew picker library for Android is a small one on the old view system, with no iOS. A month grid of our own
was mocked up as well; the owner chose one picker for both pages over it.

## Decision

- **One picker.** Both pages open the app's `DateDialog`, Material's picker. Material lets an app supply its title
  and headline, so the title shows the Hebrew months that the month on show spans ("Kislev – Tevet 5787") and the
  headline adds the chosen day's Hebrew date. In the Hebrew calendar the calendar lands on the Hebrew month that
  holds the chosen day; the days in the grid stay civil, so a Hebrew month is found by its civil dates. The entry
  screen and past periods use the same dialog, so they show the Hebrew dates too.
- **The calendar.** A calendar icon in the pull-down, beside the 12 and א icons, opens the picker on the month on
  show. Picking a day moves to its month and opens its card. Only days within the 120 months each way that the
  calendar pages through can be picked, so a pick never lands short of its day.
- **The zmanim page.** Each day is a page, swiped like the calendar's months, at least ten years each way. Far
  from this year, the heading adds the year. Another city keeps the day on show, in that city's own today. The arrows
  are gone. The pull-down holds the same picker and, as icons, Another city and All times, and
  dips once on first use to show it, like the calendar's. The heading is the calendar's: the date over the Hebrew
  date (and Shabbos or the Yom Tov), with the Today chip at its end when away from today.
- **Shared pieces.** `HomePager` (`parts/Pager.kt`) holds the paging from a home page for both pages,
  `PagerHeading` their heading and `GoToDate` (`parts/Pickers.kt`) the picker button. The month headings of both
  calendars (`civilSpan`, `hebrewSpan` and their month-and-year forms) share one set of texts. `PullDown` now takes
  part in nested scrolling, which foundation's `anchoredDraggable` does not do itself (Material does it only inside
  its own sheets): a list that scrolls inside it closes the strip before it scrolls up, and opens it when pulled
  down past its top. A release mid-pull settles as a direct drag does, through the same built-in fling.
- **A strip of icons.** What acts in the strip is an icon, as in the calendar's; chips with words were cut off or
  pushed to a second line at large text. An on/off icon (`IconToggle`) is in full ink when on, outlined when off.

## Consequences

Both pages page, pull down and pick a date the same way, from the same code. Picking a Hebrew month by name is not
possible; if testers miss it, a month grid of our own can be added in `parts/` for both pages.
