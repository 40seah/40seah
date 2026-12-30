# 0170. Whether a vest kavua missed in a pregnancy counts goes by each minhag's sefer

- Status: Accepted
- Date: 2026-12-30
- Amends: [0028](0028-chassidish-preset.md) (a date in the first three months of a pregnancy counts as a miss),
  [0168](0168-three-intervals-with-no-period-uproot-a-vest-kavua.md) and
  [0169](0169-the-sephardi-minhagim-count-ninety-days-of-a-pregnancy.md) (what they call inferred, where a sefer has
  now been found)

## Context

Only for 40seah. ADRs 0168 and 0169 called some points inferred, since no sefer had been found for them. The owner said
on 30 December 2026 that laws as important as these are written somewhere, so the whole library was searched, and most
of them were found.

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
  | R. Ovadia Yosef | `DOES_NOT_COUNT` | Avnei Shoham pp. רפג to רפד, with other Sephardi poskim |
  | R. Mordechai Willig | `DOES_NOT_COUNT` | It follows from Am Mordechai pp. קכו to קכז |
  | R. Mordechai Eliyahu | `DOES_NOT_COUNT` | It follows from DT pp. פג and פה |

  Am Mordechai does not speak of a pregnancy, but writes that months with no period at all do not uproot a vest kavua of
  a date. R. Ovadia Yosef's own sefarim do not rule on it. Avnei Shoham writes it of the Beis Yosef's shita, by which the
  Yalkut Yosef has her keep an interval (ADR 0172).
- **She keeps the onah in every minhag.** Only whether its passing uproots the vest changes. Since the rule is lechumra,
  one that passed with no bedikah still leaves the vest in doubt, with onah beinonis beside it, and starts the count of
  three again.
- **It is for every kind of vest kavua.** An interval passes once until her next period, so there it matters only when
  two periods came off it before, or where three of them are kept (ADR 0172). And it matters only until that period: in
  every minhag an interval is counted again from her first period after the pregnancy, or after the months of nursing
  where those hold it back, as before this record, also where three intervals had already passed before the pregnancy
  (Avnei Shoham p. רפג; DT p. פה).
- **The onah of the birth or the miscarriage itself** is still of the pregnancy.
- **The months go from the mikvah of her last period** until vestos stop, or until a birth or a miscarriage, also where
  the pregnancy itself was never entered. Where that mikvah was not entered, or bleeding with a mikvah of its own came
  after it, they go from the period itself, which is the stricter side. Bleeding in the two weeks before the entry was
  already in the pregnancy, and is not that period.
- **One answer to when she was with child.** The three intervals of ADR 0168 go by the same months, in every minhag. So
  they uproot no vest where she bled only days before the pregnancy, or its end, was entered, as Bneh Beisecha 22:8 has it.
- **What ADR 0168 inferred.** That a pregnancy does not uproot an interval is now from a sefer for General Ashkenazi and
  the Sephardi minhagim, and still inferred for Chabad. That Chabad's three intervals are three times as many onahs is
  from TK 24:47 and 24:62 together. That only the first of the three days needs a bedikah is in Peiros HaIlan
  189:15, p. קפב, since the other two are not kept.
- **What ADR 0169 inferred.** That the ninety days go from the mikvah night is in Derech Bas Ami p. רצד for General
  Sephardi, and for R. Ovadia Yosef in Taharas Habayis 1, p. פז. That it is so with a vest kavua too, which R. Mordechai
  Eliyahu does not say, is in Derech Bas Ami p. רצט and Divrei David 1, p. קמג.

Every page is in its cell of `docs/presets/presets.md`. `VestRecord.missCountsOn` answers it and `KavuaFinder` reads it.
`KavuaTest` and the golden fixtures 160 and 161 test it.

## Consequences

- For General Ashkenazi and the Sephardi minhagim a vest kavua that the app dropped in a pregnancy is kept again, also
  from entries already saved: one of a date or a weekday after the months of nursing, or at once after a miscarriage,
  and one of an interval from her next period after a miscarriage, or after a birth from the first one after those
  months.
- Where a period off a vest kavua is kept beside it (`STRAY_KEPT`), a vest that stands again also means no onah beinonis
  after such a period, as for any vest kavua. The app kept it while it took the vest as uprooted.
- In every minhag, Chassidish and Chabad too, three intervals with no period leave a vest kavua as it was where she bled
  only in the two weeks before the pregnancy was entered, or before a birth or a miscarriage where it was not.
- With R. Mordechai Eliyahu's minhag a first date after the 24 months that falls in a new pregnancy is not the one that
  decides whether her vest from before still stands: the next one is, which is inferred.
- With his minhag, too, an interval from before the pregnancy has to come on its day the first time it is counted after
  the 24 months, or it is uprooted, as his sefer writes of a date and of an interval alike (DT p. פה). The app asked that
  of a date alone.
- `Engine.RULES_NUMBER` goes up to 18, so a couple who share have to update both phones, and the release's notes have to
  say what changes in entries already saved.
- The texts of Mekoros call only the points still inferred the app's own reading.
