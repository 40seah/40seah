# 0123. A day lasts until its own sunset, also after 12 AM

- Status: Accepted, amended by [0128](0128-the-app-asks-when-it-was.md)
- Date: 2026-12-27
- Amends: [0074](0074-one-source-of-truth-for-every-calculation.md)

## Context

In the far north the sun can set after 12 AM: in 2026 on 46 days in Fairbanks and on 14 in Reykjavik. KosherKotlin
gives those sunsets rightly, on the date after. `HalachicClock.classify` looked only at the calendar date's own sunrise
and sunset, so from 12 AM until such a sunset it called the moment night, and already the next Hebrew day. A sighting,
hefsek or bedikah then was filed a day late, and so was every date worked out from it. A sunrise before 12 AM, as in
Naryan-Mar on two days of 2026, went wrong the other way. The owner asked on 27 December 2026 for this to be put right.

Other places took the calendar's date for the day too, so Today would have shown the next day's bedikos beside the count
of the day going out.

## Decision

- **A day lasts from sunset to sunset, whatever the clock says.** `classify` takes the first day whose sunset is still
  ahead, and its daytime from that day's sunrise. In a place where the sun sets before 12 AM and rises after it, every
  answer is as before.
- **One function says which day is in progress.** `dayInProgress` gives its civil date: at night the calendar's, as
  before (ADR 0074), and by day the day's own. A bedikah's day, the hefsek deadline Today names, the bedikos Today and
  the week page show, the day to prepare for mikvah night and the days until the next onah all go by it. `Status.today`
  and `Snapshot.dayInProgress` carry it, and `Snapshot.date` stays the calendar's date.
- **An entry with a time is still listed on its calendar date.** One made at 12:30 AM on the 17th says so, on the 17th's
  card and on the entry screen (`entryDate`), also where it counts for the 16th. A date moved back beside that time
  would be read as the night before. The 16th's tick shows a bedikah that is for it.
- **The day in progress is today on the calendar,** with the ring, and with Today's status and button on its card. The
  card of a day that has not begun has no button, and its bedikos cannot be checked off (`DayState.isFuture`).
- **A sighting ends the bedikos of the day in progress** (`Cycle.startDate`), and not only those of the calendar's date.
- **An onah is named by the evening it begins on,** its slot's `startDate`, and not by the calendar's date when it
  begins. Mikvah night is named by its evening in the same way.
- **Mikvah night is tonight until its nightfall,** also when that is after 12 AM (`Status.mikvahTonight`).
- **Motzei Shabbat still ends at midnight** (ADR 0074). Where nightfall is after 12 AM, Sunday is called Sunday from
  then on, and no longer Motzei Shabbat until the next midnight.

## Consequences

- Where the sun sets after 12 AM, the day an entry made between 12 AM and that sunset counts for changes, also of
  entries already saved. `Engine.RULES_NUMBER` goes up to 5.
- The name of mikvah night, "Mikvah tonight" and Motzei Shabbat change also where only nightfall is after 12 AM, as in
  Helsinki in June.
- After such a sunset the calendar has already moved on, so a bedikah then is too early for the new date rather than too
  late for the day that went out. It counts for neither, as before.
- Days on which the sun does not set or rise at all still go by the fixed hours the app has for them.
- `HalachicClockTest`, `SeparationTest`, `SnapshotTest` and `AppModelTest` hold this, and the fixture
  `59-before-a-sunset-after-midnight-it-is-still-the-day`.
