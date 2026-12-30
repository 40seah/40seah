# 0170. Whether a vest kavua missed in a pregnancy counts goes by each minhag's sefer

- Status: Accepted
- Date: 2026-12-30
- Amends: [0028](0028-chassidish-preset.md) (a date in the first three months of a pregnancy counts as a miss),
  [0168](0168-three-intervals-with-no-period-uproot-a-vest-kavua.md) and
  [0169](0169-the-sephardi-minhagim-count-ninety-days-of-a-pregnancy.md) (what they call inferred, where a sefer has
  now been found)

## Context

Only for 40seah. ADRs 0168 and 0169 called some points inferred, since no sefer had been found for them. The owner said
that laws as important as these are written somewhere, so the whole library was searched, and most of them were found.

The same pages showed a difference between the minhagim that the app did not have. In the first months of a pregnancy
vestos are still kept, but no period comes. In every minhag the app counted a vest kavua that passed then as missed, so
three such months uprooted one of a date before the birth. Bneh Beisecha 22:8 and Taharah Kehalachah 24:97 write so.
Shiurei Shevet Halevi 189:33 and Toras Hataharah p. כב write that it does not count, since women do not usually see
then.

## Decision

- **A new rule,** `vestos.kavua-missed-in-pregnancy`: such a miss counts toward uprooting (`COUNTS`), or it does not
  (`DOES_NOT_COUNT`). By the owner's rule each minhag follows its own sefer (ADR 0147):

  | Minhag | Value | Source |
  |---|---|---|
  | Chassidish | `COUNTS`, as before | BB 22:8 n. יח, pp. רפו to רפז |
  | Chabad | `COUNTS`, as before | TK 24:97, p. תרנג |
  | General Ashkenazi | `DOES_NOT_COUNT` | SSH 189:33, pp. קנא to קנב |
  | General Sephardi | `DOES_NOT_COUNT` | Toras Hataharah p. כב |
  | R. Mordechai Eliyahu | `DOES_NOT_COUNT` | It follows from DT pp. פג and פה |

  In the sefarim of R. Mordechai Willig and R. Ovadia Yosef nothing was found on it, so each takes his root's value.
- **She keeps the onah in every minhag.** Only whether its passing uproots the vest changes.
- **It is for every kind of vest kavua.** An interval passes at most once until her next period, so there it matters
  only when two periods came off it before.
- **The months go from the mikvah of her last period** until vestos stop, or until a birth or a miscarriage. Where that
  mikvah was not entered they go from the period itself, which is the stricter side.
- **What ADR 0168 inferred.** That a pregnancy does not uproot an interval is now from a sefer for General Ashkenazi and
  the Sephardi minhagim, and still inferred for Chabad. That Chabad's three intervals are three times as many onahs is
  from TK 24:47 and 24:62 together. That only the first of the three days needs a bedikah is still inferred. The Bach
  on the Tur 189, p. סג, writes that the other two are not kept, but no sefer was found that says it of the bedikah.
- **What ADR 0169 inferred.** That the ninety days go from the mikvah night is in Derech Bas Ami p. רצד for General
  Sephardi, and for R. Ovadia Yosef in Taharas Habayis 1, p. פז. That it is so with a vest kavua too, which R. Mordechai
  Eliyahu does not say, is in Derech Bas Ami p. רצט and Divrei David 1, p. קמג.

Every page is in its cell of `docs/presets/presets.md`. `VestRecord.missCountsOn` answers it and `KavuaFinder` reads it.
`KavuaTest` and the golden fixtures 160 and 161 test it.

## Consequences

- For General Ashkenazi and the Sephardi minhagim a vest kavua that the app dropped in a pregnancy is kept again after
  the months of nursing, or at once after a miscarriage, also from entries already saved. So `Engine.RULES_NUMBER` goes
  up to 18, a couple who share have to update both phones, and the release's notes have to say so.
- The texts of Mekoros no longer call these points the app's own reading, but for the ones still inferred.
