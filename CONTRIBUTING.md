# Contributing to 40seah

Thank you for helping. 40seah is a free community app, and it handles some of the most private data a couple has,
so the bar for privacy and correctness is high.

> **Hard rule: no boilerplate, always DRY.** No pull request merges with a repeated block, a pasted-and-edited
> copy, a hand-built version of a shared piece, a wrapper that adds nothing, or an unused import. Every review
> finding of this kind is fixed in the same pull request, never kept "on purpose" or left for later. Look for a
> shared helper before writing code, and when code you touch could share one with existing code, extract it and
> move both onto it. `UnusedImportsTest` and `DesignRulesTest` check part of this; reviewers check the rest.

## Before you start

- **Contributor license agreement.** Every contribution needs a signed contributor license agreement (CLA) before
  it can be merged. The CLA text and the bot that collects signatures will be set up before the first outside
  pull request is accepted.
- **Halachic rules** change only with a source and with test cases. Every rule is a setting with a default; a
  change to a default needs review by the project's rav.
- **Speed tests** measure CPU time with `fastestCpuTime` (in `engine/src/jvmTest`), never wall-clock time or a
  fixed number of samples: CI runs many Gradle tasks at once, which only ever slows a run down, so the test passes
  as soon as one run fits the budget and fails only when none does. Budgets go through `scaledBudget`, which
  scales them by how much slower the machine runs a fixed reference workload than the machine the budgets were
  set on, so a slower CI runner does not fail them while a real slowdown in the code still does. Other tests
  never depend on timing: they take the time from a fixed clock.
- Open an issue first for anything larger than a small fix, so the approach can be agreed before you write code.

## Workflow

1. Branch from `develop` and open your pull request against `develop`. Nothing is pushed or merged to `main`
   except releases.
2. Turn on the pre-push hook once per clone: `git config core.hooksPath .githooks`. Before each push it runs
   `./gradlew quick`: ktlint and every test that runs on the JVM (the engine, storage, place lookup and shared
   screens). With a warm Gradle daemon that takes seconds, and only for the modules you changed.
   `./gradlew ktlintFormat` fixes most style problems. `./gradlew check` adds Android lint and the license
   check.
3. CI is the gate, and it stays short by not repeating work (see "What runs where" below). Push a finished piece
   of work in one push: every push to a branch starts a run and cancels the one before it.
4. Record any decision that affects the architecture, privacy or rules as a new file in `docs/adr/`.

## What runs where

| Check | Before a push (`quick`) | CI, every push | CI, merges to develop and nightly |
| --- | --- | --- | --- |
| ktlint | yes | yes | yes |
| JVM tests (engine, data, location, ui, city list tool) | yes | yes | yes |
| KosherJava comparison | sample | sample, full when zmanim code changes | full nightly |
| Database migration check | yes | yes | yes |
| Android lint, license check | | yes | yes |
| Debug app build, iOS code compiles | | yes | yes |
| Release build with R8 | | | yes |
| iOS simulator tests and the iPhone app (macOS) | | when iOS-specific code changes | yes |

CI keeps two caches that every branch reads and writes: downloads (Gradle, libraries, Kotlin/Native) and Gradle's
build cache. A module whose inputs did not change is not compiled, linted or tested again, so a run costs about
what the change touches. Each run lists its slowest tasks and tests in the job summary; if a test shows up there
for no good reason, make it faster or move it to the nightly run.

## One design

Every screen is built from the same pieces, so screens cannot drift apart.

- **Distances, corners and fixed sizes** come from `Space`, `Corner` and `Sizes` in `ui/.../theme/Tokens.kt`;
  text sizes from `MaterialTheme.typography`; colors from `LocalPalette`. A screen never writes a number of dp or
  sp. A new value goes in `Tokens.kt`, once, with a line on what it is for.
- **Lists** are `Section`s of `ListRow`s (or rows built on `RowFrame`) from `ui/.../parts/Lists.kt`: a heading over
  a rounded card, a hairline between rows, an icon tile, the value and a chevron at the end. A screen never draws
  its own divider or card.
- **Icons** are `LineIcon`s, drawn on one grid with one stroke (`ui/.../theme/LineIcon.kt`).
- `DesignRulesTest` fails on a number of dp, sp or em, a divider or a corner of a screen's own. Drawings, whose
  numbers are their geometry, are listed there; screens not moved yet are listed with their count, which only
  goes down.

## Shared helpers before boilerplate

Keep the code DRY: one piece of knowledge lives in one place.

- **Look before you write.** Before adding a dialog, a formatter, a settings accessor, a conversion or a test
  fixture, search for one that already does it (the list below is the starting point) and use it.
- **The second copy is the signal.** When you are about to write the same few lines a second time, move them into
  a helper and call it from both places, in the same pull request. Do not leave the copy for later.
- **Put the helper where both callers can reach it,** at the lowest module that makes sense (`engine` before
  `data` before `ui`), and give it a name that says what it is for.
- **Lists that must stay in step are one list.** If adding a rule, a setting or a type means editing several
  `when` blocks or tables, carry the data on one definition instead.
- **Not every likeness is duplication.** Two things that look alike but change for different reasons stay
  separate; do not add a parameter or a layer for a caller that does not exist yet.
- **Keep the list below current.** A pull request that adds a helper others should use adds a line here.

Helpers to reach for first:

| For | Use | Where |
| --- | --- | --- |
| Distances, corners and sizes; a pill's round ends | `Space`, `Corner`, `Sizes`, `PillShape` | `ui/.../theme/Tokens.kt` |
| Lists: a titled card of rows, a card of rows of your own (with hairlines between), a row, a tab's page title | `Section`, `SectionTitle`, `RowsCard`, `ListRow`, `RowFrame`, `PageTitle` | `ui/.../parts/Lists.kt` |
| Icons | `LineIcon`, `LineIconView` | `ui/.../theme/LineIcon.kt` |
| Chips: one chip (one of a few choices, or a small button, outlined or filled, with an optional dot); chips side by side in a card, under an optional muted title | `Chip`, `ChipsBlock` | `ui/.../parts/Chip.kt` |
| Setting cards: the page and Back; a list of choices (`Choices` builds a `ChoiceSection` of `ChoiceRow`s); a switch in a card of its own, with what shows while it is on; a toggle row; a stepper | `CardPage`, `BackButton`, `Choices`, `ChoiceSection`, `ChoiceRow`, `SwitchCard`, `ToggleRow`, `Stepper` | `ui/.../settings/CardParts.kt` |
| Text to type: one line, a secret one, or a note that grows | `LineField` | `ui/.../parts/Fields.kt` |
| Buttons: the main one (with Skip under it), a quiet one in words, an outlined one, ‹ › beside a date, − + beside a number | `MainButton`, `MainButtonOrSkip`, `QuietButton`, `OutlineButton`, `ArrowButton`, `StepButton` | `ui/.../parts/Buttons.kt` |
| Muted text: a note on a card, a small hint line | `Note`, `Hint` | `ui/.../parts/Notes.kt` |
| A card's title and icon (on `CardKind`), its title on screen; the rows Settings and the first run share | `CardKind.title`, `CardKind.icon`, `cardTitle`, `LanguageRow`, `HomeRow`, `PresetRow`, `PastPeriodsRow` | `ui/.../settings/SettingsScreen.kt` |
| When backup last ran, as text | `backupLastText` | `ui/.../settings/LockAndBackup.kt` |
| Picking a date or a time of day; one of a short list; a line of text | `DateDialog`, `TimeDialog`, `ChoiceDialog`, `TextDialog` | `ui/.../settings/Pickers.kt` |
| A full-screen sheet (entry, shailah card, lists): header with close button, scrolling body, pinned footer | `SheetPage` | `ui/.../entry/Sheet.kt` |
| An auto-save countdown: what a screen does with it, its ticks, its hint, the save button it fills and a quiet button under it | `CountdownActions`, `CountdownArea`, `countdownHint` | `ui/.../entry/Countdown.kt` |
| What a shailah's answer would change, as lines of text (runs the engine only for Niddah) | `answerEffect` | `ui/.../entry/ShailahScreen.kt` |
| A slate `Chip` for a shailah (Today's count, the day card's line, the kind chips) | `ShailahPill` | `ui/.../entry/ShailahScreen.kt` |
| Undo after a save, delete or answer | `JustSaved` (holds the entry) | `ui/.../AppModel.kt` |
| The place and time zone of an entry being made, else the current one | `EntryDraft.placeOr`, `EntryDraft.zone` | `ui/.../AppModel.kt` |
| A kind of reminder: its stored keys, default lead time, titles, switch and lead | `ReminderKind`, `NotificationPrefs.on`, `lead`, `turned`, `withLead` | `ui/.../model/Reminders.kt` |
| A sideways swipe to the next or previous day or item; whether the layout is right to left | `Modifier.swipeToMove`, `layoutIsRtl` | `ui/.../theme/Gestures.kt`, `ui/.../theme/Theme.kt` |
| Screen tests: drawing in the theme, light and dark, in a language; Today, an entry screen or a shailah card that does nothing; the sample history | `themed`, `lightAndDark`, `inLanguage`, `TodayShot`, `NoCountdownActions`, `NoEntryActions`, `NoAnswerActions`, `addSampleSeparation` | `ui/src/jvmTest/.../TestSupport.jvm.kt` |
| Times, dates, Hebrew dates and entry names as text | `timeText`, `uses24HourClock`, `shortDateText`, `dateTimeText`, `dayTitleText`, `hebrewDateText`, `weekdayText`, `shortWeekdayText`, `onahName`, `typeName`, `statusText`; for a shailah `kindName`, `answerName`, `answerState` | `ui/.../text/Texts.kt` |
| Notification wording outside a screen | `reminderText`, `clockTime` (both clock forms come from `clockText`) | `ui/.../text/ReminderTexts.kt` |
| Colors | `LocalPalette`, `color(rgb)` | `ui/.../theme/Theme.kt`, `ui/.../model/Palette.kt` |
| An entry type's or button action's fill and the text on it | `Palette.fill`, `Palette.onFill` | `ui/.../model/Palette.kt` |
| A status's colors (ring, track, status word, glow) and the status a ring shows | `Palette.tone(tone)`, `Ring.tone` | `ui/.../model/Palette.kt`, `ui/.../model/TodayView.kt` |
| Text sizes: a style from the theme (`displaySmall` is the Today status word's alone), never a font size or an opacity on text | `MaterialTheme.typography`, `Palette.textMuted`, `Palette.textDisabled` | `ui/.../theme/Theme.kt` |
| A layout of fixed width that large text would overflow | `CapFontScale` | `ui/.../theme/Theme.kt` |
| Text in a fixed space that steps down through the theme's sizes to fit: on one line, or wrapping only between words | `OneLine`, `WholeWords` | `ui/.../theme/FitText.kt` |
| A place's display name | `placeName` | `ui/.../place/PlaceSearch.kt` |
| An on/off setting kept per phone | `flag`, `setFlag` | `ui/.../AppModel.kt` |
| The entry type a button action records | `Action.type` | `ui/.../model/TodayView.kt` |
| Whether animations are off on the phone | `LocalReduceMotion` (from `Platform.reduceMotion`) | `ui/.../extras/SecretCountdown.kt` |
| A long hold and a tap on the same spot, apart from any button on it | `Modifier.holdOrTap` | `ui/.../extras/SecretCountdown.kt` |
| Where the phone supplies nothing (desktop, iOS for now, tests) | `NoPlatform` | `ui/.../AppModel.kt` |
| Day boundaries, onahs, Hebrew dates, Shabbos and Yom Tov | `HalachicClock`; in the model, `halachicClock()`, which is kept between calls: pass it to every engine run | `engine/.../time/HalachicClock.kt` |
| Several engine runs in one calculation: one zmanim cache for all of them | the `clock` argument of `Engine.computeTimeline` and `Engine.status` | `engine/.../Engine.kt` |
| Midday, and half an hour into the night or ahead of a deadline | `DayBoundaries.midday`, `PastPeriods.MARGIN` | `engine/.../time/HalachicClock.kt`, `ui/.../model/PastPeriods.kt` |
| A date some days later or earlier; the span of one or more civil days | `plusDays`, `civilDays` | `engine/.../time/Dates.kt` |
| Start of a civil day | `atStartOfDayIn` from kotlinx-datetime | |
| The entries, read once until the next write | `store.entries.active()`, `forEngine()` | `data/.../EntryRepository.kt` |
| The stored halachic rule values | `SettingsRepository.halachic`, `storedRules` | `data/.../SettingsRepository.kt` |
| Code for both the desktop JVM and Android (javax, java.*) | the `javaMain` source set | `data/src/javaMain` |
| Reading a stream with a size limit (Android) | `readAtMost` | `location/src/androidMain/.../Streams.kt` |
| A new halachic rule: its stored key, Custom card, editor and order | one field with its default in the rules class, plus one line in `SettingsCodec.rules`, built from its topic's section (`time`, `sep`, `beinonis`, `haflagah`, `hachodesh`, `orZarua`, `kavua` or `ves`), which picks its page on the Custom card; then `rule_<key>` and `option_<value>` strings in all three languages | `engine/.../rules/SettingsCodec.kt` |
| A rule's title, option labels and topic title on screen; "On"/"Off" for a switch | `ruleTitle`, `optionLabel`, `ruleValueText`, `groupTitle`, `onOff` | `ui/.../settings/RuleText.kt` |
| Engine tests: places and histories | `TestPlaces`, `History` (`sighting`, `sightings`, `hefsek`, `mikvah`, `cycle`, `decide`), `customVestos`, `customSeparation`, `customTime`, `monthsLater`, `hebrewDay`, `Reason.code()` | `engine/src/commonTest`, `.../rules/History.kt` |
| Storage tests: an empty database and a clock moved by hand | `freshStore`, `TestClock` | `data/src/commonTest/.../Fixtures.kt` |
| Screen tests: a place, a clock moved by hand, an in-memory database, drawing off screen | `brooklyn`, `TestClock`, `testStore`, `ScreenshotTests` | `ui/src/commonTest/.../TestSupport.kt`, `ui/src/jvmTest/.../TestSupport.jvm.kt` |
| Speed tests | `fastestCpuTime`, `scaledBudget` | `engine/src/jvmTest/.../CpuTime.kt` |

## Privacy and security rules

- No analytics, crash reporting, advertising or other third-party SDKs that send data off the phone.
- No new permission without a stated reason in the pull request.
- No secrets or release signing keys in the repository, ever. Release signing happens outside CI. The only
  keystore allowed is the public Android debug key, which signs test builds and nothing users install.
- New dependencies must be under a license compatible with GPL-3.0 (the license check enforces an allow-list).

## Wording

- Never call the seven days "clean". Use "the seven days" or "seven days".
- Notifications and anything visible on a locked screen must not reveal what the app is about.

## Reporting security problems

Please do not open a public issue. Use GitHub's private vulnerability reporting for this repository.
