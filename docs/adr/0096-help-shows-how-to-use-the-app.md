# 0096. Help shows how to use the app

- Status: Accepted, amended by [0097](0097-today-does-not-point-to-how-to.md),
  [0101](0101-a-tour-plays-the-app-itself-once-on-every-phone.md), [0151](0151-helps-pages-are-named-faq-and-mekoros.md),
  [0158](0158-mekoros-has-a-page-for-each-halacha-and-minhag.md)
- Date: 2026-12-24
- Amends: [0068](0068-tap-a-term-to-see-what-it-means.md)

## Context

Help in Settings explained the rulings (Sources) and the words (Terms), but nothing explained the app itself: what
the ring on Today means, how to add something from an earlier day, or where a shailah's answer goes. The owner asked
for a How to section, approved its topics and design on 24 December 2026, and expects to add pages as users say what
they struggle with. He also decided that day that the first-run tour will be built, and that until then the app says
it is coming soon.

## Decision

- **How to, first under Help.** `CardKind.HOW_TO` lists the pages under four headings (`HowToGroup`): every day, the
  calendar, setting up, and privacy and the phone. Sources, which had the question mark, now has the book.
- **A page is one entry.** `HowTo` in `ui/.../settings/HowTo.kt` holds each page's heading and the places it leads
  to. Its texts are found by name (`how_to_<name>`, `_1` and on, `_detail`, `_note`, and `_parts` over the steps where
  the page has other sections), so a new page is one entry and its strings. A page has at most four steps, each
  numbered in the tile where other rows have an icon, except on a page with a picture, whose rows name its parts.
- **It ends where she does it.** Each page ends with rows that open the tab or the setting it speaks of. A row to a
  card this phone does not have is left out, and a page with nowhere left to lead is not listed (`AppModel.offers`,
  which Settings asks too).
- **Pictures drawn by the app.** The pages about Today and the calendar show a picture made of the screens' own
  pieces (`StatusWord`, `RoundButton`, `WeekRow`) on made-up facts, so it follows the language, the reading direction
  and the theme, and cannot go out of date as a screenshot would. A picture takes no taps and is silent to a screen
  reader, since the rows under it say what it shows. What each calendar
  color means is found by name too (`how_to_tint_<name>`).
- **How, never what the ruling is.** A page never states a preset's value or a ruling. It leaves those to the terms
  it underlines, to Sources and to her rav.
- **The names on the screen.** A page calls a button or a page what the screen calls it. In Hebrew and Yiddish the
  name is in quotes, and `StringsTest.howToNamesEachButtonAsTheScreenDoes` checks that a screen has it.
- **One line on Today.** Today links to How to until it is first opened (`Flag.HOW_TO_OPENED`). The hint about
  underlined words waits until then, so Today never shows two hints.
- **The tour is coming.** Help has a Tour row (`CardKind.TOUR`), whose card says it is coming soon, as partner sharing
  does. It stays on the to-do list in the spec.

## Consequences

She can look up how to do each thing without leaving the app or going online. Nothing stored changes but the one flag
on the phone. A change to a screen that renames a button has to rename it in How to, which the test catches in Hebrew
and Yiddish but not in English. The Hebrew and Yiddish texts need a native speaker's check.
