# 0088. The bedikos she keeps are her rav's instruction

- Status: Accepted
- Date: 2026-12-21
- Amends: [0026](0026-bedikah-check-offs-and-mikvah-night-moves.md), [0030](0030-two-bedikos-a-day-at-most.md),
  [0031](0031-booklet-rules-fixed-in-code.md) and [0086](0086-open-rav-questions-take-the-stricter-side.md)

## Context

The app took two bedikos on every day of the seven clean days as the plan (YD 196:4,
[0031](0031-booklet-rules-fixed-in-code.md)): two check-offs on Today, two reminders a day, a question about a day 1 or
7 with none recorded, and, under the Chassidish default, a note to ask a rav about any day between with none
([0086](0086-open-rav-questions-take-the-stricter-side.md)). A switch in Settings hid Today's check-offs
([0026](0026-bedikah-check-offs-and-mikvah-night-moves.md)) but changed nothing else, so a woman who does not record her
bedikos in the app was asked, and told to ask her rav, every day.

Several testers told the owner that their rav had them check on days 1, 4 and 7 only, because of sensitive skin.
That is a rav's instruction to one woman, not a ruling of a preset: no sefer we have prints it. The Shulchan Aruch has
two a day lechatchilah and day 1 and day 7 at least, "ואין להקל" (YD 196:4, pp. קסד and קסו), and so does every
preset's posek (KDT 4:11 to 12; TH 2, 13:5; DT p. קלה). The owner decided on 21 December 2026 that the bedikos of the
seven days are hers to set, day by day, with nothing ticked on a new phone and, for now, no gate on day 1 or day 7.
That choice is the owner's, for the rav, and is marked so in docs/presets/presets.md.

## Decision

- **A grid of the seven days.** The Bedikos card in Settings shows days 1 to 7, each with a Morning box and a Before
  sunset box (`CheckGrid`). It replaces the check-offs switch. She ticks the bedikos her rav told her to do.
- **Hers, not the preset's.** The ticks are `HalachicSettings.bedikos`, a `BedikahPlan` of `BedikahTime`s by day,
  stored in one shared row, `bedikos` (`SettingsRepository.bedikahPlan`), so they back up and sync like her rav's
  answers. No preset's value changes, but `separation.missed-bedikah-day` and `separation.missed-middle-day` now
  reach only a day she ticks; the "Bedikos in the seven days" row of docs/presets/presets.md says so.
- **A record, never a count.** Every bedikah she records counts exactly as before, ticked or not, and one that did
  not count keeps its note. The ticks decide only what the app reminds her of and asks about:
  - a ticked box is a check-off on Today and the week, and a reminder when bedikah reminders are on;
  - a day with nothing ticked has no check-off still to do, no reminder and no question; one she recorded on it still
    shows, to open and fix;
  - a ticked day with nothing recorded is asked about as before: day 1 or 7 asks her, a day between follows
    `separation.missed-middle-day`.
- **One place decides.** `Engine.missingBedikah` asks only about a day she keeps; `occasions` gives each
  `Occasion.BedikahDay` the times she keeps, and the snapshot gives each `SevenDay` its `times`. Today, the week and
  reminders read those, never the plan.
- **Old phones keep what they had.** With no row stored, she keeps every bedikah, as before. That holds where
  check-offs were switched off too: the switch only hid them, while reminders and questions went on, so its row
  (`bedikah-ticks-hidden`) is dropped (`SettingsRepository.dropTicksSwitch`) and nothing she relied on stops. A new
  phone, once its first run ends, is marked to keep none until she ticks one (`startsWithNone`, a row that never
  leaves the phone). Restoring a backup clears the mark, so her own history with no plan in it keeps every bedikah
  again, and a new phone's empty start never overrides a plan from her backup. A backup with no plan in it, from
  before this or from a phone where she never ticked one, so restores every one: the stricter side, which she can
  untick. A stored plan this version cannot read is read as every one too.
- **Words.** The afternoon bedikah is named "Before sunset" on the grid, Today and the week (`slot_before_sunset`),
  since one after sunset counts for the next day; the notification setting already says "Afternoon bedikah, before
  sunset".

## Consequences

- A woman who does not record her bedikos in the app is asked nothing about them. One who does ticks what her rav
  told her, and days 1, 4 and 7, or once a day, need no setting of their own.
- Tests: `SeparationTest.onlyADaySheKeepsABedikahOnIsAskedAboutButEveryRecordedOneCounts`,
  `RemindersTest.onlyTheBedikosSheKeepsAreReminded`,
  `SettingsRepositoryTest.theBedikosSheKeepsAreASharedRowAndANewPhoneStartsWithNone`,
  `AppModelTest.aNewPhoneKeepsNoBedikahUntilSheTicksOneAndHerYesFillsOneSheKeeps` and
  `LockAndExportTest.anExportOpensOnAnotherPhoneWithTheSamePassphrase`. The golden fixtures keep every bedikah, the
  engine's default; they have no field for the plan.
- For the rav: on a new phone a missed day 1 or 7 is not asked about, so the Chassidish `ADD_A_DAY` and the
  middle-day note are not raised, until she ticks those days. While she keeps none, the Notifications card says
  under the bedikah reminders that none is reminded or asked about (`notif_bedikos_none`).
- Left for a later release, as the owner asked: a gate or warning for days 1 and 7, a stricter reading of a ticked
  day with nothing recorded, the reminder switch on the Bedikos card, and retiring `separation.missed-middle-day`,
  which the grid makes redundant.
