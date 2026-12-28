# 0029. A hefsek and a mikvah are entries of a day, not of a moment

- Status: Accepted; the hefsek-deadline setting is fixed in code since [0031](0031-booklet-rules-fixed-in-code.md),
  amended by [0120](0120-a-mikvah-may-be-entered-before-its-night.md),
  amended by [0126](0126-every-zman-and-its-strict-minute.md),
  amended by [0128](0128-the-app-asks-when-it-was.md)
- Date: 2026-12-13

## Context

The entry screen asked for a clock time for every entry. On a past day a hefsek opened at noon, "time to choose",
and from Today it took the press time. A hefsek entered late, after sunset, was saved after sunset, so the engine
counted it for the next day and the seven days and mikvah night came a day late. Fixing it meant knowing when sunset
had been that day. A mikvah from a past day already took that night's time with no time row.

The owner decided on 13 December 2026 that only a sighting's exact time matters: a bedikah is morning or afternoon, a
hefsek is "before sunset" of its day, and a mikvah is of its night. The aim is an entry with no friction.

## Decision

- **A hefsek and a mikvah have no time row** (`EntryChoices.dayOnly`). The entry screen asks only for the day (for a
  mikvah, "Night of"). Lists still show the time each is saved at.
- **Their time is the day's usual time** (`AppModel.usualTime`):
  - A mikvah: half an hour after that night's nightfall, or now if sooner, but never before nightfall.
  - A hefsek: now, while that day's deadline (sunset, or candle lighting before Shabbos or Yom Tov, per the
    `hefsekDeadline` setting) is still ahead. After the deadline, half an hour before it, and just after any entry
    saved before the deadline (but never past it), so a sighting minutes before stays before the hefsek.
- **The day she means** when she enters one now:
  - A mikvah is of the last night that began: entered the morning after, it is still last night's. Pressed during the
    seven days, before mikvah night has come (most likely a mis-tap), it keeps the press time instead, so it never
    makes her permitted from a night before.
  - A hefsek is of the day whose sunrise came last: entered that evening or after midnight, it is still that day's.
- **The Day row shows the day as the engine counts it** (`AppModel.entryDay`), so a hefsek saved after sunset before
  this change shows the next day, and picking its own day puts it before sunset. The date picker offers no day later
  than the one an entry made now would be of, so no entry goes on a day still ahead.
- **A time she pressed, set or saved is kept** while the type is a hefsek or mikvah, and comes back, moved by the
  days she moved the entry, if she changes the type to one with a time. A bedikah's usual time that a shailah about
  it opens at counts as hers. A time the app filled in for a hefsek or mikvah does not carry over.
- **A saved hefsek or mikvah keeps its time** while it stays on its day: a change of note, place nearby, or the same
  day picked again moves nothing.
- **Changing the place** of a new hefsek or mikvah keeps it on the day it showed, at that day's time at the new place.

## Consequences

- This is a default for entering, not a halachic rule: it decides which time the app saves when she does not give
  one, and changes no setting or default. The engine still counts each entry by its saved time; its only change is
  a shared `HalachicMoment.slot`, with no change in behaviour.
- A hefsek pressed after sunset is recorded as done before sunset that day. This is the lenient reading of a late
  entry. It was chosen because a hefsek is done before sunset, so a late entry is almost always a late record of an
  earlier hefsek; a hefsek actually done after sunset counts for the next day, and she picks that day for it. A
  hefsek done after candle lighting on erev Shabbos is likewise recorded before it.
- A hefsek or mikvah entered a day or more late, such as Friday's on Saturday night, needs its day picked.
- The engine's flags for a hefsek after the deadline stay, for entries saved before this change and for synced or
  imported ones; Today shows them since [0034](0034-outside-review-engine-fixes.md).
