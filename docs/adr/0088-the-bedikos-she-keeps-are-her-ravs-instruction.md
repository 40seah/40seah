# 0088. The bedikos she keeps are her rav's instruction

- Status: Accepted
- Date: 2026-12-21
- Amends: [0026](0026-bedikah-check-offs-and-mikvah-night-moves.md) and [0031](0031-booklet-rules-fixed-in-code.md)

## Context

The app took two bedikos on every day of the seven clean days as the plan (YD 196:4,
[0031](0031-booklet-rules-fixed-in-code.md)): two check-offs on Today, two reminders a day, a question about a day 1 or
7 with none recorded, and, under the Chassidish default, a note to ask a rav about any day between with none
([0086](0086-open-rav-questions-take-the-stricter-side.md)). A switch in Settings hid Today's check-offs
([0026](0026-bedikah-check-offs-and-mikvah-night-moves.md)) but changed nothing else, so a woman who does not record her
bedikos in the app was asked, and told to ask her rav, every day.

Several testers told the owner that their rav had them check on days 1, 4 and 7 only, because of sensitive skin.
That is a rav's instruction to one woman, not a ruling of a preset: no sefer we have prints it. The poskim lower the
number when there is a need, and the rav decides how (see [0030](0030-two-bedikos-a-day-at-most.md)). The owner
decided on 21 December 2026 that the bedikos of the seven days are hers to set, day by day, with nothing ticked on a
new phone and no gate on any day.

## Decision

- **A grid of the seven days.** The Bedikos card in Settings shows days 1 to 7, each with a Morning box and a Before
  sunset box (`CheckGrid`). It replaces the check-offs switch. She ticks the bedikos her rav told her to do.
- **Hers, not the preset's.** The ticks are `HalachicSettings.bedikos`, a `BedikahPlan` of `BedikahTime`s by day,
  stored in one shared row, `bedikos` (`SettingsRepository.bedikahPlan`), so they back up and sync like her rav's
  answers. No preset and no rule in docs/presets changes.
- **A record, never a count.** Every bedikah she records counts exactly as before, ticked or not, and one that did
  not count keeps its note. The ticks decide only what the app reminds her of and asks about:
  - a ticked box is a check-off on Today and the week, and a reminder when bedikah reminders are on;
  - a day with nothing ticked has no check-off, no reminder and no question;
  - a ticked day with nothing recorded is asked about as before: day 1 or 7 asks her, a day between follows
    `separation.missed-middle-day`.
- **One place decides.** `Engine.missingBedikah` asks only about a day she keeps; `occasions` gives each
  `Occasion.BedikahDay` the times she keeps, and the snapshot gives each `SevenDay` its `times`. Today, the week and
  reminders read those, never the plan.
- **Old phones keep what they had.** With no row stored, she keeps every bedikah, as before. A phone whose check-offs
  were switched off keeps none, and that switch's row (`bedikah-ticks-hidden`) goes
  (`SettingsRepository.replaceTicksSwitch`). A new phone stores none when its first run ends.
- **Words.** The afternoon bedikah is named "Before sunset" everywhere (`slot_before_sunset`), since one after sunset
  counts for the next day.

## Consequences

- A woman who does not record her bedikos in the app is asked nothing about them. One who does ticks what her rav
  told her, and days 1, 4 and 7, or once a day, need no setting of their own.
- Tests: `SeparationTest.onlyADaySheKeepsABedikahOnIsAskedAboutButEveryRecordedOneCounts`,
  `RemindersTest.onlyTheBedikosSheKeepsAreReminded`,
  `SettingsRepositoryTest.theBedikosSheKeepsAreASharedRowAndTheOldSwitchBecomesThem` and
  `AppModelTest.aNewPhoneKeepsNoBedikahUntilSheTicksOneAndHerYesFillsOneSheKeeps`.
- Left for a later release, as the owner asked: a gate or warning for days 1 and 7, a stricter reading of a ticked
  day with nothing recorded, the reminder switch on the Bedikos card, and retiring `separation.missed-middle-day`,
  which the grid makes redundant.
