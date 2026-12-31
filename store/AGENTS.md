# store: the phone's database, for both apps

These rules add to the root AGENTS.md, which applies here too. Read each file below before you change a file here.

- @../docs/rules/shared-modules.md

The reasons are in docs/decisions/storage-and-privacy.md. `MigrationTest` (in `data`) and `verifyMigrations` check part
of this.

- Store only what the user entered. Never store anything that can be worked out again. The one result kept is the day an
  older version counted each entry for, which no newer one can work out.
- Times are Unix epoch milliseconds with an IANA time zone name. Never a fixed offset.
- Every write runs in one transaction that takes a new clock value, writes the row and, for a shared row, appends its
  change record. Never write a table outside that path, and never from more than one thread. A `putStart` row alone is
  older than any change, `Hlc.ZERO`, so that any other replaces it.
- What is kept in memory of the tables is a `kept` property, and what follows a save hangs on `onSaved`.
  Never count changes or clear a copy by hand. A copy that Compose watches in a module with no `revision`, as
  `LocationKeeper` has, is set in `onceCommitted`.
- What reaches past that path is `@StoreParts`. Only this module, `data` and the test-only `testkit` opt in
  (`SingleSourceTest`).
- A setting is a `Setting`: its key, and whether it is shared (logged, so it backs up and syncs) or a `PhoneSetting`
  (never logged, so it never leaves the phone). No record from outside sets a phone's own. A key never changes its scope
  once released: a row that a phone already has under it would win over the one sent to it. What has to change gets a
  new key.
- A schema change is a new numbered `.sqm` migration plus its snapshot in `src/commonMain/sqldelight/databases`. Never
  edit a released migration or snapshot. Add the released schema to `MigrationTest` with data in it.
- A change to the shape of a change record raises `SYNC_FORMAT_VERSION`. Never change the record's form without it, not
  even by an optional field: an older app drops a field it does not know when it saves the row again. Only a new key in
  an entry's `payload` needs none, as an older app keeps it. `replay` refuses every other number, an older one too, so
  the first raise has to teach it to read the files of before.
