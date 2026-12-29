# 0154. An onah a trip made shorter goes by her minhag's sefer

- Status: Accepted
- Date: 2026-12-29
- Amends: [0082](0082-the-open-cycle-follows-where-she-is-now.md) and
  [0091](0091-one-location-and-every-entry-confirmed.md) (the caution on the seven clean days is to go, on Today and in
  the travel window), [0084](0084-a-vest-onah-after-travel-east-asks-a-rav.md) (what Shiurei Shevet HaLevi says, and
  the onah of the trip itself) and [0147](0147-each-minhag-follows-its-own-sefer.md) (the line on that onah, and the one
  on the seven clean days for General Sephardi and R. Ovadia Yosef)

## Context

Only for 40seah. After travel that makes an onah begin sooner, the app keeps it by the place where she is and says to
ask her rav (ADR 0084). ADR 0147 left that line for every minhag but R. Mordechai Eliyahu's, as the rulings need a
calculation the app lacks. On 28 December 2026 the owner decided to build them, each minhag by its own sefer, and for
Chassidish by Nitei Gavriel, as Bneh Beisecha sends her to a rav.

ADR 0084 counted Shiurei Shevet HaLevi among those who go only by where she is. It does give an onah sunrise and sunset
(184:2:1), but where a trip on the day of the vest made the onah short, it has her make up the hours (184:2:7), after
Shevet HaLevi 4:98:3, which ADR 0084 has right. On 29 December 2026 the sefarim of General Sephardi and R. Ovadia Yosef
were found to rule on the seven clean days too, where the table had said that no ruling was found.

## Decision

- **The onah of the trip,** by minhag:

  | Minhag | The onah | Source |
  |---|---|---|
  | General Ashkenazi, and R. Willig under it | Where the trip made it short, she keeps on into the next onah for as long as the difference in hours, to complete a whole one ("כשיעור הבדל השעות להשלים עונה שלמה") | SSH 184:2:7, p. שפ [50386:387], and p. יז [24]; Shevet HaLevi 4:98:3, p. קלב [106851:139] |
  | Chassidish | Until it has ended in both places | NG Niddah 85:7, p. תשמט [52834:205] |
  | General Sephardi | The same, whatever the vest | Minchas Shaul, p. רפח [629877:321], who names no limit; Divrei Benayahu 5, p. לו [148338:62], who quotes R. Ovadia Yosef with his limit |
  | R. Ovadia Yosef | The same; going east, only for a vest kavua | TH 1, 2:19 and its note, pp. קכז to קכט [655320:177 to 179]; YT 184:25, p. קיא [687329:115] |
  | R. Mordechai Eliyahu | Only by the place where she is, as now | DT p. פז [161506:96] |
  | Chabad | As now: by the place where she is, with the line that says to ask on every onah ADR 0084 marks | No clear ruling found |

- **General Sephardi takes no limit,** as in the plan the owner approved on 28 December 2026: the limit to a vest kavua
  is R. Ovadia Yosef's own. His pages speak of a vest, kavua or not, and do not name onah beinonis.
- **The two rules are not one.** Completing the hours adds nothing where the onah was not cut short; "ended in both
  places" does not ask whether it was.
- **Only the onah in which she travels gets longer,** as in the same plan. The sefarim in the table speak of that onah.
  The mark of ADR 0084 compares with the place of her latest period, so it is set on every onah until her next period:
  no onah is to be made longer by it. Every other onah goes by the place where she is. Migdalos Merkachim YD 35, p. קמד
  [28094:148], speaks of a later onah kept in another place, and has her keep an interval by both; the preset table has
  him as another view.
- **A trip is a trip,** by car as by plane, and it counts only where it changes the clock, as the owner decided on 20
  December 2026 (ADR 0084). No sefer found names a smallest distance or number of hours, or draws the line at a time
  zone, so none is to be added or cited for it.
- **The seven clean days go by the place where she is, for every minhag.** General Sephardi: Minchas Shaul, p. קנב
  [629877:185]. R. Ovadia Yosef: TH 2, 13:2 note, p. רצו [655321:324]. So the line that they end sooner goes for these
  two as well, by the rule of ADR 0147, and no minhag is left with it. It needs no new calculation. It is still to be
  taken out, as this record changes nothing in the app.
- **Until it is built** the app does what ADRs 0084 and 0147 say. The rows of `docs/presets/presets.md` say so, and give
  each minhag its own ruling beside it.

## Consequences

- Nothing the app does changes with this record.
- When it is built, the app has to remember the place she left and when. The onah of the trip then no longer has
  `RavLine.ONAH_BEGINS_SOONER`, but for Chabad. On every other onah this record leaves that line as ADRs 0084 and 0147
  have it.
- `RavLine.SEVEN_DAYS_END_SOONER` goes, with its flag, its caution, its texts and what the travel window says of it.
- ADR 0082 wanted the policy as a setting with the strict views as its options. That is still for later.
- A whole day lost at the date line is not part of this: some of the sefarim have her make it up, and the app does not
  do so yet.
