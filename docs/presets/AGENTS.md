# docs/presets: every preset's rulings

These rules add to the root AGENTS.md, which applies here too. Read each file below before you change a file here.

- @../rules/40seah.md
- @../../engine/AGENTS.md

`presets.md` is the one table of every preset's rulings: a row per rule, a cell per preset, each with its value and
who holds what (ADR 0083). The app reads its presets from it, and `PresetTableTest` refuses a key, preset or option
the code lacks, or a root preset without a cell for a rule. The other files here are written from it by
`docker/dev.sh gradle :ui:presetDocs`; never edit them by hand (`PresetDocsTest`). Change the table only with the
`rule-change` skill.
