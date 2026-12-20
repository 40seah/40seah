# 0086. Open rav questions take the stricter side

- Status: Accepted
- Date: 2026-12-20
- Amends: [0043](0043-moved-mikvah-night-on-shabbos-or-yom-tov.md)

## Context

The owner's rulings log lists the questions that wait on a rav. Until one is answered, the app ran on whatever value it
had, often the lenient one with a note. On 20 December 2026 the owner decided that every open question except the
dilug ones (1 to 6 and 23) and late entries (14) defaults to the chumra, as a setting the rav can change, with an "ask
your rav" notice, and that where Bneh Beisecha rules, the app follows it ("accept what BB rules").

## Decision

- **A setting, defaulting to the chumra.** Each question is a rule in `docs/presets/presets.md` (ADR 0083) whose
  default is its stricter side, with the lenient views as options, marked "awaiting the rav" with its question number.
- **One notice.** `RavQuestion` names each question by its number in the log. Where a stricter default changes a
  result, the engine adds a `FlagKind.STRICTER_DEFAULT` flag carrying the question, for the shared popup to show.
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
  three times on one date or interval (question 20, BB 10:7), followed from the findings alone.
- **Uprooting needs a bedikah.** An onah of a vest kavua that passes with no period counts toward uprooting it only
  with a bedikah recorded during it (question 8, BB 11:9 n. יח). Each pass without one is a notice asking whether she
  checked.
- **A weekday vest from three periods** (question 7, BB 30:1), offered as before. The thresholds of a dilug wait on
  the rav (questions 1 to 6 and 23) and are unchanged.

## Consequences

Chassidish values move: `vestos.or-zarua-on-mikvah-night` from `ask-rav` to `kept`, and
`separation.day-31-on-mikvah-night` from `ask-rav` to `moves`; the new rules `separation.moved-onto-yom-tov` (`moves`)
and `vestos.day-31-alone` (`full-rules`) start at their chumra. For a Chassidish woman, mikvah night now moves off the
night of an Or Zarua onah and off the night of day 31, and past Yom Tov when a move lands on it; Shulchan Aruch moves
past Yom Tov too. New rules start at their chumra in every preset: `vestos.kavua-uprooting` (`needs-bedikah`),
`vestos.weekday-vest` (`three-periods`), `vestos.kavua-past-a-short-month` (`lechumra`),
`vestos.kavua-within-24-months` (`lechumra`) and `vestos.findings-set-a-vest` (`lechumra`; moot where blood on a
bedikah is already a sighting). For a Chassidish woman, a vest kavua stays in effect until three of its onahs pass,
each with a bedikah; a weekday vest is offered after three periods; a kavua of the 30th past a short month, and
patterns in the 24 months after a birth or of blood on a bedikah, add their onahs and keep onah beinonis. Every change
awaits the rav. The later groups of questions are recorded here as they are built.
