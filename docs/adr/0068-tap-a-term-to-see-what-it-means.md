# 0068. Tap a term to see what it means

- Status: Accepted, amended by [0072](0072-the-day-cards-reasons-fold-under-a-why.md) and
  [0096](0096-help-shows-how-to-use-the-app.md)
- Date: 2026-12-18
- Amends: [0015](0015-calendar-settings-first-run-and-reminders.md)

## Context

The app shows halachic terms on Today, the day card and the shailah card (hefsek, onah beinonis, vest kavua, Or Zarua
and more), with nowhere to learn what they mean. The day card had a "Why" word on each onah that opened its reasons
in place, and Today's status word explained nothing.

The owner asked for a way to tap a term anywhere and see what it means, and to redesign the Why. After a study of
both platforms' guidance (an explanation in a bottom card, inline links rather than info icons, a popover only on
large screens), the owner decided on 18 December 2026: a card from the bottom, terms in a plain underline, Today's
status word opens a Why, the terms are also listed in Settings, and a one-time hint is enough until the app has a tour
on its first run.

## Decision

- **Marks in the text.** A string marks a term as `[the words shown](term_key)`, in each language with its own
  words. Matching words by hand was dropped: plurals, prefixes in Hebrew and Yiddish, and "onah" in other senses
  would link the wrong words. `TermText` in `design/.../parts/Explanations.kt` renders text that can hold marks:
  it is behind `Note`, `Hint`, `LinkLine` and a row's detail, and a screen uses it for its own marked text outside
  those pieces, such as the day card's status line. Compose's own `AnnotatedString.fromHtml` reads links from HTML,
  but only on Android, so the marks are read by one regular expression in common code. `StringsTest` checks
  that every mark is well formed and names a known term, in all three languages, and that no notification text
  holds one.
- **A plain underline, first appearance only.** A term is underlined in the text's own color where it first appears
  on a page or card; later mentions show plain, so a page never fills with links. Each page of the back stack and
  each page of a card counts on its own (`TermPage`), and when a text that underlined a term leaves, the next one
  takes it. On Android each link is read out
  as a link; on the iPhone each is its own VoiceOver element.
- **One card from the bottom.** `Explained`, at the app's root in `App`, opens a term's page in a bottom card over
  the app (Material's `ModalBottomSheet`, through `BottomSheet`). A term inside the card opens its page in the same
  card, with Back. A bottom card such as the day card shows the page in place of its content, with Back, since a
  second sheet cannot rise over it. The header's Back goes back one page; the phone's Back and a swipe down close the
  whole card, since the shared pieces do not handle the phone's Back (ADR 0065).
- **Terms.** `Term` in `ui/.../text/Term.kt` lists the 32 terms, each with its title (the app's own name for it
  where it has one, or the words a marked text shows for it) and `term_<key>`, what it means. The texts follow
  ADR 0066's words and say "follows your minhag" where poskim differ, rather than any preset's value. Kiyum mitzvas
  onah is left out, since it belongs to the hidden celebration.
- **Why, redesigned.** The day card's onah rows show their times and every reason under the onah's name, with no
  "Why" to tap, the rule's name in each reason opening what it means (`onahText`). Tapping Today's status word
  opens a Why card titled with the word: today's lines, today's onahs with their reasons, then what the word means.
- **Terms under Help.** Settings, Help, Terms (`CardKind.TERMS`) lists every term by its title, each opening its
  card.
- **A one-time hint.** Today says "Tap an underlined word to see what it means" until the first explanation opens
  (`Flag.TERMS_HINTED`). A first-run tour is on the to-do list in the spec.

## Consequences

Users can learn any term where they meet it, without leaving the screen. Nothing stored changes. Contributors mark a
term in a string instead of explaining it in place; a new term is one `Term` entry and its strings. Notifications
never hold marks. The zmanim tab, a shared module that cannot name niddah terms, does not link its times yet; their
explanations are in the Terms list. The explanations' Hebrew and Yiddish need a native speaker's check, and their
halachic content a rav's review.
