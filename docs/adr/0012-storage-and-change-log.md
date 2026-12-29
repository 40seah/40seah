# 0012. Storage: four tables, a hybrid logical clock and a change log

- Status: Accepted; `elevation_m` is removed by [0031](0031-booklet-rules-fixed-in-code.md), amended by [0102](0102-her-calendar-on-his-phone-read-only.md), amended by [0107](0107-places-and-storage-in-modules-of-their-own.md), amended by [0117](0117-the-store-says-when-it-saved.md), amended by [0143](0143-minhagim-in-groups-and-a-general-ashkenazi-one.md)
- Date: 2026-12-12

## Context

M3 stores what the user enters (ADR 0003) in a form that can be backed up, restored, moved to a new phone and, after the MVP, shared between partners (ADR 0051). Phones' clocks can be wrong, and two phones can change the same row while apart.

## Decision

- SQLite through SQLDelight 2.4.1 in the shared `data` module, with four tables: `entries`, `settings`, `change_log` and `meta`.
- `entries` has the spec's columns: `id` (random UUID), `type`, `effective_epoch`, `lat`, `lng`, `place_label`, `tz_id`, `created_epoch`, `updated_epoch`, `hlc`, `device_id`, `author_role`, `payload` (JSON) and `deleted`. Two choices the spec left open:
  - Times are Unix epoch milliseconds.
  - `elevation_m` (default 0) is stored with the coordinates, because the "use elevation" zmanim setting needs it to recalculate an old entry the same way.
- A shailah's answer lives in `payload` as `outcome` (`continue` or `niddah`; absent means pending), next to an optional `note`. Changing an entry away from shailah drops the answer.
- `settings` holds one row per setting with a JSON value and a scope. Halachic rule keys (`SettingsCodec.names`) are `shared`; everything else is `device` and is never logged, so it never reaches a backup record or the other phone.
- Every write runs in one transaction that takes a new hybrid logical clock value, writes the row, appends a change record (table, row id, hlc, device id, the whole row as JSON) and saves the clock in `meta`. A write that changes nothing logs nothing, except a change of minhag, which logs the whole rule set under one clock value (ADR 0051).
- The clock value is text of fixed width (`001733000000000:00000`), so text order is clock order. It never goes backward on a phone and moves past any value it replays.
- Replaying records (`ChangeLog.apply`) is last-writer-wins per row: higher hlc, ties broken by device id. The result is the same in any order and when replayed twice, and a batch is all or nothing. Records in another `sync_format_version` are refused.
- Deleting sets `deleted`; "Recently deleted" lists those rows, newest first, and restore clears the flag. Rows are never purged, except a phone's unshared rows when a couple keeps only the other phone's calendar at pairing (ADR 0051).
- `meta` records `schema_version`, `sync_format_version`, a random `device_id` made on first open (it names no person) and the last clock value.
- Migrations: SQLDelight's `verifyMigrations` checks `.sqm` files against the schema snapshots in `data/src/commonMain/sqldelight/databases`, and `MigrationTest` migrates every released schema, frozen in test code, with data in it. Both run in `check` on Linux, and the test also runs on the iPhone simulator in CI.

## Consequences

- The change log grows with every edit. It is small (one short JSON row per change) and is not compacted in the MVP.
- An older app drops JSON fields it does not know when it rewrites a row. That is safe only because a format change raises `sync_format_version`, which stops sync and import until both apps are updated.
- Writes are not thread-safe on their own; the app makes them from one place.
