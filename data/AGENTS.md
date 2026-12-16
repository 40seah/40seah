# data: storage, backup and sync

These rules add to the root AGENTS.md, which applies here too.

Source: ADRs 0003, 0012, 0016, 0051, PRIVACY.md. `MigrationTest` and `verifyMigrations` check part of this.

- Store only what the user entered. Never store anything the engine can work out again.
- Times are Unix epoch milliseconds with an IANA time zone name. Never a fixed offset.
- Every write runs in one transaction that takes a new clock value, writes the row and appends its change record.
  Never write a table outside that path, and never from more than one thread.
- Halachic rule keys are `shared` and logged. Everything else is `device` and never logged, so it never leaves the
  phone (lock, discreet wording, last place, notification preferences).
- Delete sets `deleted`; rows are never purged, except as ADR 0051 says at pairing.
- A schema change is a new numbered `.sqm` migration plus its snapshot in
  `data/src/commonMain/sqldelight/databases`. Never edit a released migration or snapshot. Add the released
  schema to `MigrationTest` with data in it.
- A change to the shape of a change record raises `sync_format_version`. Never change the record's form without it.
- What leaves the phone is the change log, sealed, never the database. Passphrases and keys are never stored,
  logged or kept in saved state. Crypto comes from the platform (ADR 0025); never write your own.
