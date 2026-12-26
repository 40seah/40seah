# 0086. Open rav questions take the stricter side

- Status: Accepted, amended by [0087](0087-her-ravs-answers-are-saved-beside-the-preset.md) and
  [0088](0088-the-bedikos-she-keeps-are-her-ravs-instruction.md), where a missing bedikah is raised only on a day she
  keeps, and by [0103](0103-the-app-speaks-of-the-seven-days-bedikos-only-when-asked.md),
  [0105](0105-kosherjava-3-1-is-the-zmanim-reference.md)
- Date: 2026-12-20
- Amends: [0017](0017-onah-settings-and-kavua-suggestions.md) (a vest kavua kept lechumra needs no acceptance),
  [0031](0031-booklet-rules-fixed-in-code.md) (a missing bedikah on day 1 or 7, and uprooting a vest kavua, become
  settings), [0041](0041-presets-as-layers-bneh-beisecha.md) (its decisions 2 and 5), [0042](0042-the-zmanim-table.md)
  (dawn is a preset's rule, not a row of the zmanim table), [0043](0043-moved-mikvah-night-on-shabbos-or-yom-tov.md),
  [0075](0075-halachic-numbers-are-named-outside-the-calculator.md) (the weekday threshold is a setting) and
  [0076](0076-the-next-30th-is-searched-until-found.md) (a vest kavua of the 30th past a month with no 30th is kept only
  lechumra)

## Context

The owner's rulings log lists the questions that wait on a rav. Until one is answered, the app ran on whatever value it
had, often the lenient one with a note. On 20 December 2026 the owner decided that every open question except the
dilug ones (1 to 6 and 23) and late entries (14) defaults to the chumra, as a setting the rav can change, with an "ask
your rav" notice, and that where Bneh Beisecha rules, the app follows it ("accept what BB rules").

## Decision

- **A preset's own posek.** Where a child preset's own posek rules on an open question, the preset follows him and its
  cell is not "awaiting the rav"; the point stays on the rav-question list (the owner, 20 December 2026). The roots keep
  their notice where Bneh Beisecha rules, as the decision below has it. So R. Ovadia Yosef's preset has no vest kavua
  while she nurses (question 19; TH 1, 2:8), R. Ovadia Yosef's and R. Mordechai Eliyahu's presets uproot a vest kavua
  only with a bedikah at its time (question 8; THK 16:9, DT p. ע), with no notice, and R. Ovadia Yosef's three bedikah
  findings set a vest kavua like any other (question 20; TH 1, 8:37), a new option `full`. R. Mordechai Eliyahu's vest
  for a bedikah only (DT pp. כז to כח) has no option and stays awaiting the rav. R. Ovadia Yosef's view that a kavua not
  uprooted keeps no onah beinonis beside it (TH 1, 2:6 note), where the app keeps it while a pass leaves the kavua in
  doubt, is noted for the rav in its cell, with no notice. A full vest kavua from findings is followed by periods too,
  like any other. Where a child's posek rules but the app has no option for it, the app keeps its stricter rule for the
  rav: R. Mordechai Eliyahu's long-cycles exemption that survives a pregnancy (DTH 7:95 Q&A לד; question 25, a notice)
  and, for Chabad, uprooting a vest kavua with a rav (KDT 8:11), where the app uproots it after three misses.
- **A setting, defaulting to the chumra.** Each question is a rule in `docs/presets/presets.md` (ADR 0083) whose
  default is its stricter side, with the lenient views as options, marked "awaiting the rav" with its question number.
- **One notice.** `RavQuestion` names each question, with its number in the log. Where a stricter default changes a
  result, the engine adds a `FlagKind.STRICTER_DEFAULT` flag carrying the question, from the entry that raises it (the
  hefsek for a mikvah night, the sighting for an onah), so it can be asked in time; ADR 0087 shows it and saves the
  rav's answer. A question with a rule is raised only for a preset whose cell leaves it to the rav; a notice only, with
  no rule, wherever it changes a result. None is raised where a night's other onahs would decide it anyway. Questions 26
  and 30 change times every day and raise none; they are on the questions page with the rest.
- **Mikvah night.** An Or Zarua onah on mikvah night is kept like its vest (question 9, BB 11:13), and the night of day
  31 like day 30 (question 10, BB 18:5 and 18:6): mikvah night moves, by the vest's setting. A mikvah night moved onto
  Yom Tov night moves past it (question 17, BB 18 n. יב), which amends 0043. Day 31 as her only day of onah beinonis
  keeps every rule of it (question 24). The note on the night of day 31 now comes only for day 31 itself, not for a day
  30 that stays.
- **A vest kavua kept lechumra.** Where a question asks whether a pattern sets a vest kavua at all, its stricter side is
  a kavua kept only lechumra (BB 10:9 n. יא): its onahs are kept, it cancels nothing (not onah beinonis, not the dates
  and intervals of other flows), it is kept with no acceptance, and three misses uproot it. Such kavuahs are: one of
  the 30th past a month with no 30th (question 12, ADR 0076), one from sightings in the 24 months after a birth while
  they are exempt (question 19, BB 22 s.k. יב, in the name of the Chazon Ish), and one from blood found on a bedikah
  three times on one date or interval (question 20, BB 10:7), whose intervals are counted between the findings and
  whose dates are met by a finding or a period. Any kind of pattern among these sightings or findings is kept so,
  with no acceptance, as it only adds onahs.
- **Uprooting needs a bedikah.** An onah of a vest kavua that passes with no period counts toward uprooting it only with
  a bedikah recorded during it (question 8, BB 11:9 n. יח); one after it is for the rav (n. כ). A pass without one
  raises the question, starts its count of misses again, and leaves the kavua in doubt: its onahs are kept, and onah
  beinonis beside them, and under `vestos.beside-kavua` kavua-only the other flows' own vestos too, until a period comes
  on it. An onah not over by the latest entry of any kind is taken as checked.
- **A weekday vest from three periods** (question 7, BB 30:1) is kept lechumra; at four it is offered as before, and
  once accepted takes the lechumra one's place. Where the haflagah of its weeks is set by itself, the lechumra one is
  kept beside it, as their onahs part after a period off the pattern. The thresholds of a dilug wait on the rav
  (questions 1 to 6 and 23) and are unchanged. Here and for blood on a bedikah (question 20) the app departs from BB,
  which sets a full vest at three, by keeping it only lechumra, as the owner decided; no sefer gives that, for the rav.
- **The bedikos of the seven days.** A bedikah counts for its day from sunrise, so one before sunrise, or at night,
  counts for none (question 15, noted where it was after dawn; the app had counted any of the calendar date before its
  sunset). The morning reminder and a bedikah saved for an earlier day are never before that start. The day after a day
  of the seven with no bedikah, Today says so: for day 1 or the last with none recorded she is asked whether she
  checked, and until she answers it is taken as done; for a day between, or one whose bedikah came too early or too
  late, she is to ask a rav. Her answer that she missed it is a `MISSED_BEDIKAH` entry: a missed day 1 starts the count
  a day later, a missed last day is made up by a day added after it and is no longer one of the seven, and mikvah night
  moves with it (question 16, BB 16:1 to 2). Shulchan Aruch's preset and its children start the seven days again after
  it instead, as SA 196:4 ("ואין להקל") and TH 2, 13:5 rule (for R. Mordechai Eliyahu inferred from DT pp. קלד to קלה,
  awaiting the rav); Chabad's does too, as the stricter side awaiting the rav, no Chabad sefer having been read on it. A
  day between day 1 and 7 with no bedikah has a note to ask a rav, until mikvah night, in the Chassidish preset (BB
  16:1, `separation.missed-middle-day`); the other presets' poskim have day 1 and day 7 enough bedieved, so they have
  none. The owner decided both on 20 December 2026, by his rule that a preset follows its own posek. Her answer is asked
  on Today (ADR 0087). A day 1 or last day whose recorded bedikos all count for no day, too early or after sunset, is
  missed the same way (`Cycle.countedAsMissed`) once the day is over, which the app knows from an entry made on a later
  Hebrew day, with a line on Today to ask the rav that stays until mikvah night and, for one before sunrise, question
  15's notice; it still shows on the week page: both questions on their stricter side (the owner's chumra rule, 20
  December 2026).
- **Onahs and times.** After a night onset the day onah before onah beinonis is kept too, with a notice (question 11,
  Taharas Yisrael 189:6 in BB 9 n. 10). Dawn is 19.8° (question 26); where the sun never gets so low, the earlier of
  16.1° and 90 minutes before sunrise, so never later than the old dawn. It is a rule set with the preset
  (`TimeRules.dawn`), not in the zmanim table, and the Zmanim page still shows the luach's dawns. A reminder bedikah
  after an onah of haflagah or yom hachodesh is asked for until the later of a day and the end of the second onah after
  it (question 30); only the reminder changes.
- **Notices only.** Where the app already takes the stricter side, or no side is stricter, a `STRICTER_DEFAULT` notice
  names the question and nothing else changes: the next 30th past more than one month without it (12), a sighting after
  sunset counted for the later day (13), mikvah night moved for a Tisha B'Av put off (18), a long-cycles exemption ended
  by a pregnancy, birth or miscarriage (25), a leap month counted in the 24 months after a birth, raised only where they
  reach a leap year's Adar, the first or second, as the app counts every halachic span in Hebrew months by the owner's
  rule, so only the leap month is open (28), and, for a visitor whose hefsek and mikvah night are on different sides,
  Yom Tov kept in Israel or abroad only near mikvah night (29). Questions 21, 22 and 27 need none: the shared numbers
  and times change nothing here, and the Chabad preset is built (ADR 0085). Question 31, travel, the owner decided apart
  (ADRs 0082, 0084): the stricter views of Kinyan Torah and Migdalos Merkachim are to become options later.

## Consequences

Chassidish values move: `vestos.or-zarua-on-mikvah-night` from `ask-rav` to `kept`, and
`separation.day-31-on-mikvah-night` from `ask-rav` to `kept`; the new rules `separation.moved-onto-yom-tov` (`moves`)
and `vestos.day-31-alone` (`full-rules`) start at their chumra. For a Chassidish woman, mikvah night now moves off the
night of an Or Zarua onah and off the night of day 31, and past Yom Tov when a move lands on it; Shulchan Aruch moves
past Yom Tov too. New rules start at their chumra in every root preset: `vestos.kavua-uprooting` (`needs-bedikah`),
`vestos.weekday-vest` (`three-periods`), `vestos.kavua-past-a-short-month` (`lechumra`), `vestos.kavua-within-24-months`
(`lechumra`) and `vestos.findings-set-a-vest` (`lechumra`; moot where blood on a bedikah is already a sighting). For a
Chassidish woman, a vest kavua stays in effect until three of its onahs pass, each with a bedikah during it, and while
one passes with none onah beinonis is kept beside it; a weekday vest is kept lechumra after three periods; a kavua of
the 30th past a short month, and patterns in the 24 months after a birth or of blood on a bedikah, add their onahs and
keep onah beinonis. Every change awaits the rav. `separation.bedikah-from` (`sunrise`) and
`separation.missed-bedikah-day` (`add-a-day`) are new too: a morning bedikah before sunrise no longer counts, a missing
day between now has a note, and a day 1 or 7 she says she missed moves mikvah night a day. `vestos.onah-before-beinonis`
moves for Chassidish from `never` to `after-night-onset`, and `time.dawn` (`degrees-19-8`) and
`vestos.reminder-bedikah-until` (`second-onah-or-a-day`) are new: after a night onset day 29's day onah is kept, and
mikvah night, a day onah from dawn and a bedikah from dawn go by the earlier dawn.

Known limits, for the rav and later work: the bedikah the app asks for after a vest kavua's onah comes once the onah has
ended, so by question 8 it does not count toward uprooting, and each such pass raises the question, as the owner chose
on 20 December 2026 to keep until the rav answers, rather than ask for it before the onah ends; a vest kavua's interval
from findings, kept lechumra, ends only by later findings; a day added for a missed bedikah is taken as mikvah night in
its time, even on Yom Tov or Friday night; question 16 is asked on Today rather than by a notice; a question with no
rule, a notice only, is listed while it is raised, which is up to 45 days after the entry that raised it, though the
onah it is about may come later; a bedikah from dawn, the lenient option of question 15 for a rav who answers so, counts
from the same earlier dawn, which for it is the lenient side of question 26; a day 1 or 7 whose bedikos all count for no
day is judged only once an entry is made on a later Hebrew day, so until then mikvah night follows the count as if it
were done; an entry after its sunset, a mikvah included, already counts; and two left for a follow-up: by R. Mordechai
Eliyahu's preset the first date after the 24 months needs three checked misses to uproot, not DT p. 94's one, and the
travel note marks onahs after her latest period that had already passed before she travelled.
