# 0010. KosherJava 2.5 as the zmanim reference, working time defaults, and polar fallbacks

- Status: Accepted; havdalah as its own time, elevation and the comparison at high elevation are removed by
  [0031](0031-booklet-rules-fixed-in-code.md); amended by [0105](0105-kosherjava-3-1-is-the-zmanim-reference.md)
  and, on the middle of the night, [0121](0121-kosherkotlin-first.md)
- Date: 2026-12-12

## Context

ADR 0004 put KosherKotlin behind a `Zmanim` interface and asked for a test suite that compares it with KosherJava. KosherKotlin 4.0.1 (`io.github.kdroidfilter:kosherkotlin`) ports KosherJava 2.5. KosherJava 3 changed its sunrise, sunset and solar noon calculation: over 1990 to 2060 in five cities, its sunrise and sunset differ from KosherKotlin by up to about 4 seconds and solar noon by up to 15 seconds. Twilight times measured in degrees agree to within 10 ms.

The spec leaves the nightfall zman, havdalah, candle lighting and the day boundary open, and the far north has dates where the sun never reaches those positions.

## Decision

- The comparison suite (`engine/src/jvmTest`) uses KosherJava 2.5.0 as the reference and fails on any time more than one second apart, any time one library gives and the other does not, and any Hebrew date, Yom Tov, rest-day or Tisha B'Av difference. It covers 50 places, including the far north, the far south and high elevation, over 1990 to 2070, plus every day of 2026 in five places, and every day of 1900 to 2150 for the calendar, in and out of Israel.
- Working defaults in `TimeRules`, each one a setting: nightfall and havdalah both 72 minutes after sunset (Rabbeinu Tam; nightfall was 8.5 degrees until 2026-12-12, and Custom takes either minutes or degrees for each); candle lighting 18 minutes before sea-level sunset; the night onah and the next Hebrew date begin at sunset; sea-level sunrise and sunset; one-day Yom Tov when the place's time zone is Israel's.
- Where the sun never reaches a needed position, the engine uses a fallback and marks the result approximate, so the screen can flag it: 06:00 and 18:00 local time with no sunrise or sunset, and solar midnight when the sun never gets low enough for nightfall.
- `KosherZmanim` uses KosherKotlin's plain `ZmanimCalendar`. A `ComplexZmanimCalendar` costs about 120 microseconds just to build, which made a five-year history too slow for the M2 budget.

## Consequences

Moving to KosherJava 3's numbers means porting its change into KosherKotlin upstream or a fork, then moving this suite to KosherJava 3. The differences are seconds, well inside the minute that calendars print. The defaults change by editing `TimeRules` and the tests that pin them.
