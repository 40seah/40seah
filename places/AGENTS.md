# places: a place, the city list and its search, shared with the zmanim app

These rules add to the root AGENTS.md, which applies here too. Read each file below before you change a file here.

- @../docs/rules/shared-modules.md

`places` has no Compose dependency, ever. The city list's file format is in docs/FILE-FORMATS.md.

A number in `Place.kt` is a named constant at the top level or in a companion or named object (0 and 1 may stay bare);
`NamedNumbersTest` checks that (ADR 0080).
