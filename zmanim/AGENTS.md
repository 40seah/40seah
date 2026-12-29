# zmanim: times, Hebrew dates and the minhag groups, for both apps

These rules add to the root AGENTS.md, which applies here too. Read each file below before you change a file here.

- @../docs/rules/shared-modules.md

`zmanim` has no Compose dependency, ever.

It is the zmanim app's calculator: whatever that app shows is worked out here, each question in one function. 40seah's
engine is built on it.

What 40seah counts by is here too: `TimeRules` with its nightfall and `Dawn`, and the onahs and bein hashmashos of
`HalachicClock`. Those are 40seah's halachic rules. Change one only as `docs/rules/40seah.md` and the `rule-change`
skill say, and raise `Engine.RULES_NUMBER` (`engine/AGENTS.md`).

The shitos of a zman that is shown are KosherKotlin's own, each under a key that never changes, since phones store it
(ADRs 0042, 0135). `LuachZman.shitos` are the common ones, of which 40seah offers a few (`OFFERED_SHITOS`, ADR 0144).
`LuachZman.library` and `TZEIS_SHITOS` have the rest too, with what the library warns of. The zmanim app's presets are
lists in `ZmanimPreset`, and 40seah's Chabad preset takes its times from the Baal HaTanya's there. A new preset of the
zmanim app is an entry of `ALL`, with its `Authority` where there is none yet and its name in three languages. Another
shita in a preset, or another time that an app starts with, needs its source and says in the pull request who will see
other times. `LibraryShitosTest`, `ZmanimPresetTest` and `KosherJavaOracleTest` check part of this.

`docker/dev.sh ci` runs the full KosherJava comparison (`FORTYSEAH_ORACLE=full`), and CI does when code
of `zmanim` or `Place.kt` changes. A change to how a time is worked out names, in the pull request, the zmanim whose
values moved and why.

A time is shown to the minute on its strict side, and only `Rounding.kt` rounds (ADR 0126). Netz to the
second is the one that is not rounded (ADR 0139). A new time says its side
where it is defined; whatever counts or compares takes the exact moment.

A number in this module is a named constant at the top level or in a companion or named object (0 and
1 may stay bare); `NamedNumbersTest` checks that (ADRs 0080, 0081). A halachic one gives its source, or says that
no sefer is cited yet.
