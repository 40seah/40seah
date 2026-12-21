# 0087. Her rav's answers are saved beside the preset

- Status: Accepted
- Date: 2026-12-21
- Amends: [0086](0086-open-rav-questions-take-the-stricter-side.md)

## Context

ADR 0086 made every open rav question take its stricter side, as a setting, with a `STRICTER_DEFAULT` notice. Those
notices had nowhere to show, and a woman whose rav answers had no way to save his answer short of making her own
Custom preset. The owner asked that each question have a popup and that the new settings not clutter Settings ("It
should be there just in case a custom needs it in the future", 20 December 2026).

## Decision

- **A question on its rule.** A rule whose default awaits the rav names its question (`Rule.question`, set in
  `SettingsCodec.rules`, the one list). `SettingsCodec.ruleFor` finds it. Such a rule is left off Custom's page and
  cannot be edited there; her rav's answer is the only way to change it. A question with no rule, a notice only, has
  its own title (`rav_question_<key>`, through `ravQuestionTitle`).
- **His answers, apart from the preset.** `HalachicSettings.ravAnswers` maps a question to an option of its rule, or
  to `RAV_NOTED` for a notice he answered. `SettingsCodec.withRavAnswers` applies them over whatever preset she has,
  named or Custom; an answer that no longer fits is left. They are shared rows (`rav.<question>`), so they back up and
  sync like kavua decisions, and `SettingsCodec.rows` never stores an answered rule as Custom's own, so taking an
  answer back restores the preset.
- **A question answered is not raised.** The calculator drops the notices of answered questions. `Status.ravQuestions`
  holds the rest around now; Today's last line says "A question for your rav" (`StatusLine.AskRav`) and opens the
  questions page (`CardKind.RAV`, also in Settings, Halacha). Each open question opens a `ChoiceDialog` of its rule's
  options, the stricter one first marked, or "As the app does it" for a notice. Each answer is listed with "Changed by
  your rav's answer" and taken back after `askFirst`; a rule her rav set is marked so wherever it is shown.
- **Her answer about a missed bedikah.** Day 1 or 7 of the seven with no bedikah opens "Did you check?" from Today: yes
  saves that day's bedikah; no saves a `MISSED_BEDIKAH` entry, and the engine adds a day or starts again (ADR 0086).

## Consequences

Notices from groups 1 to 5 of ADR 0086 now reach her. Custom's page loses the sixteen rules that await the rav, among them the older `separation.sighting-after-sunset` and `separation.tisha-bav-put-off` (questions 13 and 18); a
value she set on one of them before this stays stored and in force, though it is no longer shown there. The answer
dialog does not yet explain each question at length; the questions page and its strings are the place to add that.
