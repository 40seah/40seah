# 0117. The store says when it saved

- Status: Accepted
- Date: 2026-12-27
- Amends: [0012](0012-storage-and-change-log.md), [0114](0114-the-model-is-one-part-for-each-job.md)

## Context

Two counters followed the same changes. The store counted its transactions, and only the entries were kept in memory
by that count. The model had `revision`, which screens read by and every writer raised by hand, in 15 places: a write
that forgot it left a screen as it was, and how often a phone checks for a new calendar was saved without it.
`SettingsRepository.halachic()` read some sixty rows on each call, and the engine's kept answer called it only to see
whether it still held. That answer went by `revision` too. Changing a saved entry on the entry screen made up to three
change records in one transaction.

The review of the whole code on 26 December 2026 named these as its items 8 and 9, and the owner asked for both on 27
December 2026, with nothing changed on screen.

## Decision

- **The store calls `onSaved`.** Once for each transaction saved, after all that waited for it with `onceCommitted`,
  and not for one undone or still inside another. `ModelCore` raises `revision` there, and no writer does.
- **`readAgain` is for what the store does not hold.** It has two callers: `platformChanged`, and `SyncModel` once a
  step of sharing is done, since a phone too full to save how that went still shows it. The setter is private.
- **`Store.kept` keeps rows in memory.** A property made with it reads once and keeps the answer until a transaction
  is saved. Inside a transaction it reads each time: a restore is checked against the rows it just wrote, and nothing
  that is then undone is kept. The entries, the halachic settings and what sharing keeps are read through it, so
  `dataVersion` and `notSaved` are gone. The copies set by hand are `LocationKeeper`'s place and search service, which
  Compose watches in a module with no `revision`: they now change in `onceCommitted`, so a place that could not be
  saved is not shown.
- **Not SQLDelight's listeners.** They want each table named, in a list to keep in step, and are told before the work
  that waits with `onceCommitted`, which the screens' signal has to follow.
- **The engine's kept answer goes by what the engine is given:** the entries, the settings, the place and the moment.
- **One `edit` for each change to an entry.** `EntryRepository.edit` takes the rav's answer and whether a sighting
  counts too, in place of `answerShailah` and `setCounts`, so a save on the entry screen is one change record. A note
  given to a shailah takes the place of one on its answer, from before
  [0069](0069-a-shailah-opens-on-the-entry-screen-like-every-entry.md); an answer alone leaves that one as it is. How
  often the other phone checks is one write too. An answer given for an entry that is not a shailah is ignored, as
  `add` did, where `answerShailah` failed: the entry screen saves every type through the one call.

## Consequences

- Nothing changes for users, but that a place which could not be saved is not shown as if it were. The form of what is
  stored, backed up and sent stays.
- Every write now has the screens read again, also ones no screen shows, such as when the app was last opened. What
  they read is in memory, or a few rows. As after any write before, that brings a fresh moment, so the engine runs
  again on the page in front.
- A sync's own saves are such writes, so the open Sharing page follows each step, not only the end. What that page
  starts must not end with what it shows: its looks for the other phone run apart from it, by `SyncModel.lookAgain`.
- Past periods, a corrected city and the rest of what one tap saves were already in one transaction each. Each entry
  still has a record of its own, as the log has one for each row.
- `StoredSettingsTest`, `SettingsRepositoryTest`, `ReplayTest`, `EntryRepositoryTest`, `CalendarCacheTest`,
  `AppModelTest`, `LocationKeeperTest`, `PairingScreenshotTest`, `SharingTest` and `SyncTimingTest` hold these.
