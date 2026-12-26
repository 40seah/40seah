# 0105. KosherJava 3.1 is the zmanim reference

- Status: Accepted
- Date: 2026-12-26
- Amends: [0009](0009-ci-and-ios-project.md) (a place's time zone is looked up at each use),
  [0010](0010-zmanim-reference-and-defaults.md), [0025](0025-built-ins-first.md),
  [0047](0047-a-sighting-after-sunset-counts-the-day-before.md),
  [0086](0086-open-rav-questions-take-the-stricter-side.md) (two open questions stay as they were)

## Context

ADR 0010 compared KosherKotlin 4.0.1 with KosherJava 2.5, and left KosherJava 3's numbers for the day KosherKotlin has
them. KosherKotlin 5.0.0 ports KosherJava 3.1, with the fixes its main branch has had since. It needs kotlinx-datetime
0.9, so the three move together. The owner asked on 26 December 2026 to update the libraries; every time that moves is
listed in the pull request, for the owner to accept by merging it.

The app's own times were written out before and after, for the 50 cities of the comparison on every day of 2026 to 2030,
and the Hebrew calendar for every day of 1900 to 2149.

## Decision

- **The comparison is with KosherJava 3.1.0** (`KosherJavaOracleTest`), to the second, as before.
- **The library's times are taken as they are:**
  - Sunrise and sunset, and the times counted in minutes from them, move by up to 1.7 seconds in Brooklyn, 1.4 in
    Jerusalem, 2.3 in London and 7.2 in Reykjavik. The sun's size in the sky changes a little over the year, and the
    library now goes by its size on the day instead of one fixed size.
  - Midday on the Zmanim page moves by up to 15 seconds, by a correction in KosherJava.
  - Times by degrees stay, but for a day or two at each end of the season in which the sun does not get so low (dawn in
    London in May and June). The library now finds a time there that it used to miss, where the app fell back.
  - Beyond the Arctic Circle sunrise and sunset are found on a few more days, in place of the fallback.
- **Two answers stay as they were, though the library's changed.** No rav has decided them, and an open question does
  not move by a library's update. ADR 0086 would give an open question the stricter side; these two are an exception
  until they are decided. The owner said on 26 December 2026 to change nothing yet in the pregnancy count, and accepts
  the rest by merging:
  - **Candle lighting is the set minutes before sunset**, whatever the day's length (`TimeRules.candleLighting`). The
    library now never gives it before plag hamincha (Orach Chaim 267:2, as KosherJava cites it). By that a setting of
    about 58 minutes or more would move in Brooklyn's winter, and one of about 37 in Helsinki's, and with it the hefsek
    deadline before Shabbat, to a later time: the lenient side. So the app does not use the library's candle lighting,
    and the comparison leaves it out. Question 48 of the owner's rulings log, and the row "Candle lighting before plag
    hamincha" in `docs/presets/presets.md`.
  - **Months from a 30th are counted month by month** (`plusHebrewMonths`), so they end on the 29th once a month of 29
    days came between. The library's `plusMonths` now gives the 30th back where the last month has one. It matters for
    the 24 months after a birth and the three of a pregnancy (questions 28 and 47). The 29th is the lenient side in a
    pregnancy, as vestos stop sooner. After a birth it cuts both ways: an older vest returns sooner, but a sighting on
    that day can already set a full vest kavua, which drops onah beinonis. It is the row "Months counted from a 30th"
    in `docs/presets/presets.md`; fixtures 55 and 56 and
    `HebrewCalendarTest.aDayMonthsLaterStaysOnThe29thOnceAMonthHadNo30th` hold it.
- **The full calendar class.** `KosherZmanim` builds `ComprehensiveZmanimCalendar`, which is no longer slow to build, so
  dawn at 19.8° is the library's own. Rabbeinu Tam's bein hashmashos is still worked out as in ADR 0047, for it goes
  with any nightfall she sets and the library's goes with 72 minutes only. Hebrew dates are no longer slow either, so
  `CachedZmanim` keeps only the zmanim of a day.
- **Hebrew numerals are KosherKotlin's** (`HebrewDateFormatter`). It no longer brings the numerals library of ADR 0025,
  which is gone. Only a round thousand reads differently, 6000 as ו׳ אלפים and not ו׳; no date the app shows has one.
- **`Place.timeZone` is looked up at each use.** ADR 0009 kept it once per place, since on iOS every lookup parsed the
  zone's file. kotlinx-datetime 0.9 keeps the zones it has read.
- **A clock time that is skipped or shown twice** is read by the clock as it was before the change, as it always was.
  kotlinx-datetime now asks for that at every call, so `instantIn` says it once.

## Consequences

- Stored entries are unchanged. An entry within seconds of sunrise or sunset can fall on the other side of it.
- `Engine.RULES_NUMBER` goes up to 3, since an onah's edge can move. Two phones that share a calendar on different
  versions can differ by seconds, or by more at the edge days above, and are told to update.
- No halachic rule changes. For the rav: the months from a 30th (questions 28 and 47), plag hamincha as the earliest
  candle lighting (48), and an entry within a minute or two of sunset or sunrise (49).
