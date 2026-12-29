# 0121. KosherKotlin first

- Status: Accepted, amended by [0126](0126-every-zman-and-its-strict-minute.md), amended by [0127](0127-what-today-is-and-the-days-of-the-far-north.md),
  amended by [0132](0132-the-zmanim-app.md), amended by [0135](0135-whose-shitos-he-goes-by.md),
  amended by [0137](0137-the-agent-files-are-for-two-apps.md)
- Date: 2026-12-27
- Amends: [0010](0010-zmanim-reference-and-defaults.md), [0014](0014-screens-theme-and-languages.md),
  [0025](0025-built-ins-first.md), [0066](0066-common-parlance-for-halachic-terms.md),
  [0108](0108-settings-are-found-by-typing-a-name.md), [0109](0109-holidays-on-the-calendar-from-kosherkotlin.md)
- Supersedes: [0077](0077-shabbat-in-english-text.md)

## Context

"Built-ins first" already says to use a library the app has. It says nothing about deciding or asking, and names were
missed more than once: the parshiyos were once a table of ours from the library's numbers, and the owner was asked to
choose between times without being told that the library has all of them.

## Decision

- **A hard rule of its own,** set by the owner on 27 December 2026, at the top of AGENTS.md and CONTRIBUTING.md: for a
  time, a Hebrew date, or the name of a parsha, a holiday, a fast, a month or a zman, KosherKotlin's code is read
  before anything is written, decided or asked.
- **Names too.** They come from the library's own functions, never from a typed list or a table from its numbers. The
  Hebrew months were such a list and are now the library's (`monthName`, on screen `hebrewMonthName`).
- **English says "Shabbos",** and "Motzei Shabbos", as the library does. The owner had asked for "Shabbat" on 20 December
  (ADR 0077) and chose the library's word when he set this rule. `StringsTest` fails on "Shabbat". One may still type
  it to find the setting (`search_shabbos`). The calendar's narrow columns keep the civil "Sat".
- **Two ways out.** Ours stays where the library has none, or where a decision record chose another answer: "Bein
  hashmashos" for the library's "Twilight" (ADR 0066), Rabbeinu Tam's bein hashmashos for any nightfall (ADRs 0047 and
  0105), and candle lighting and adding Hebrew months (ADR 0105).
- **The names of the times stay texts of ours,** since Yiddish needs its own words (ליכט צינדן, נץ החמה) and the library
  has only English and Hebrew. `LibraryZmanNamesTest` holds the English and the Hebrew to the library's, but for
  Havdalah, which the library has no name for. ADR 0066's "Midday" is now "Halachic midday".
- **Half of a day or a night is the library's** (`getChatzos` of the two times), where `HalachicClock` halved them.
- **Nightfall in degrees, on a day the sun does not get there, stays ours for now** (`HalachicClock.middleOfNightAfter`):
  halfway from sunset to the next sunrise, as the library's `chatzosHalayla` also has it when it is not asked for the
  sun's transit. Where a sunset or a sunrise is missing the two differ: ours takes 18:00 for the sunset, and 72 minutes
  after sunset where no sunrise follows; the library takes solar midnight, as ADR 0010 has it. Taking the library's
  there moves nightfall, so it is a change of its own.
- **A zman's name is written once,** and every page asks for it: the rule for dawn in Custom had a "Dawn" of its own.

## Consequences

Only English changes. Two Hebrew months are spelled as the library and the calendar's Rosh Chodesh already spell them,
"Nissan" and "Teves" for "Nisan" and "Tevet"; "Shabbat" reads "Shabbos", in the notification before it and its
lock-screen word too; "Midday" reads "Halachic midday". Hebrew and Yiddish read as before, and no time and no answer
moves. A name the library changes changes here with the update.
