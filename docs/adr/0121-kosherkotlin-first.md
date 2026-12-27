# 0121. KosherKotlin first

- Status: Accepted
- Date: 2026-12-27
- Amends: [0014](0014-screens-theme-and-languages.md), [0025](0025-built-ins-first.md),
  [0109](0109-holidays-on-the-calendar-from-kosherkotlin.md)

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
- **Two ways out.** Ours stays where the library has none, or where a decision record chose another answer: "Shabbat"
  (ADR 0077), "Midday" and "Bein hashmashos" (ADR 0066), Rabbeinu Tam's bein hashmashos for any nightfall (ADRs 0047
  and 0105), and candle lighting and adding Hebrew months (ADR 0105).
- **The names of the times stay texts of ours,** since Yiddish needs its own words (ליכט צינדן, נץ החמה) and the library
  has only English and Hebrew. `LibraryZmanNamesTest` holds the English and the Hebrew to the library's, but for
  "Midday" in English and Havdalah, which the library has no name for.
- **Half of a day or a night is the library's** (`getChatzos` of the two times), where `HalachicClock` halved them.
- **Nightfall in degrees, on a night too bright for it, stays ours for now** (`HalachicClock.solarMidnightAfter`):
  halfway from sunset to sunrise, or the minutes after sunset where no sunrise follows. The library has a time there,
  the sun's own midnight, but taking it moves nightfall, so it is a change of its own.

## Consequences

In English, two Hebrew months are spelled as the library and the calendar's Rosh Chodesh already spell them: "Nissan"
and "Teves", where the app had "Nisan" and "Tevet". Hebrew and Yiddish read as before, and no time and no answer moves.
A name the library changes changes here with the update.
