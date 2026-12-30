# 0100. Setup asks the minhag and shows how far along it is

- Status: Accepted, amended by [0101](0101-a-tour-plays-the-app-itself-once-on-every-phone.md), amended by [0102](0102-her-calendar-on-his-phone-read-only.md), amended by [0143](0143-minhagim-in-groups-and-a-general-ashkenazi-one.md), amended by [0161](0161-the-minhagim-open-by-group-and-a-switch-says-what-it-changes.md), amended by [0167](0167-a-plain-icon-on-the-phone-and-a-choice-of-seven.md)
- Date: 2026-12-25
- Amends: [0057](0057-first-run-welcome-and-shorter-setup.md),
  [0070](0070-close-for-a-task-back-for-a-place.md),
  [0093](0093-reminders-keep-coming-when-the-app-is-not-opened.md)

## Context

ADR 0057 made setup two questions, left the minhag to Settings and had no progress indicator. ADR 0093 added a third
question. Each question was a plain setting card, and the owner found setup bland. A phone kept Chassidish unless its
user found the Minhag card, though every count depends on it.

The owner decided on 25 December 2026 that setup looks like a current phone's, asks the minhag with a way to skip it,
and draws everything from the pieces Settings has, with nothing written a second time.

## Decision

- **One page for steps.** `StepPage`, in `design`, holds each question: a picture in one of Material's soft shapes, a
  large heading, the content, and the button always at the foot. It stands on the same `PageFrame` and `HeaderRow` as
  `CardPage`. The keyboard, a short window and large text take the
  picture's room.
- **A bar with a part for each question.** `AppModel.progress` gives a step's place among the questions this phone is
  asked. Welcome has no bar, nor has a question asked alone after an update. Material has no bar in parts, so
  `StepBar` is a row of its `LinearProgressIndicator`, each outlined so the empty parts show on the page.
- **The minhag is asked.** `SetupStep.MINHAG` comes after the language and before the city. It shows `MinhagChoices`,
  the notice and the presets the Minhag card shows. Skip and Continue both keep what is marked, Chassidish until she
  picks another. Custom can be picked, and its rules are set in Settings. Its number is 1, so a phone already set up is
  not asked. Only a question for every phone takes the next number, as ADR 0093 had every new one do.
- **The city answers with its times.** Once the city is known the page greets it and shows today's sunrise, sunset and
  nightfall there, in `DayTimes`, which the day card shows too. They come from the engine through `AppModel.day`. Change
  location opens the search over it, `SetupStep.ANOTHER_CITY`, a page and not a question, which Back closes.
- **A locked reminder is shown.** The reminders question shows what a locked phone shows, `LockedReminder`, so she sees
  before she allows them that they say nothing.
- **A double tap answers one question.** `rememberPastDoubleTap`, which `NoticeDialog` had, keeps a second tap on
  Continue, Skip or Back from passing the next page unseen. `AppModel.nextStep` and `stepBack` take the page's own
  step and do nothing once another is on screen, so a page still sliding away cannot pass it either.

## Consequences

- A new phone answers one more question, and may skip it.
- At the largest text a phone shows the question without its picture, so she sees what is asked before she passes it.
- The page for the calendar from another phone (ADR 0051) and the tour under Help (ADR 0096) can use `StepPage`.
- `CardPage` always has a title now; its body in the middle was only for Welcome.
- Tests: `StepPageTest`, `SetupQuestionsTest` and `TabsScreenshotTest.setupIsWholeInEveryWindow`.
