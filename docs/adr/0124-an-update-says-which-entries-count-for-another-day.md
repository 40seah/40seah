# 0124. An update says which of her entries count for another day

- Status: Accepted
- Date: 2026-12-27
- Amends, in part: [0003](0003-local-first-storage.md) (what the phone stores) and
  [0093](0093-reminders-keep-coming-when-the-app-is-not-opened.md) (what comes before an offer on Today)

## Context

The app keeps only what she entered and works out the rest (ADR 0003), so an update that corrects a calculation can
count an old entry for another day, without a word. A hefsek near sunset may move to the next day, or no longer count.
She is the one who knows what happened, and only she can put such an entry right.

The owner decided on 27 December 2026 that the app tells her, and how: only of entries she can change, never of what
follows from them (another mikvah night or onah), and that she sees to them one at a time, with nothing lost when she
leaves the list to look at her calendar.

## Decision

- **The engine says what day each entry counts for.** `Snapshot.entryDays` gives an `EntryDay` for each entry of the
  last three periods, or null where the entry does not count. A sighting, a birth, a miscarriage and a shailah answered
  Niddah also say night or daytime, since they count from their onah, and a mikvah says night. A pregnancy and stopped
  nursing are left out, since no day is counted from them, and so are a missed bedikah, which is for the day she chose, a
  bedikah outside the seven days, since that follows from her hefsek, and any other shailah.
- **The phone keeps those days** each time she leaves the app, with the `Engine.RULES_NUMBER` they were worked out by
  (`PhoneValue.ENTRY_DAYS`, `UpdateCheckModel`). This is the one result the app stores. An older version's answer
  cannot be worked out again, and it is never read as an answer, only compared. The row stays on this phone: it is in no
  change record, backup or shared calendar, and only a full report that a tester saves (ADR 0049) holds it.
- **After an update the two are compared,** at the first start with another rules number. An entry whose day differs
  waits for her, with the day it had. With the same number nothing is compared, since the difference is not the
  update's.
- **A card at the top of Today says how many changed,** after an old shailah's (ADR 0120) and before an offer. Its list
  shows each entry's day before and now, or that it did not or does not count. "Fix" opens the entry, and "Leave it"
  takes it off the list.
- **An entry waits until she has seen to it:** she leaves it, saves it, changed or not, or deletes it. It also goes when
  it counts again for the day it had, or is older than her last three periods. Opening it and closing it unsaved changes
  nothing. A mikvah that stopped counting because nightfall is now later counts again once she saves it, since its
  screen has no time she could correct. If a second update comes first, it keeps the day from before the first.
- **A phone that shows another's calendar** (ADR 0102) neither keeps the days nor shows the card, and the row goes when
  a calendar comes or goes.

## Consequences

- The first version with this has nothing to compare with, so it shows nothing. It says something from the next one on.
- A new phone, or one restored from a backup, starts anew in the same way.
- A change that raises `Engine.RULES_NUMBER` needs nothing more for its moved entries to be shown.
- Not covered: entries before her last three periods, a change of her own settings, and an update that changes only what
  follows from her entries, such as the day the days before a hefsek are counted from.
- `EntryDaysTest`, `UpdateCheckTest` and `ShowingTest` hold this.
