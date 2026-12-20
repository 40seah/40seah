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

## Consequences

Chassidish values move: `vestos.or-zarua-on-mikvah-night` from `ask-rav` to `kept`, and
`separation.day-31-on-mikvah-night` from `ask-rav` to `moves`; the new rules `separation.moved-onto-yom-tov` (`moves`)
and `vestos.day-31-alone` (`full-rules`) start at their chumra. For a Chassidish woman, mikvah night now moves off the
night of an Or Zarua onah and off the night of day 31, and past Yom Tov when a move lands on it; Shulchan Aruch moves
past Yom Tov too. Every change awaits the rav. The later groups of questions are recorded here as they are built.
