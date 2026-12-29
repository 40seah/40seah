# 0087. Her rav's answers are saved beside the preset

- Status: Accepted; amended by [0091](0091-one-location-and-every-entry-confirmed.md),
  [0147](0147-each-minhag-follows-its-own-sefer.md),
  [0150](0150-the-rulings-that-needed-a-calculation-of-their-own.md) and
  [0162](0162-the-app-answers-for-each-minhag-and-leaves-no-rule-to-her-rav.md)
- Date: 2026-12-20
- Amends: [0083](0083-every-preset-in-one-table.md) and [0086](0086-the-stricter-side-until-her-rav-answers.md)

## Context

ADR 0086 made every question left to her rav take its stricter side, as a setting, with a `STRICTER_DEFAULT` notice.
Those notices had nowhere to show, and a woman whose rav answers had no way to save his answer short of making her own
Custom preset. The owner asked that each question have a popup and that the new settings not clutter Settings ("It
should be there just in case a custom needs it in the future", 20 December 2026), that an answer once saved not be
raised again, and that a rav who rules case by case can be asked each time.

## Decision

- **A question on its rule.** A rule whose default is left to her rav names its question (`Rule.question`, set in
  `SettingsCodec.rules`, the one list). `SettingsCodec.ruleFor` finds it. Such a rule is left off Custom's page and
  cannot be edited there; her rav's answer is the way to change it. A question with no rule, a notice only, has its own
  title (`rav_question_<key>`, through `ravQuestionTitle`).
- **His answers, apart from the preset.** `HalachicSettings.ravAnswers` maps a question to what he answered
  (`SettingsCodec.answersTo`): an option of its rule, `RAV_NOTED` for a notice, or `RAV_EACH_TIME` when he is to be
  asked each time. `SettingsCodec.withRavAnswers` applies them over whatever preset she has, named or Custom, and
  leaves out one that no longer fits, so its question is raised again. They are shared rows (`rav.<question>`), so they
  back up and sync like kavua decisions. `SettingsRepository.saveHalachic` stores rules by the answers it holds, so a
  rule he set is never written as Custom's own, and taking his answer back restores the preset.
- **A settled question is not raised.** The calculator drops the notices of every answered question but those asked each
  time (`settled`). `Status.ravQuestions` holds the rest up to now; a mark beside Today's status word
  (`TodayView.askRav`), "A question for your rav", opens the questions page (`CardKind.RAV`, also in Settings, Halacha),
  so it never takes the place of a line such as the hefsek's deadline or mikvah night (the owner's choice, 20 December
  2026). The page lists the questions raised now, then every other rule her preset leaves to her rav not yet answered,
  so any can be answered, then his answers; a notice only is listed when it is raised. Each opens a `ChoiceDialog` of
  what he may answer, the one in force marked. Each answer is taken back after `askFirst`; one that changed a rule is
  marked "Changed by your rav's answer" wherever the rule is shown.
- **Her answer about a missed bedikah.** Day 1 or 7 of the seven with no bedikah opens "Did you check?" from Today, from
  the day after until she answers. Yes saves a bedikah at that day's midday (`Snapshot.bedikahTimeOf`), which counts for
  it; no saves a `MISSED_BEDIKAH` entry, and the engine adds a day or starts again (ADR 0086). Either can be undone.

## Consequences

Notices from ADR 0086 now reach her. Custom's page loses the rules its base leaves to her rav: thirteen for Chassidish,
and for Shulchan Aruch its own set, which adds `separation.sighting-after-sunset` and `separation.tisha-bav-put-off`. A
value she set on one of them before this stays stored and in force, though it is no longer shown there, until her rav
answers that question, which clears it. The answer dialog does not yet explain each question at length; the questions
page and its strings are the place to add that. Her missed-bedikah answer is a new entry type, `missed_bedikah`; the
sync format stays 1, as an older app that meets one in a backup or from another phone refuses the whole batch as data
from a newer version and asks to be updated (`ChangeLog.readable`, ADR 0012), and changes nothing.
