# 0114. The model is one part for each job

- Status: Accepted,
  amended by [0115](0115-an-apps-frame-in-a-module-of-its-own.md),
  [0117](0117-the-store-says-when-it-saved.md),
  [0118](0118-a-card-holds-what-it-shows.md)
- Date: 2026-12-27
- Amends: [0014](0014-screens-theme-and-languages.md),
  [0065](0065-navigation-on-navigation-3-one-back-stack-in-appmodel.md),
  [0069](0069-a-shailah-opens-on-the-entry-screen-like-every-entry.md)

## Context

`AppModel.kt` had grown to 2,110 lines: a class of about 1,660 with every job of the app in it, under 270 lines of types
that only sat in the same file. Sharing, setup, the back stack, the saves waiting to be confirmed, the settings, the
engine's kept answer, Today and the bedikos, the entry screen's draft, export and the app's lock all read and wrote the
same fields, so none could be read or changed alone. A review of the whole code on 26 December 2026 named it, with
`TimelineCalculator.kt`, as where most of the complexity sat. The owner asked on 27 December 2026 for the split, with
nothing changed on screen.

## Decision

- **A part for each job.** `SettingsModel` (her minhag, its rules, and what the phone keeps), `CalendarModel` (the
  engine's answer about the calendar, kept while nothing changes, and what Today, a day and a month read from it),
  `RemindersModel`, `PagesModel` (the back stack of ADR 0065), `SetupModel` (the first run, what is asked after an
  update, and What's new), `SavesModel` (the saves waiting to be confirmed), `EntryModel` (the entry screen's draft,
  from the press to its save), `ShailahsModel`, `BedikosModel`, `SyncModel` (every pairing, sync and stop) and
  `RecordsModel` (past periods, what she deleted, a sealed copy, a report). Each is a class in a file of its own, beside
  `AppModel.kt`.
- **`AppModel` joins them.** It is still the one object the phone holds. It makes the parts, and keeps what belongs to
  none of them: what follows another phone's calendar coming or going, what only 40seah adds to her place
  (`WhenSheMoves`), the app leaving the screen and returning, its lock, which cards this phone offers, the card at the
  top of Today (`offer`), and another city picked on the Zmanim tab.
- **`ModelCore` is what every part works through:** the phone, the clock, `revision`, which every write raises, and
  `mayEdit`, which every writer asks first. `AppModel` is built on it, so `model.revision`, `model.platform` and
  `model.flag` are as they were. A part that reads or writes the store is handed it.
- **Only a part may write.** The store was private to `AppModel` and still reaches no screen. What was private there
  and a part now needs, of the core or of another part, is `internal` and `@ModelWorkings`, which the parts opt in to;
  `SingleSourceTest` fails when another file or the build file does. Each part clears its own settings when another
  phone's calendar comes or goes; `AppModel` only says when.
- **A part takes the parts it needs when it is made, never the whole model.** Where two need each other, the later one
  is handed over as a function: the pages get a way to close the entry screen, and the saves get the moment an entry has
  in another city.
- **A caller names the part.** A screen or a test calls `model.entry.press(action)` or `model.pages.open(card)`; the
  model has no member that only passes a call on. The members kept their names, but for four that the part's name
  already says: `model.setup.current` is the step on screen, `model.setup.stack` and `model.pages.stack` the two back
  stacks, and `model.reminders.schedule` the reminders over a span. In `:data`, `BedikahSlot.ofDay` took in
  `BedikahSlot.OfDay.time`, which only it used.
- **The draft and its page are one class.** `DraftCountdown` is now part of `EntryModel`, which opens and closes the
  entry's page with its draft, as ADR 0065 has it. The entry screen is handed it once: `CountdownActions` is now part
  of `EntryActions`.
- **The types have files of their own:** `CardKind` and `Card` in `Card.kt`, the `remember…` helpers of screens in
  `Remember.kt`, and each state beside the part that makes it.

## Consequences

- Nothing changes for users, and nothing in what is stored.
- The code was moved by its lines, and only where two parts meet was it written anew. The tests are as they were, each
  call now naming its part.
- A branch from before this change has to name the part in each call to the model.
- `EntryModel` is the largest part, at about 400 lines. The screens still take the whole model; one that needs only a
  part can now take that part.
- `TimelineCalculator.kt` is still to be split, in a change of its own.
