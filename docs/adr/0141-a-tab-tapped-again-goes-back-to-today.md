# 0141. A tab tapped again goes back to today

- Status: Accepted
- Date: 2026-12-28
- Amends: [0038](0038-date-picker-and-paged-zmanim.md) and
  [0062](0062-the-app-s-tabs-in-material-s-navigation-suite.md)

## Context

From another month, the Today chip beside the month's name was the one-tap way back to today, and a tap on the
calendar's own tab did nothing. In many apps a tap on the tab already on show goes back to where it starts. The owner
asked for the same on 28 December 2026.

## Decision

- **A tap on the tab on show takes its pages home:** the calendar to this month, the zmanim page to today. On that page
  already, or on a tab without such pages, it does nothing. Today's list of times comes back scrolled as it was left, as
  with the Today chip. While another page is opening over the tab, a tap only closes that page, as before (ADR 0065).
- **Once, in `:design`.** `TabFrame` tells of each such tap through `LocalTabTappedAgain`, and every `HomePager` in it
  goes home, as its Today chip does. An app with a `TabFrame` around its screens has it with no code of its own.
  Material's navigation suite and its items have no callback for a tab tapped again.
- **The Today chip stays,** as nothing on the screen shows that the tab does this, and so does the date picker.
  Android offers a screen reader no tap on a tab already selected, so there the chip is the way back.
- **Coming from another tab changes nothing:** a page opens as it did.

## Consequences

A zmanim app on the shared modules gets it wherever it shows a `HomePager` in a `TabFrame`.
`HomePagerTest` checks the shared pieces and `PageMotionTest` both tabs in the app.
