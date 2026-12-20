---
name: rule-change
description: "Add, change or remove a halachic rule or setting in 40seah's engine, or a preset's value. Use for any change to HalachicSettings, Presets, SettingsCodec.rules, TimelineCalculator's fixed rules or docs/presets/. Give it the rule, the value and its source; it stops without a source."
---

# Changing a halachic rule

Read `engine/AGENTS.md` and ADR 0041 first.

## 0. Stop unless you have a source

A sefer with siman and seif or page, or a ruling of the owner or the rav with its date. Without one, ask and stop.
Never fill a value in from memory or from another app.

## 1. Decide: setting or fixed

Read the rule's row in `docs/presets/presets.md`, every preset's cell. If anyone holds otherwise, it is a setting. If nobody
does, it may be fixed in code, with its source beside it: a number an option states goes on that option's enum
entry (`HaflagahKept.AT_MOST_THREE_SHORTER(shorter = 3)`), any other in `FixedRules`, read as `settings.fixed`
(ADR 0075). Never write the number in the calculator.

## 2. A setting touches all of these, in one change

| Where | What |
|---|---|
| `engine/.../rules/Settings.kt` | the field on its rule class, with no default; the option enum if new; `Presets`' start |
| `SettingsCodec.rules` | the key and its options. A new meaning gets a new key, never an old one |
| The engine | the behaviour, reading the setting |
| `docs/presets/presets.md` | the rule's row: a cell for every root preset, and for a child only where it differs or has its own source, each with the value (the option's name in code), who holds it and who holds otherwise |
| `docs/presets/<preset>.md` | written again from the table: `docker/dev.sh gradle :ui:presetDocs` |
| `ui/.../composeResources/values{,-he,-yi}/strings.xml` | `rule_<key>`, `option_<value>`, in all three |
| `engine/src/jvmTest/resources/fixtures/` | synthetic golden fixtures for each option that changes the result |
| Tests | `SettingsTest`; `PresetTableTest` and `PresetDocsTest` must pass |
| `docs/adr/` | a new record, through the `new-adr` skill |

A Chassidish value that changes also changes `SettingsTest.theChassidishDefaultsAreUnchangedByThisRelease`, and the
pull request says so at the top, with the source.

## 3. Check

- `docker/dev.sh quick` passes.
- The `review-halacha` skill, run in a fresh agent, finds nothing missing.
- The pull request lists each source for the rav and says the change needs the rav's review.
