# data: storage, backup and sync

These rules add to the root AGENTS.md, which applies here too.

Source: ADRs 0003, 0012, 0016, 0102, PRIVACY.md. `MigrationTest` and `verifyMigrations` check part of this.

- Store only what the user entered. Never store anything the engine can work out again.
- Times are Unix epoch milliseconds with an IANA time zone name. Never a fixed offset.
- Every write runs in one transaction that takes a new clock value, writes the row and appends its change record.
  Never write a table outside that path, and never from more than one thread.
- What one action of hers changes in the calendar goes in one `LocalStore.transaction`, with what has to be kept about
  it, so it is never half saved.
- Halachic rule keys are `shared` and logged. Everything else is `device` and never logged, so it never leaves the
  phone (`SettingScope.DEVICE` lists them), and no record from outside sets one. A key never changes its scope once
  released: a row that a phone already has under it would win over the one sent to it. What has to change gets a new
  key.
- Delete sets `deleted`. Rows are purged only by `replaceCalendar` and `removeCalendar`, all of them at once, and then
  the file is compacted so that nothing of them can be read in it.
- While `canEdit` is false the phone shows another phone's calendar, and the store refuses every change to it. Only
  `LocalStore.canEdit` decides this.
- What sharing keeps between runs is one row of `meta` (`ShareState`), never in `settings`, which a problem report lists
  in full.
- A schema change is a new numbered `.sqm` migration plus its snapshot in
  `data/src/commonMain/sqldelight/databases`. Never edit a released migration or snapshot. Add the released
  schema to `MigrationTest` with data in it.
- A change to the shape of a change record raises `sync_format_version`. Never change the record's form without it.
- What leaves the phone is change records, sealed, never the database: the whole log in a backup or an export, only the
  current rows (`currentCalendar`) when sharing.
- Passphrases and keys are never stored, logged or kept in saved state. The one exception is sharing's root key, stored
  only sealed by the phone's key store (`KeyLock`). Crypto comes from the platform (ADR 0025); never write your own.
