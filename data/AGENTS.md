# data: her entries and minhag, backup and sync

These rules add to the root AGENTS.md, which applies here too. Read each file below before you change a file here.

- @../docs/rules/40seah.md
- @../store/AGENTS.md (how anything is stored)

The reasons are in docs/decisions/storage-and-privacy.md and sharing.md. See PRIVACY.md too.

- What one action of hers changes in the calendar goes in one `LocalStore.transaction`, with what has to be kept about
  it, so it is never half saved. A change to one entry is one `edit`, so it is one change record too.
- The settings of the calendar are `CalendarSetting`, which are shared: the rules, the calendar's times, her rav's
  answers and the bedikos. Every other setting is this phone's own, listed in `PhoneSettings.kt` in `ui`, but for her
  place (`PlaceSetting` in `zmanim-ui`), what the calendar shows (`CalendarViewSetting` in `calendar-ui`) and the luach
  list, which `StoredSettings` keeps.
- Delete sets `deleted`. Rows are purged only by `replaceCalendar` and `removeCalendar`, all of them at once, and then
  the file is compacted so that nothing of them can be read in it.
- While `canEdit` is false the phone shows another phone's calendar, and the store refuses every change to it. Only
  `LocalStore.canEdit` decides this.
- What sharing keeps between runs is one row of `meta` (`ShareState`), never in `settings`, which a problem report lists
  in full.
- What leaves the phone is change records, sealed, never the database: the whole log in a backup or an export, only the
  current rows (`changeLog.current`) when sharing.
- Passphrases and keys are never stored, logged or kept in saved state. The one exception is sharing's root key, stored
  only sealed by the phone's key store (`KeyLock`). Crypto comes from the platform; never write your own.
