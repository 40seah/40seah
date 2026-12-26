# 0103. The app speaks of the seven days' bedikos only when asked

- Status: Accepted
- Date: 2026-12-26
- Amends: [0015](0015-calendar-settings-first-run-and-reminders.md) (a reminder kind that starts off),
  [0086](0086-open-rav-questions-take-the-stricter-side.md) (the note about a day between) and
  [0088](0088-the-bedikos-she-keeps-are-her-ravs-instruction.md)

## Context

ADR 0088 let her tick the bedikos of the seven clean days the app keeps track of, and left for later a warning for days
1 and 7, the reminder switch on the same card, and retiring `separation.missed-middle-day`. A phone set up before it
kept every bedikah, so its owner was still reminded and asked every day.

On 26 December 2026 the owner decided that most women need no reminder of the bedikos and no question about them, so
the app says nothing about them until she turns that on. The owner also decided that a bedikah not recorded is only
said to be missing, not a question for her rav, and that no stored setting has to be carried over while the app is in
beta.

Day 1 and day 7 are required at least by the second view in YD 196:4 ("ויש אומרים ... ואין להקל"), KDT 4:11 to 12, TH
2, 13:5 and DT p. קלה; for Chassidish, BB 16:1 to 2 adds a day for a missed one. On a day between, bedieved none is
needed by the same sources; BB 16:1, as the rulings log reads it, sends it to a rav.

## Decision

- **Reminders is one switch, off on every phone.** It heads the Bedikos card (`BedikosChoices`). It is on while the
  `BedikahPlan` keeps any bedikah, so no second setting can disagree with the ticks. Turning it on ticks day 1 and day
  7, twice each (`BedikahPlan.START`), or, turned off and on again before she leaves the page, what she had ticked;
  unticking the last box turns it off. With no plan stored, or one that cannot be
  read, she keeps none (`SettingsRepository.bedikahPlan`), and the mark of a new phone is gone.
- **The ticks are what she wants to be reminded of.** ADR 0088 took them as what her rav told her, and its texts said
  so. The app now picks the first ones itself, so no text says that any more.
- **Off means nothing.** Today has no check-off, no question, no note of a day with none recorded and no "This week"
  (`Today.sevenDay` is null), and no notification comes. She can still record a bedikah, and it counts as before.
- **Days 1 and 7 are told, not forced.** Taking the last bedikah off day 1 or day 7 while another day keeps one
  (`BedikahPlan.leavesOutARequiredDay`) opens a window saying that both days require one, with Keep it ticked and
  Leave it out.
- **Notifications is a second switch under it,** shown only while Reminders is on, and off until turned on
  (`ReminderKind.startsOn`). It holds the morning time and the time before sunset, and leaves the Notifications card.
  The reminder of the bedikah after an onah is now of the kind Onah start, since it has nothing to do with the seven
  days. On a phone that shows another's calendar neither reminder comes, as before (ADR 0102).
- **`separation.missed-middle-day` is retired.** In every preset, a ticked day between with none recorded says only
  that none is recorded. This changes the Chassidish default, which had a note to ask a rav (BB 16:1), and is for the
  rav. It is fixed in code though BB 16:1 holds otherwise, by the exception of ADR 0082: the owner's decision until it
  becomes a setting. `separation.missed-bedikah-day` stays for day 1 and day 7. A ticked day 1 or 7 with none
  recorded still says "ask your rav" only where that setting does, picked in Custom or saved as her rav's answer to
  rulings-log question 16.
- **A recorded bedikah that does not count is noted,** on every day, in every preset and with Reminders off, since on
  day 1 or 7 it moves mikvah night. On a day between only Chassidish noted it before. It ends in "ask your rav" only
  where the count needs that day's bedikah (`Cycle.countNeedsBedikah`, `MissingBedikah.forRav`), and only there is a
  bedikah before sunrise an open question.

## Consequences

- Whoever ticked days herself keeps them. A phone that had every bedikah by default, and one that never ticked any, now
  has none. The bedikah notifications start off on every phone, under a new stored name, since the old one also covered
  the bedikah after an onah, which now goes by Onah start whichever way that is set: the
  switch says so. What's new in 0.1.4 says to check the bedikah reminders.
- Turning Reminders off turns its notifications off too (`AppModel.notificationPrefs`), so a switch not shown never
  counts as a reminder that is on. Once she leaves the page, the ticks she had are gone too.
- A row stored for the retired setting is ignored. The version of the app's answers goes up, `Engine.RULES_NUMBER`.
- For the rav: with Reminders off, a day 1 or 7 with none recorded is not asked about, so `ADD_A_DAY` and `RECOUNT` are
  reached only by a recorded bedikah that did not count, or by an earlier answer that she missed it. Also for the rav:
  the app itself offers days 1 and 7, and lets her leave one out, where ADR 0088 left the days to her rav.
- The tests: `BedikosCardTest` for the card, `SeparationTest` for what is asked, noted or for the rav, `SnapshotTest`
  for Today, `RemindersTest` for the notifications, and fixture 54 for a bedikah before sunrise on a day between.
