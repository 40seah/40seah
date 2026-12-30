# 0108. Settings are found by typing a name

- Status: Accepted,
  amended by [0115](0115-an-apps-frame-in-a-module-of-its-own.md) and [0121](0121-kosherkotlin-first.md),
  amended by [0161](0161-the-minhagim-open-by-group-and-a-switch-says-what-it-changes.md)
- Date: 2026-12-26

## Context

Settings has more than twenty rows, and many settings are a page or two further in: a single rule of Custom, a time the
calendar counts by, a kind of reminder. The owner scrolled up and down for the new sharing row, and asked on
26 December 2026 for a search box on the Settings page that also finds what is inside other pages.

## Decision

- **A box over the rows.** `SearchField` stands under the title of Settings. While it holds something, what is found
  takes the place of the rows, each with the page it is on. The page stays the same one, so Back from a setting comes back
  to what was found, and Back on Settings still goes to Today (ADR 0063). Leaving the tab forgets what was typed.
- **No second list of settings.** `searchableSettings` reads the lists the pages are drawn from: `CardKind`, with the card
  a row is `under`, `ReminderKind`, with the `card` of its switch, `CalendarTime`, `LuachZman` and `SettingsCodec.rules`.
  Two parts of a card that have a name of their own are listed beside it; any other part is found by its card. What this
  phone does not have is not found (`AppModel.offers`), and the Sharing page now asks the same function for its rows.
- **By name, in the language of the app.** Any part of a name finds it, compared as the city search compares
  (`SearchKey`), so capitals, points and geresh do not matter. `search_<card>` holds a few other words for a card, such as
  "husband" for sharing. They are found from their start only, and no screen shows them. One of them
  is "Shabbos", which ADR 0077 keeps out of all text shown: many people will type it. `StringsTest` leaves out that one
  line.
- **Her minhag is never switched.** The owner decided on 26 December 2026 that a rule found while a named preset is in use
  opens the Minhag card, which says that the rule can be changed under Custom. Under Custom it opens the rule's own card,
  and a rule left to her rav opens the questions for her rav.
- **Not Material's `SearchBar`.** It shows what it finds over the page and closes as one is opened, so Back would not come
  back to it. The field is Material's own, and the city search uses it too.

## Consequences

A new card, rule, time or kind of reminder can be found with no change to the search; `SettingsSearchTest` opens
everything that can be found and checks that the page names it. The pages under Help are found by their row, not each
topic in them, and Debug mode, a switch on Settings itself, is not found. Nothing is stored, and nothing typed leaves the
page. The owner checked the Yiddish; the Hebrew words need a native speaker's check.
