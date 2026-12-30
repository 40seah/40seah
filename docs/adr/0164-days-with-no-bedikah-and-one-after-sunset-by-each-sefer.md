# 0164. Days with no bedikah, and a bedikah after sunset, go by each minhag's own sefer

- Status: Accepted
- Date: 2026-12-29
- Amends: [0086](0086-the-stricter-side-until-her-rav-answers.md) (that a day 7 missed starts the seven days again for
  Chabad and the Sephardi presets), [0162](0162-the-app-answers-for-each-minhag-and-leaves-no-rule-to-her-rav.md) (when
  a missed day 7 adds a day for Chassidish), [0074](0074-one-source-of-truth-for-every-calculation.md) (that a bedikah
  counts only before its day's sunset) and [0128](0128-the-app-asks-when-it-was.md) (that one checked off after sunset is
  saved at its usual time)

## Context

Only for 40seah. By the owner's rule each minhag follows its own sefer, also where it is the more lenient side (ADR
0147). The sefarim were read again on the page images for the texts of the Mekoros pages, and in three places on the
bedikos of the seven clean days the app was not as they rule. Each ruling, with its page, is in its cell of
`docs/presets/presets.md`.

## Decision

- **At most five days in a row may have no bedikah,** from one to the next: Chassidish (BB 16, Shaar Habayis s.k. ד*, p.
  קצח), Chabad (TK 17:11 to 12, pp. שח to שט), General Sephardi (Pischei Taharah pp. תפב to תפג; Toras Hataharah p.
  רסג) and with it R. Ovadia Yosef (THK 13:40, p. קצז). A new option of `separation.missed-bedikah-day`,
  `ADD_A_DAY_AT_MOST_5_DAYS_BETWEEN`: if she missed day 7 a day is added, and another if that one is missed too, while no
  more than five passed since a bedikah. Once more passed, the next day she checks is day 1 of seven new days.
  - For Chabad and the Sephardi presets this is more lenient: a missed day 7 started the seven days again whatever she
    did between.
  - For Chassidish it is stricter: a bedikah on any day between was enough.
- **General Ashkenazi stays as it was** (`ADD_A_DAY_IF_CHECKED_BETWEEN`). Shiurei Shevet Halevi 196:4 s.k. ח, p. רפה,
  brings the five days and says that later poskim do not follow it: day 7 is needed for itself. R. Mordechai Eliyahu
  keeps the answer of his own (ADR 0150).
- **A bedikah after sunset may count for the day that ended, after the fact.** A new rule,
  `separation.bedikah-after-sunset`:

  | Minhag | Value | Source |
  |---|---|---|
  | General Sephardi | From day 2 on, in bein hashmashos, 13.5 seasonal minutes after sunset (`COUNTS_FROM_DAY_2_FOR_13_AND_A_HALF_MINUTES`) | Pischei Taharah 196:5, p. תפ; Toras Hataharah pp. רנה, רסג |
  | R. Ovadia Yosef | On every day, up to about an hour after sunset (`COUNTS_FOR_AN_HOUR`) | THK 13:37, p. קצו; TH 2, p. שלא |
  | The others | Too late, as it was (`TOO_LATE`) | Their cells: a bedikah the count needs has to be before sunset. Where their sefarim are lenient after the fact it is on a condition: by a chacham's ruling (Chassidish), once she immersed or where there is need (Chabad), or where she would otherwise count again (General Ashkenazi, SSH 196:4 s.k. ט, who holds it is worth being stricter where only a day is lost). This rule goes by the day and the time alone, so it does not have them |

  - The bein hashmashos is the one a hefsek after sunset goes by (ADR 0150).
  - **Not on day 1 for General Sephardi.** Both sefarim are lenient on a day 7 where day 1 was checked in its time (pp.
    תפ, רסג). Toras Hataharah p. רנה brings from Igros Moshe that bein hashmashos does not serve for day 1 or day 7 if
    she did not check at all by day, and is left in doubt on day 7. R. Ovadia Yosef's ruling is on every day.
    `Timeline.firstDays` has each day that stood as day 1, also one she missed.
  - R. Ovadia Yosef writes "about an hour". It is a seasonal hour, as his minutes for the hefsek are seasonal (TH 2, p.
    רפז).
- **The deadline she is told stays sunset.** `bedikahDeadline`, the reminders and the usual time of a bedikah do not
  move. In the engine `bedikahEnd` alone works out until when one counts, and `BedikahDate.tooLate` was `afterSunset`.
  While a bedikah still counts, one she taps is saved at that moment and she is not asked when it was.
- **A day is raised as having no bedikah only once none can count for it,** and not from its sunset. The question then says
  the time until which one counted (`MissingBedikah.countedUntil`). In the same way a day whose bedikos all came too early
  or too late counts as missed only once her latest entry is after that time, or is a mikvah, which ends the days before
  it.
- **A bedikah that counts outweighs her answer that she missed the day,** in every minhag: she can answer, and check after
  all while it is still time.
- **A bedikah is of the day before only until the next day's may begin,** so in the far north, where the sun is back within
  the hour, none is taken from the new day.
- **Where her rav is to be asked each time about a missed bedikah,** the minhag's own answer stands until he answers,
  as it did for Chassidish.
- `HalachicClock.seasonalMinutesAfterSunset` takes the place of `threeQuartersOfAMilAfterSunset`, and the minutes stand
  on the options.

`SeparationTest`, `SephardiPresetsTest`, `BedikosCardTest` and the golden fixtures 42 and 150 to 157 test it.

## Consequences

- Some days come out differently for whoever has one of these presets, also from entries already saved, so
  `Engine.RULES_NUMBER` goes up to 16, and a couple who share have to update both phones. The release's notes have to
  say so.
- Which days had a bedikah is known only by what she recorded: one she did not record is as none, as ADR 0162 says.
