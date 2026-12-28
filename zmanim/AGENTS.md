# zmanim: times and Hebrew dates, for both apps

These rules add to the root AGENTS.md, which applies here too. Read each file below before you change a file here.

- @../docs/rules/shared-modules.md

`zmanim` has no Compose dependency, ever.

It is the zmanim app's calculator: whatever that app shows is worked out here, each question in one function. 40seah's
engine is built on it. What only one app asks for never changes what the other gets.

A zman's shitos are KosherKotlin's own, each under a key that never changes, since phones store it (ADRs 0042, 0135).
`LuachZman.shitos` are the common ones, all that 40seah offers. `LuachZman.library` and `TZEIS_SHITOS` have the rest too,
with what the library warns of. The zmanim app's presets are lists in `ZmanimPreset`, a new one an entry of `ALL`. Another
shita in a preset, or another time that an app starts with, needs its source and says in the pull request who will see
other times. `LibraryShitosTest`, `ZmanimPresetTest` and `KosherJavaOracleTest` check part of this.

CI runs the full KosherJava comparison (`FORTYSEAH_ORACLE=full`) when code of `zmanim` or `Place.kt` changes. A
change to how a time is worked out names, in the pull request, the zmanim whose values moved and why.

A time is shown to the minute on its strict side, and only `Rounding.kt` rounds (ADR 0126). A new time says its side
where it is defined; whatever counts or compares takes the exact moment.

A number in this module is a named constant at the top level or in a companion or named object (0 and
1 may stay bare); `NamedNumbersTest` checks that (ADRs 0080, 0081). A halachic one gives its source, or says that
no sefer is cited yet.
