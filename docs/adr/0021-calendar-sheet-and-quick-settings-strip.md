# 0021. The month as a calendar sheet, with quick settings behind it

- Status: Accepted, amended by [0060](0060-a-heading-too-wide-at-the-smallest-size-wraps.md), [0064](0064-pages-scroll-where-the-room-is-short.md), [0109](0109-holidays-on-the-calendar-from-kosherkotlin.md), [0113](0113-the-calendar-never-scrolls-and-its-times-always-show.md), [0142](0142-the-pull-down-is-seen-and-heard-and-a-short-page-opens-on-a-time.md)
- Date: 2026-12-13

## Context

The calendar looked different from month to month. Away from the current month a Today button joined the heading
and squeezed the month's name and the Hebrew range onto three or four lines, which pushed the grid down. A month
of five weeks ended higher than one of six, so the key and the empty space under it moved as well. The heading
also carried the two calendar icons, a preference most people set once.

Two other layouts were mocked up and turned down: one endless run of weeks with no month pages (unfamiliar:
people expect a calendar to look like a wall calendar), and a strip of controls always shown above the month
(a band of the screen that is nearly empty most of the time).

## Decision

- **One month is one sheet,** as on a wall calendar, and the sheet is the same size every month. Its weeks share
  the height between them, so five weeks are a little taller than six and every month ends at the same place.
  Weeks keep a smallest height that holds large text; only where they cannot all fit do they scroll.
- **The heading is always two single lines:** the month and, under it, the other calendar's range. Text that
  would not fit steps down in size (`OneLine`), to the theme's smallest size at most, and never wraps.
- **Today** is a button in the heading, shown only away from the current month. The heading is as tall with it
  as without.
- **The key** is printed along the foot of the sheet.
- **Quick settings sit behind the sheet.** Pulling the sheet down, or tapping the handle on its top edge,
  uncovers a strip that holds the two calendar icons. It is the place for later quick settings, so the calendar
  itself stays clear. The handle is a button for screen readers and for anyone who cannot drag.
- **A hint, once:** the first time the calendar is shown the sheet dips to show the strip and comes back. A flag
  per phone (`calendar-strip-hinted`) records it. With animations off on the phone the sheet does not dip, and
  opens and closes without sliding.

## Consequences

- This replaces two points of ADR 0018: the Today button beside the month's name, and the key under the grid.
- The calendar icons are one pull away. Their three states are unchanged.
- A vertical drag on the sheet belongs to the strip, so where large text makes the weeks scroll, the strip opens
  from the heading or the handle.
