# zmanim: times and Hebrew dates, shared with the zmanim app

These rules add to the root AGENTS.md, which applies here too. Read each file below before you change a file here.

- @../docs/rules/shared-modules.md

`zmanim` has no Compose dependency, ever.

CI runs the full KosherJava comparison (`FORTYSEAH_ORACLE=full`) when code of `zmanim` or `Place.kt` changes. A
change to how a time is worked out names, in the pull request, the zmanim whose values moved and why.

A time is shown to the minute on its strict side, and only `Rounding.kt` rounds (ADR 0126). A new time says its side
where it is defined; whatever counts or compares takes the exact moment.

A number in this module is a named constant at the top level or in a companion or named object (0 and
1 may stay bare); `NamedNumbersTest` checks that (ADRs 0080, 0081). A halachic one gives its source, or says that
no sefer is cited yet.
