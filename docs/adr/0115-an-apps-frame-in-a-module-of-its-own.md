# 0115. An app's frame in a module of its own

- Status: Accepted, amended by [0118](0118-a-card-holds-what-it-shows.md),
  [0132](0132-the-zmanim-app.md),
  [0146](0146-setting-and-showing-notifications-is-in-the-shell-module.md),
  [0166](0166-the-zmanim-app-has-a-tour-on-the-frame-of-40seahs.md)
- Date: 2026-12-27
- Amends: [0039](0039-shared-modules-for-a-zmanim-app.md),
  [0065](0065-navigation-on-navigation-3-one-back-stack-in-appmodel.md),
  [0073](0073-whats-new-after-an-update.md), [0090](0090-a-release-whose-micro-number-is-not-0-is-a-beta.md),
  [0099](0099-pages-slide-and-a-held-back-moves-the-page.md), [0108](0108-settings-are-found-by-typing-a-name.md),
  [0114](0114-the-model-is-one-part-for-each-job.md)

## Context

A zmanim app is to be built on 40seah's shared modules (ADR 0039). Its places, storage, location, month calendar and
problem reports are shared already (ADRs 0107, 0110 and 0112). What every app needs around its features was still
inside `:ui`, 40seah's own module: how pages move, the back stack, the clock the screens are drawn by, What's new, the
frame of Settings with its search, and the language page.

The owner decided on 27 December 2026 that everything the zmanim app needs is taken out of 40seah's code before any of
that app is written, in changes that alter nothing in 40seah, and that reminders are not part of it.

## Decision

- **`:shell`** holds an app's frame. It depends on `:design`, and a piece in it takes what it shows and what it may do,
  never an app's model.
- **How pages move, and what is open.** `pageMotion` (ADR 0099) takes whether the phone's pages slide. `BackStack` is
  the list of ADR 0065 with what opens and closes a page on it; 40seah's `PagesModel` keeps one and says what its pages
  are. `rememberNow` is the moment the screens are drawn for, read again each minute.
- **What's new.** `WhatsNew`, `ReleaseNotes` and `WhatsNewSheet` (ADR 0073), with their texts. An app hands over its
  `Changelogs`: how to read one and where the whole list is. `PhoneApp` is what the phone says of the app, its version;
  40seah's `Platform` is one.
- **Settings.** `SettingsPage` is the tab's frame: the title, the search box, and what was found or else the app's own
  sections. The search of ADR 0108 is over any app's cards: a `SettingKind` has a title, an icon and the card it is
  under, and a `SettingTarget` is what a tap opens, one of a kind. 40seah's are `CardKind` and `Card`, and its list of
  what can be found stays in `:ui`. `LanguageChoices` is the language card, with the languages' names.
- **A text moves with what shows it.** "Settings" is the page's title, so it is `:shell`'s. "Calendar" and "Zmanim"
  stay 40seah's until a second app shows them.
- **Left where they are, on purpose.** Reminders: the two apps' differ in what they remind of and in every word, and
  what is the same underneath is cut out when the zmanim app's alerts are built. The numbered steps of the first run
  (`SetupModel`): the page a step is drawn on is shared already (`StepPage`), and the rest is 40seah's own steps and
  whom each is for, so what two apps share of it is cut out with the zmanim app's first run. About, whose links,
  licence and pool are 40seah's. The testing notice, whose words are about the minhag presets.

## Consequences

- Nothing changes for users. Every text is as it was, under the key it had.
- `SharedModulesTest` holds `:shell` to no niddah word and to packages of its own. Its tests draw its own screens, move
  a made-up back stack's pages and run its clock, with nothing of an app's in them; none is of a kind the iPhone could
  differ in, so the Mac does not run them.
- A branch from before this change has to import what moved from `app.fortyseah.shell`.
- The theme still takes 40seah's palette, and the zmanim page's starting list is one for every app; each changes with
  the first thing the zmanim app needs of it.
