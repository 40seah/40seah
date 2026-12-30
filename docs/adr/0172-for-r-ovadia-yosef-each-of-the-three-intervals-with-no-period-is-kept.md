# 0172. For R. Ovadia Yosef each of the three intervals with no period is kept

- Status: Accepted
- Date: 2026-12-30
- Amends: [0168](0168-three-intervals-with-no-period-uproot-a-vest-kavua.md) (that the second and the third day are
  never kept)

## Context

Only for 40seah. A vest kavua of an interval is uprooted once three of them pass with no period (ADR 0168). On which of
the three days she separates is a dispute. By the Beis Yosef on 189:15 a day that was due counts as if she had seen on
it, so the next interval is counted from it: for one of 20 she keeps days 20, 39 and 58. By the Shach and most later
poskim she keeps only the first. ADR 0168 wrote that no minhag keeps the other two.

That was not so for R. Ovadia Yosef's. The Yalkut Yosef, letter 28, pp. תשיח to תשכ, rules by the Beis Yosef: "אבל לדידן
שקיבלנו הוראות מרן כך יש לה לחוש".

## Decision

- **A third option of `vestos.kavua-with-no-period`,** `THREE_KEPT_THEN_UPROOTED`, for R. Ovadia Yosef. It is no rule of
  its own, since it answers the same question.
- **General Sephardi stays as it was.** Its sefarim disagree: Toras Hataharah p. קטו keeps only the first, Avnei Shoham p.
  רפג and Yosef Tohar p. רמט write that Sephardim are strict. By the owner's rule the general preset takes the lenient
  side, and the preset of a posek who is strict overrides it (ADR 0162). R. Mordechai Eliyahu keeps only the
  first (Darchei Taharah p. עב).
- **Each of the three is an onah of the vest kavua in full.** It needs its bedikah, and its passing is one miss. A period on
  it is on the vest (Avnei Shoham p. רפד), so its own long interval sets nothing. Each passes with its own onah, so for a
  vest kavua of the night a period by day on the last of the three days comes after all of them passed.
- **The days are counted on only until she sees again.** A period off them after one or two passed leaves those counted,
  and no fourth day is kept. Both are inferred. For one from findings (ADR 0147's `FULL`) the next finding ends them too.
- **In a pregnancy she keeps them too,** until vestos stop, and they uproot nothing (ADR 0170). The Yalkut Yosef lets her
  keep only the first month's there where there is need. The app does not ask about it, and Mekoros says it.

`SetKavua.onahsAfter` gives the onahs, and `KavuaFinder` and `VestosProjection` read them. `KavuaTest` and the golden fixture
162 test it.

## Consequences

- With R. Ovadia Yosef's minhag a woman with a vest kavua of an interval sees two more onahs when no period comes, also
  from entries already saved. Nothing changes for the other minhagim.
- It goes out with ADR 0170, under the same `Engine.RULES_NUMBER`, 18.
