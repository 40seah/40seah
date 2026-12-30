# On-screen text

Source: AGENTS.md, CONTRIBUTING.md "Wording", ADRs 0014, 0015, 0039, 0041, 0066, 0121, 0126 and 0132. `StringsTest` checks
part of this.

- Every on-screen text is a resource, never a string literal in Kotlin or Swift. Build dates, times and numbers
  with the formatters in docs/HELPERS.md "Text" (`timeText`, `shortDateText` and the rest), never by hand.
- Every new key goes in `values`, `values-he` and `values-yi` in the same change, with the same key. Write the
  Hebrew and Yiddish yourself and say in the pull request that a native speaker must check them. Never leave
  English in the Hebrew or Yiddish file as a stand-in. Only 40seah's `mekoros.xml` has no Yiddish: a phone in Yiddish
  shows its Hebrew, which the build copies (ADR 0158).
- Android's `iw` and `ji` folders are copied by the build. Never edit or add them by hand.
- A key lives in the lowest module that shows it, once. Never write the same text under two keys.
- English spells שבת "Shabbos" and "Motzei Shabbos", never "Shabbat", as KosherKotlin does (ADR 0121, `StringsTest`);
  only the calendar's narrow columns keep "Sat". Keys and code names keep their current spelling.
- Holidays, fasts, parshiyos and Hebrew months have KosherKotlin's names (`holidayText`, `parshaText`,
  `hebrewMonthName`), and our own English sentences spell them so: "Tishah B'Av", never "Tisha", and "Teves", never
  "Tevet" (ADRs 0109 and 0121). A zman's name is a text of ours, since the library has no Yiddish; its English and
  Hebrew are the library's `ZmanType` (`LibraryZmanNamesTest`), but for Havdalah, which it has none for, "Bein
  hashmashos" (ADR 0066) and משיכיר (ADR 0126). It is written once, and a shared screen asks `zmanName` for it, as an
  app may have names of its own (ADR 0132).
- Use common parlance for halachic terms, in the words people use (ADR 0066). A day's learning has the names of the
  library it is from (`readingText`, ADR 0155).
- Hebrew follows the modern spelling without nekudos (ראייה, and a vav doubled after a prefix).
- Yiddish, its halachic terms included, follows `docs/rules/yiddish.md`. Read it before writing any Yiddish.
- Text is plain and short, in the voice of the existing strings. No exclamation marks, no emoji.
