# 0138. One frame for both apps' Zmanim tab

- Status: Accepted
- Date: 2026-12-28
- Amends: [0132](0132-the-zmanim-app.md)

## Context

The zmanim app's Zmanim tab shared its rows with 40seah's, but had a frame of its own: the time left, the date picker and
the place in a head of its own, over a row with Today, Tomorrow and an arrow each way. The owner tried it on 28 December 2026.
He asked for the icons in a pull-down, as on the calendar, for the two buttons to go, and why the page did not share
40seah's.

## Decision

- **One frame.** `DayPages` (`:zmanim-ui`) draws the Zmanim tab of both apps: a pull-down of icons, the place, and a page
  a day under its date. An app passes its own icons and what is on a day's page. 40seah's page is as it was.
- **The zmanim app's icons are in the pull-down:** the time left, the date picker and the place. It shows itself once, as
  the calendar's does (`ZMANIM_STRIP_HINTED`).
- **The time left is for today's page.** Another day keeps its clock times, as the icon is out of sight there and "1 d 3 h"
  tells nobody when chatzos is.
- **Another day is a swipe or the date picker away** (ADR 0038). A Today button shows only on a day other than today.

## Consequences

- What changes in the frame changes in both apps.
