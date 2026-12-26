# 0057. The first run opens on a welcome screen and asks only for the language and the home location

- Status: Accepted; amended by [0091](0091-one-location-and-every-entry-confirmed.md), amended by [0093](0093-reminders-keep-coming-when-the-app-is-not-opened.md), amended by [0100](0100-setup-asks-the-minhag-and-shows-how-far-along-it-is.md), amended by [0102](0102-her-calendar-on-his-phone-read-only.md)
- Date: 2026-12-16
- Amends: [0015](0015-calendar-settings-first-run-and-reminders.md)

## Context

ADR 0015 made the first run short, but it had grown to five screens: Language, Places, Home location, Past periods and
Ready. A fresh install on the emulator showed what was wrong with it:

- It opened on a list called "Language", with no name, no mark and no sentence saying what the app is.
- Places (Local or Google) is a technical choice that few people can judge on the first day.
- On Home location, the open keyboard lifted Continue and Skip over the city results and hid the third one.
- Past periods named haflagah without saying what it does, on an otherwise empty page.
- Ready showed "Minhag: Chassidish" with no way to open it, and nothing said the presets are not yet reviewed.

The owner asked on 16 December 2026 that every new install say, on its first screen, that a rav has not yet reviewed
the minhag presets, and that the start feel like a current phone app. Most users are expected on iPhone, which is not
yet advertised, so phones that already finished the first run get no one-off notice.

## Decision

- **The flow.** Welcome, then Language (only where the phone lets the app choose it), then Home location, then
  Today. `SetupStep` is `WELCOME, LANGUAGE, HOME`. Finishing Home location, with Continue or Later, sets
  `SETUP_DONE_KEY` and asks to allow notifications, as Start did.
- **Welcome.** The app's mark, the name, two sentences (what the app is, and that what you enter stays on this phone),
  the testing notice and "Get started". None of it appears outside the app, in a notification or on the lock screen.
- **Places and Ready leave the first run.** The city search uses the default, Local. Places stays in Settings under
  `CardKind.PLACE_LOOKUP`, and the minhag under `CardKind.MINHAG`.
- **Home location.** Skip is now Later. `CardPage` moves its bottom buttons into the scroll while the keyboard is
  open, so no result sits behind a button.
- **The past-periods offer.** Finishing the first run sets the per-phone flag `Flag.PAST_PERIODS_OFFER` (ADR 0012).
  Today shows a card, "Add your last periods?", while the flag is set and no entry exists. "Add past periods" opens
  the Past periods card; "Not now" calls `dismissPastPeriodsOffer()`. Any entry ends the offer for good, which
  covers saved past periods: every entry write goes through `AppModel.entriesChanged()`, which clears the flag once
  an entry stands, so deleting that entry later does not bring the offer back. Past periods stays in Settings.
- **The testing switch.** `Presets.REVIEWED_BY_RAV` is false. While it is false, the shared `TestingNotice` shows on
  Welcome and at the top of the Minhag card in Settings. Setting it true removes both. It is a constant changed by a
  pull request, not a user setting.
- **No progress indicator.** Two steps do not need one.

## Consequences

- A new user answers two questions at most, and the notice is the first thing read.
- Phones set up before this change never get the flag, so they never see the offer. They do see the notice on the
  Minhag card, for everyone, until `REVIEWED_BY_RAV` is set true after a rav reviews the presets.
- `setup_places_title`, `setup_ready` and `setup_start` are gone from the resource files.
- The "Get the calendar from another phone" entry point that ADR 0051 puts on the first run is not here yet. It
  comes on Welcome with the pairing work.
- `docker/tools/tour.sh` walks the new flow with synthetic dates, so the tour needs no real history.
- Tests: `SettingsModelJvmTest.firstRunIsWelcomeAndHomeWhereTheLanguageCannotBeChosen`,
  `finishingTheFirstRunOffersPastPeriodsOnToday`, `notNowHidesTheOfferForGood`,
  `theOfferNeverReturnsOnceAnEntryWasRecorded` and `aPhoneSetUpBeforeThisChangeNeverSeesTheOffer`;
  `ScreenshotTest.theOfferSitsUnderTheDateAndAboveTheStatusInEveryLanguage`;
  `TabsScreenshotTest.whileTheKeyboardIsOpenTheButtonsScrollAfterTheContent` and
  `theTestingNoticeDrawsNothingOnceARavHasReviewedThePresets`.
