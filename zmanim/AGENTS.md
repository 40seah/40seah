# zmanim: times, Hebrew dates and the city list, shared with a zmanim app

These rules add to the root AGENTS.md, which applies here too. Read each file below before you change a file here.

- @../docs/rules/shared-modules.md

`zmanim` has no Compose dependency, ever.

CI runs the full KosherJava comparison (`FORTYSEAH_ORACLE=full`) when code under `zmanim/**/time` changes. A
change to how a time is worked out names, in the pull request, the zmanim whose values moved and why.

A number in the time folder or `Place.kt` is a named constant at the top level or in a companion or named object (0 and
1 may stay bare); `NamedNumbersTest` checks that (ADRs 0080, 0081). A halachic one gives its source, or says that
no sefer is cited yet.
