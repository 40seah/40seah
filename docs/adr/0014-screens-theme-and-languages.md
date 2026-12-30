# 0014. Screens: one model, text in resource files, three languages, and the entry countdown

- Status: Accepted (parts changed by ADR 0025); the city list ships in the app since [0033](0033-city-list-ships-in-the-app.md); the button no longer opens a pending shailah since [0034](0034-outside-review-engine-fixes.md); amended by [0061](0061-each-module-tests-its-own-screens.md), amended by [0091](0091-one-location-and-every-entry-confirmed.md),
  amended by [0112](0112-the-month-calendar-in-a-module-of-its-own.md), amended by
  [0114](0114-the-model-is-one-part-for-each-job.md), amended by
  [0120](0120-a-mikvah-may-be-entered-before-its-night.md), amended by [0121](0121-kosherkotlin-first.md),
  amended by [0132](0132-the-zmanim-app.md),
  amended by [0128](0128-the-app-asks-when-it-was.md), amended by
  [0158](0158-mekoros-has-a-page-for-each-halacha-and-minhag.md)
- Date: 2026-12-12

## Context

M5 builds the first real screens: the theme, the Today screen with its round button and status ring, and the
entry screen with the auto-save countdown. The MVP ships in English, Hebrew and Yiddish, two of them right to
left, and the first-run language follows the phone. The same screens run on Android, iPhone and the desktop
window.

## Decision

- **Screen logic is plain Kotlin** in `ui/.../model`: `todayView` turns the engine's `Status` into the button's
  action, the ring and at most two status lines; `ringArcs` gives the ring's geometry; `AutoSave` is the countdown;
  `Palette` holds the colors. None of it touches Compose, so it is tested without drawing anything.
- **`AppModel`** holds the state behind the screens and makes every write to the store, from the main thread.
  `Platform` is the small interface each phone fills in: the accessibility timeout and the location request.
- **Text lives in Compose Multiplatform resources** (`ui/src/commonMain/composeResources`): `values` (English),
  `values-he` and `values-yi`. Dates, times and status lines are built from those strings, including word order
  ("Thu, Dec 17" and "יום ה׳, 17 בדצמבר"), weekday and month names, 12- or 24-hour clock, and Hebrew numerals for
  Hebrew dates. Android reports Hebrew and Yiddish by their old codes (`iw`, `ji`), so the build copies each
  folder under that name too; the text is written once.
- **The language follows the phone.** Android 13 and later also offer a per-app language (English, Hebrew or
  Yiddish) in system settings through `locales_config.xml`. An in-app choice can come with the settings cards in
  M7 without changing the screens. Hebrew and Yiddish lay out right to left on every platform, and the ring fills
  in the reading direction. The platform sets the direction from the app's language (Android, iOS, and on desktop
  the window's locale); no app code overrides it (`DesignRulesTest`). Android runs an app in the user's first
  language that the app's or a library's Android resources have, else English. AndroidX has Hebrew but no
  library has Yiddish, so `design` declares both in `values-he` and `values-yi` for every app built on it, kept
  in release builds by `raw/design_keep.xml`; without them a Yiddish app runs in English, left to right. iOS
  needs the same declaration: `CFBundleLocalizations` and `yi.lproj` in `iosApp/project.yml`.
- **One typeface:** the phone's own sans-serif, which covers Latin and Hebrew script. A bundled font would need
  Hebrew glyphs and adds size for no gain.
- **Colors** are the spec's. Text on amber is dark brown, because white on #C98A1B fails contrast. Dark mode uses
  the same hues at lower lightness. `ContrastTest` checks every text pair at 4.5:1 or more in both themes.
- **The countdown** is 10 seconds by default; the per-phone setting `auto-save-seconds` (5, 10, 20, 30, or 0 for
  off) is read now and gets its card in M7. Android's "Time to take action" setting can lengthen it, never shorten
  it, and the Undo bar uses the same scaling. A tap anywhere pauses it for good; leaving the app saves only an
  entry still counting down. Undo moves the entry to Recently deleted.
- **Location** on Android is coarse, asked only when the user taps "Use my location", and read only while the app
  is open. The offline city list names the place when it is on the phone; nothing is downloaded or sent. With no
  location, the place of the latest entry is used, and with none at all the entry screen asks for a place before
  it saves. The location row offers the current place and places of earlier entries; search comes with setup.
- **Shailah:** the button opens the pending shailah's answer (still waiting, OK, niddah), each with the engine's
  preview of what it changes. Kinds of shailah (such as a stain) are not built yet.
- **Screenshots:** JVM tests draw every ring state in light and dark, and Hebrew and Yiddish screens, into
  `ui/build/screenshots`, which CI uploads. They check ring pixels rather than whole images, which differ with
  each machine's fonts.

## Consequences

- Every new screen adds its text to all three files. Hebrew and Yiddish wording needs a native speaker's review
  before release.
- The Calendar, Zmanim and Settings tabs show a placeholder until M6 and M7.
