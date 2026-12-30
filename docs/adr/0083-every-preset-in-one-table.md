# 0083. Every preset's rulings live in one table

- Status: Accepted; amended by [0082](0082-the-open-cycle-follows-where-she-is-now.md) and
  [0087](0087-her-ravs-answers-are-saved-beside-the-preset.md), whose "left to her rav" in a cell was read by the app
  until [0163](0163-an-onah-after-a-trip-is-a-setting.md),
  and by [0122](0122-the-chabad-presets-own-times.md) (Chabad's nightfall and end of Shabbos are in code),
  and by [0158](0158-mekoros-has-a-page-for-each-halacha-and-minhag.md), whose "As the root" and "moot" are read too
- Date: 2026-12-20
- Amends: [0041](0041-presets-as-layers-bneh-beisecha.md) and [0044](0044-shulchan-aruch-and-sephardi-presets.md)

## Context

Each preset's values were written twice: in code (`Presets.chassidish`, `shulchanAruch`, and the children as its
`copy()` with overrides) and in one file per preset under `docs/presets/`, with its sources, where `PresetsDocTest`
checked that the two agreed. A ruling shared by several presets was written out in each file, a child's overrides were
marked by hand, and adding a preset such as Chabad meant a new block of code and a new file. The owner decided on 20
December 2026 that every preset's rulings live in one text table in the repository, which the app, Custom and the
docs all read, so that every ruling change shows as one reviewable line.

## Decision

- **One table.** `docs/presets/presets.md` holds every preset's rulings: a row per rule (a `###` heading with its key),
  a cell per preset (a bullet with its value, naming the option as the code does, then who holds it and who holds
  otherwise). Rows of rulings fixed in code, and each preset's notes and introduction, are there too, for their
  sources. A child preset (R. Ovadia Yosef, R. Mordechai Eliyahu) leaves out a cell its root gives; today each still
  has its own cell, with its own sources, for every rule.
- **The app reads it.** The engine's build copies the table in as `PRESET_TABLE` (the `writePresetTable` task), and
  `PresetTable.parse` reads it. `Presets.of` sets each rule from it, own cell or root's, and Custom starts from that.
  The rules, keys and options still come only from `SettingsCodec.rules`, and the calculations stay in the engine. Rule
  classes still have no defaults: `Presets` starts from a value with every rule at its first option, which the table
  then sets in full, since a root must give every rule. So a root missing a rule, which once failed to compile, now
  fails `PresetTableTest` and the app's start. The owner chose on 20 December 2026 to keep this start rather than rework
  every rule class to build its own part for now, and to clean it up as housekeeping later.
- **It is checked.** `PresetTable.parse` refuses a key, preset or option the code lacks, a cell that names no one
  option of its rule, a cell without its sources, and a root preset without a cell for a rule (`PresetTableTest`).
  The app parses the same table, so a table that slipped past the tests would stop it at once rather than load a
  wrong value.
- **The preset files are views.** `chassidish.md`, `shulchan-aruch.md`, `ovadia-yosef.md` and `mordechai-eliyahu.md`
  are written from the table by `docker/dev.sh gradle :ui:presetDocs` (`PresetDocs`), with **override** marked where
  a child's value differs from its root's. `PresetDocsTest` fails until they match. It replaces `PresetsDocTest`.

## Consequences

No preset's value changes: every preset encodes as before, and the Chassidish values still match
`SettingsTest.theChassidishDefaultsAreUnchangedByThisRelease`. The preset files keep every source and note; a few rows
now share one name across presets, and the hefsek's topic is "The hefsek and the seven days" in all. A new preset is a
`PresetId` entry, its name's strings and a column in the table. A new rule adds its row, with a cell for every root.
