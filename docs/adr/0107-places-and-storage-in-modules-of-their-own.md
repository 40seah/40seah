# 0107. Places and storage in modules of their own

- Status: Accepted, amended by [0110](0110-location-and-phone-services-in-the-shared-modules.md),
  amended by [0112](0112-the-month-calendar-in-a-module-of-its-own.md),
  amended by [0159](0159-the-checks-run-before-a-push-and-shared-fixtures-stand-alone.md)
- Date: 2026-12-26
- Amends: [0012](0012-storage-and-change-log.md),
  [0013](0013-place-lookup-and-city-list.md), [0039](0039-shared-modules-for-a-zmanim-app.md),
  [0102](0102-her-calendar-on-his-phone-read-only.md)

## Context

A zmanim app is to be built on 40seah's shared modules (ADR 0039). It also needs a database for its settings, and that
was inside `:data`, with the entries and sharing. The city list and its search were inside `:zmanim`. The shared modules
still had 40seah's package names, so two modules could hold the same package. The settings a phone keeps for itself
were named by text keys written in five places, and `SettingsRepository.scopeOf` took any key it did not know for one of
them, so a mistyped key compiled.

The owner decided on 26 December 2026 that both apps use the same storage, with no new storage interface, that finding a
place is a module of its own, and that this comes first, in one change that alters nothing on screen or in what is
stored.

## Decision

- **`:places`** holds a place, the city list's file and its search. `:zmanim` depends on it. The location page stays in
  `:zmanim-ui` (ADR 0106).
- **`:store`** holds the database: the file, the tables with their migrations and snapshots, the drivers, the clock, the
  change log and the settings. `Store` is the database and `StoredSettings` its settings. It depends on `:zmanim`, whose
  luach list it keeps, and holds no niddah rule. The tables are the same for both apps, each with a file of its own; the
  zmanim app leaves `entries` empty. Its only niddah words are in `2.sqm`, a released migration, which never changes.
- **`:data`** keeps what is 40seah's: `LocalStore` is a `Store` with the entries and what sharing keeps, and
  `SettingsRepository` is a `StoredSettings` with her minhag. Reading records from outside (`replay`), export and
  sharing stay there.
- **The store's raw parts are `@StoreParts`,** which only `:store`, `:data` and the test-only `:testkit` opt in to
  (`SingleSourceTest`). They were `internal` before, and a second module now needs them. Every other module saves
  through the settings and the entries, which log the change.
- **A setting is a `Setting`,** its key with where it may go, and no longer a text. A `PhoneSetting` never leaves the
  phone. 40seah's are listed once, in `PhoneSettings.kt`: `Flag` for switches, `PhoneValue` for the rest. The calendar's
  are `CalendarSetting`, which only `:data` can make: a shared scope is one of the `@StoreParts`. `PhoneSettingsTest`
  fails when a released key changes or two settings share one.
- **Each module's packages are its own,** and begin with its name: `app.fortyseah.zmanim`, `app.fortyseah.places`,
  `app.fortyseah.store`, `app.fortyseah.design`, `app.fortyseah.zmanim.ui`, `app.fortyseah.diagnostics` and
  `app.fortyseah.screenkit`. `SharedModulesTest` fails when one does not, or is in two modules.

## Consequences

- Nothing changes for users. The database's file name, tables, keys and sync format are as they were, and
  `MigrationTest` opens the released versions as before.
- A branch from before this change has to update its imports.
- The location logic, what an app asks of the phone (`Platform`) and the month calendar are still 40seah's. They are to
  be shared in later changes.
