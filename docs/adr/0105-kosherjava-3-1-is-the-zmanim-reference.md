# 0105. KosherJava 3.1 is the zmanim reference

- Status: Accepted
- Date: 2026-12-26
- Amends: [0010](0010-zmanim-reference-and-defaults.md), [0025](0025-built-ins-first.md)

## Context

ADR 0010 compared KosherKotlin 4.0.1 with KosherJava 2.5, and left KosherJava 3's numbers for the day KosherKotlin has
them. KosherKotlin 5.0.0 ports KosherJava 3.1, with the fixes its main branch has had since. It needs kotlinx-datetime
0.9, so the three move together. The owner asked on 26 December 2026 for one change, with every time that moves listed
before it is merged.

The app's own times were written out before and after, for the 50 cities of the comparison on every day of 2026 to 2030,
and the Hebrew calendar for every day of 1900 to 2149.

## Decision

- **The comparison is with KosherJava 3.1.0** (`KosherJavaOracleTest`), to the second, as before. The one difference is
  candle lighting on days so short that it would come before plag hamincha: 3.1.0 gives no time, and KosherKotlin gives
  plag, as KosherJava's main branch does.
- **The library's times are taken as they are:**
  - Sunrise and sunset, and the times counted in minutes from them, move by up to 1.7 seconds in Brooklyn, 1.4 in
    Jerusalem, 2.3 in London and 7.2 in Reykjavik. The sun's size in the sky changes a little over the year, and the
    library now goes by its size on the day instead of one fixed size.
  - Midday on the Zmanim page moves by up to 15 seconds, by a correction in KosherJava.
  - Times by degrees stay, but for a day or two at each end of the season in which the sun does not get so low (dawn in
    London in May and June). The library now finds a time there that it used to miss, where the app fell back.
  - Beyond the Arctic Circle sunrise and sunset are found on a few more days, in place of the fallback.
  - Candle lighting is never before plag hamincha (Orach Chaim 267:2, as KosherJava cites it). At 18 minutes that
    happens only beyond the Arctic Circle; at 40, around midwinter in Helsinki, Oslo, Anchorage and Reykjavik.
- **A 30th stays a 30th.** `plusHebrewMonths` is KosherKotlin's `plusMonths`. The old one turned a 30th into the 29th for
  good once it passed a month of 29 days; now only a month with no 30th gives the 29th, as the app's rule always said
  (`HebrewCalendarTest.theDayMonthsLaterIsA30thWhereverThatMonthHasOne`). The months after a birth, and those of a
  pregnancy, that are counted from a 30th can end a day later than before.
- **The full calendar class.** `KosherZmanim` builds `ComprehensiveZmanimCalendar`, which is no longer slow to build, so
  dawn at 19.8° is the library's own.
- **Hebrew numerals are KosherKotlin's** (`HebrewDateFormatter`). It no longer brings the numerals library of ADR 0025,
  which is gone.
- **A clock time that is skipped or shown twice** is read by the clock as it was before the change, as it always was.
  kotlinx-datetime now asks for that at every call, so `instantIn` says it once.

## Consequences

- Stored entries are unchanged. An entry within seconds of sunrise or sunset can fall on the other side of it.
- Two phones that share a calendar agree to the second only when both have this version.
- On a day when candle lighting is plag hamincha, the Zmanim page still calls it the set minutes before sunset.
- For the rav: plag hamincha as the earliest candle lighting, and the 30th in the months after a birth.
