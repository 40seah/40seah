---
name: rule-change
description: "Add, change or remove a halachic rule or setting in 40seah's engine, or a preset's value. Use for any change to HalachicSettings, Presets, SettingsCodec.rules, the calculator's fixed rules, TimeRules or Dawn in zmanim, or docs/presets/. Give it the rule, the value and its source; it stops without a source."
---

# Changing a halachic rule

This is for what 40seah counts by, in `engine` and in `zmanim` (its nightfall, its dawns, the onahs and bein
hashmashos). For the shitos of a zman that is shown, or the zmanim app's presets, follow `zmanim/AGENTS.md` instead.

Read `docs/rules/40seah.md`, `engine/AGENTS.md` and `docs/decisions/minhagim.md` first.

## 0. Stop unless you have a source

A sefer with siman and seif or page, or a ruling of the owner or the rav with its date. Without one, ask and stop.
Never fill a value in from memory or from another app.

## 1. Decide: setting or fixed

Read the rule's row in `docs/presets/presets.md`, every preset's cell. If anyone holds otherwise, it is a setting,
unless the owner fixed it until it becomes one, marked so in its row. If
nobody does, it may be fixed in code, with its source beside it: a number an option states goes on that option's enum
entry (`HaflagahKept.AT_MOST_THREE_SHORTER(shorter = 3)`), any other in `FixedRules`, read as `settings.fixed`. Never write the number in the calculator.

## 2. A setting touches all of these, in one change

| Where | What |
|---|---|
| `engine/.../rules/Settings.kt` | the field on its rule class, with no default; the option enum if new |
| `SettingsCodec.rules` | the key and its options. A new meaning gets a new key, never an old one |
| The engine | the behaviour, reading the setting |
| `docs/presets/presets.md` | the row: a cell per root preset, value (the option's name in code) and who holds what |
| `docs/presets/<preset>.md` | written again from the table: `docker/dev.sh gradle :ui:presetDocs` |
| `ui/.../composeResources/values{,-he,-yi}/strings.xml` | `rule_<key>`, `option_<value>`, in all three; a `_short` one beside each too long for one line of the Custom list |
| `ui/.../composeResources/values{,-he}/mekoros.xml` | the rule's texts: `mekoros_<rule>_what`, `_<preset>` for each preset with a ruling of its own, with its sefer, page and a quote, and `_other`; `mekoros_minhag_<preset>` for a new preset. Reread every text of the rule, and of any rule beside it, for what it says the app does |
| `engine/src/jvmTest/resources/fixtures/` | synthetic golden fixtures for each option that changes the result |
| Tests | `SettingsTest`; `PresetTableTest` and `PresetDocsTest` must pass |
| `docs/decisions/` | its page, where the change alters what a page says, through the `record-decision` skill |

A Chassidish value that changes also changes `SettingsTest.theChassidishDefaultsAreUnchangedByThisRelease`, and the
pull request says so at the top, with the source.

## 3. Check

- `docker/dev.sh ci` passes.
- The `review-pr` skill's reviewers find nothing missing, `review-calculations` among them.
- The pull request lists each source. What the rav has to review goes to the owner privately, never in the repository
  or a pull request (`docs/rules/privacy.md`).
