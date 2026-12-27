# 0112. The month calendar in a module of its own

- Status: Accepted
- Date: 2026-12-26
- Amends: [0014](0014-screens-theme-and-languages.md), [0039](0039-shared-modules-for-a-zmanim-app.md),
  [0107](0107-places-and-storage-in-modules-of-their-own.md),
  [0109](0109-holidays-on-the-calendar-from-kosherkotlin.md),
  [0110](0110-location-and-phone-services-in-the-shared-modules.md),
  [0113](0113-the-calendar-never-scrolls-and-its-times-always-show.md)

## Context

The month calendar, with its Hebrew months, holidays and times, was inside `:ui`, 40seah's own module, and its day held
the engine's tints. A zmanim app is to show the same calendar, without the tints and without the engine.

The owner decided on 26 December 2026 that this is the third and last step after ADRs 0107 and 0110, with nothing
changed on screen or in what is stored.

## Decision

- **`:calendar-ui`** holds the calendar: the month and its pages, the day's square with its holidays and times, the
  pull-down's icons, the Calendar card of Settings, and the frame of a day's card. It depends on `:design` and `:store`,
  not on `:zmanim-ui`, so an app can have the calendar without the zmanim page.
- **An app adds what is its own to a day.** `DayCell` holds it in `own`, of any type; `spanGrid` asks for
  it by date, beside the kind of day and its times. `CalendarScreen` is given what to draw `behind` a day, and the
  `legend` under the weeks. 40seah's are the engine's `DayTints`, drawn by `rememberTints` and named by `TintKey`, in
  `CalendarTints.kt`.
- **What the calendar shows is one value, `CalendarView`:** Hebrew months or civil ones, the other dates, the holidays.
  It says what a tap on each icon leads to, and the calendar hands the app that change, not its result, so two quick
  taps both count. `StoredSettings.calendarView` keeps it, under the keys it had, listed in `CalendarViewSetting`. The
  hint of the pull-down stays the app's, as the Zmanim page's does.
- **ADR 0113's rules hold for every app.** `WholeWeeks` and `WeekLines` moved with the calendar, and the `legend` is what
  goes first where the room is short. The times or the other dates, never both, is now `CalendarView.holidaysShown`.
- **A day's card is built on `DayFrame`,** which has the dates, the holiday and the ways to the next day and the one
  before. The status, the round button, the onahs, entries and bedikos are 40seah's `DayCard`.
- **The names of nightfall, candle lighting and havdalah are in `:design`.** The calendar and the zmanim page both show
  the last two. Nightfall goes with them, as `CalendarTime.title` finds every such name in one module's texts.

## Consequences

- Nothing changes for users. The settings' keys and every text are as they were.
- The zmanim app has the calendar by passing `KosherKotlin`'s days and its own clock's times to `spanGrid`, with nothing
  in `own`; `PlainGrid.kt` in the module's tests does this.
- `CalendarScreenshotTest`, `CalendarGridTest`, `CalendarViewTest` and `WeekLinesTest` hold the calendar with nothing of
  an app's on it, in every window too. 40seah's `TabsScreenshotTest` holds its tints and their key.
