# On-screen text

Source: AGENTS.md, CONTRIBUTING.md "Wording", ADRs 0014, 0015, 0039, 0041, 0066. `StringsTest` checks part of this.

- Every on-screen text is a resource, never a string literal in Kotlin or Swift. Build dates, times and numbers
  with the formatters in docs/HELPERS.md "Text" (`timeText`, `shortDateText` and the rest), never by hand.
- Every new key goes in `values`, `values-he` and `values-yi` in the same change, with the same key. Write the
  Hebrew and Yiddish yourself and say in the pull request that a native speaker must check them. Never leave
  English in the Hebrew or Yiddish file as a stand-in.
- Android's `iw` and `ji` folders are copied by the build. Never edit or add them by hand.
- A key lives in the lowest module that shows it, once. Never write the same text under two keys.
- Rule and preset text follows the pattern `RuleText.kt` reads: `rule_<key>`, `option_<value>`,
  `group_<group>`, `preset_<key>`, with dots and dashes in the key as underscores.
- English spells וסת "vest" (plural "vestos") and "vest kavua". Never "veses" or "veset" in new text. English spells
  שבת "Shabbat" and "Motzei Shabbat", never "Shabbos" (ADR 0077, `StringsTest`). Keys and code names keep their
  current spelling.
- Use common parlance for halachic terms, in the words people use, and the term ADR 0066 settled for each:
  "seven clean days", שבעה נקיים, די זיבן ריינע טעג; "Apart" or "Permitted", אסורה or מותרת, אפגעשיידט or מותר;
  "postponed", אפגעשטופט, for a mikvah night or a Tisha B'Av put off.
- Hebrew follows the modern spelling without nekudos (ראייה, a vav doubled after a prefix: לווסת), except נדה.
- Yiddish is today's everyday Yiddish, not the older style of the printed booklets: זי האט געזעהן (זעהן, with ה) in a
  sentence, פלעק, אידיש (not העברעיש or יידיש), נץ החמה, ליכט צינדן, and הפסק טהרה and ליל טבילה in full.
- Nothing that can show on a locked phone says what the app is for: notification titles and bodies, their public
  versions ("Reminder", "Shabbat"), file names, the app's label on iOS. No sefer's title appears there either.
- Text is plain and short, in the voice of the existing strings. No exclamation marks, no emoji.
