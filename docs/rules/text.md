# On-screen text

Source: AGENTS.md, CONTRIBUTING.md "Wording", ADRs 0014, 0015, 0039, 0041, 0066, 0121, 0126 and 0132. `StringsTest` checks
part of this.

- Every on-screen text is a resource, never a string literal in Kotlin or Swift. Build dates, times and numbers
  with the formatters in docs/HELPERS.md "Text" (`timeText`, `shortDateText` and the rest), never by hand.
- Every new key goes in `values`, `values-he` and `values-yi` in the same change, with the same key. Write the
  Hebrew and Yiddish yourself and say in the pull request that a native speaker must check them. Never leave
  English in the Hebrew or Yiddish file as a stand-in.
- Android's `iw` and `ji` folders are copied by the build. Never edit or add them by hand.
- A key lives in the lowest module that shows it, once. Never write the same text under two keys.
- Rule and preset text follows the pattern `RuleText.kt` reads: `rule_<key>`, `option_<value>`,
  `group_<group>`, `preset_<key>`, with dots and dashes in the key as underscores. A rule or option too long for
  one line of the Custom list has a short text beside it too, `rule_<key>_short` or `option_<value>_short`. It may
  say less than the full text, never something else, and no two options of a rule may read the same. It may repeat
  another key's text. The rule for dawn has the zman's own name, `zman_dawn`.
- `search_<card>` holds other words one may type to find a setting card (ADR 0108). No screen shows them, but the rules
  for words here hold for them too, except that `search_shabbos` has "Shabbat", which people type.
- English spells וסת "vest" (plural "vestos") and "vest kavua". Never "veses" or "veset" in new text. English spells
  שבת "Shabbos" and "Motzei Shabbos", never "Shabbat", as KosherKotlin does (ADR 0121, `StringsTest`); only the
  calendar's narrow columns keep "Sat". Keys and code names keep their current spelling.
- Holidays, fasts, parshiyos and Hebrew months have KosherKotlin's names (`holidayText`, `parshaText`,
  `hebrewMonthName`), and our own English sentences spell them so: "Tishah B'Av", never "Tisha", and "Teves", never
  "Tevet" (ADRs 0109 and 0121). A zman's name is a text of ours, since the library has no Yiddish; its English and
  Hebrew are the library's `ZmanType` (`LibraryZmanNamesTest`), but for Havdalah, which it has none for, "Bein
  hashmashos" (ADR 0066) and משיכיר (ADR 0126). It is written once, and whatever shows it asks for that text. The zmanim
  app has English names of its own, in one file in Kotlin, `LuachTexts.kt`, with its words for how each is found, which
  `zmanText` gives (ADR 0132).
- Use common parlance for halachic terms, in the words people use, and the term ADR 0066 settled for each:
  "seven clean days", שבעה נקיים; "Apart" or "Permitted", אסורה or מותרת; "postponed" for a mikvah night or a
  Tishah B'Av put off.
- Hebrew follows the modern spelling without nekudos (ראייה, a vav doubled after a prefix: לווסת), except נדה.
- Yiddish, its halachic terms included, follows `docs/rules/yiddish.md`. Read it before writing any Yiddish.
- Nothing that can show on a locked phone says what the app is for: notification titles and bodies, their public
  versions ("Reminder", "Shabbos"), file names, the app's label on iOS. No sefer's title appears there either.
- Text is plain and short, in the voice of the existing strings. No exclamation marks, no emoji.
