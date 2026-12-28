# 0126. Every zman with its shitos, each to the minute on its strict side

- Status: Accepted, amended by [0127](0127-what-today-is-and-the-days-of-the-far-north.md),
  amended by [0135](0135-whose-shitos-he-goes-by.md),
  amended by [0139](0139-the-zmanim-apps-today.md),
  amended by [0144](0144-one-set-of-groups-and-one-baal-hatanya-for-both-apps.md)
- Date: 2026-12-27
- Amends: [0029](0029-hefsek-and-mikvah-are-entries-of-a-day.md), [0042](0042-the-zmanim-table.md),
  [0121](0121-kosherkotlin-first.md)

## Context

The shared list of luach times had dawn by two shitos and midday. The zmanim app needs the times printed luchos have,
and 40seah's Zmanim page can offer them too. Every time was also shown with its seconds cut off, so nightfall at
5:40:32 PM read 5:40, before it was night. Yisroel Vehazmanim (vol. 2, ch. 7, siman 2, item 10, p. 919) warns that a
time printed to the nearest minute can be lenient by half a minute.

## Decision

- **The list has the luach's times by their common shitos** (`LuachZman`): dawn, misheyakir, the latest Shema and
  Shacharis, the two times of chametz, midday, Greater and Lesser Mincha, Plag Hamincha, Rabbeinu Tam's bein hashmashos,
  midnight, and the first and last time of Kiddush Levana. Every one is a function of KosherKotlin, and
  `KosherJavaOracleTest` compares each shita with KosherJava.
- **A shita's label comes from the library's own description of it** (`Shita.measure`). It has none for Rabbeinu Tam's
  two stars and for halfway between the moldos, whose labels are texts of ours by the shita's key.
- **The luach's times are only shown.** Turning one on changes nothing the calendar counts. So where nightfall is not 72
  minutes, Rabbeinu Tam's bein hashmashos on the page can differ from the one the calendar works out from its nightfall;
  its label says which one it is.
- **A time that comes on some days only is left out on the others:** the times of chametz are listed on Erev Pesach,
  and those of Kiddush Levana on the day they fall. A daily time the sun does not reach still has its row.
- **Kiddush Levana begins and ends at night.** A start that falls by day is shown at that day's nightfall and an end at
  its dawn, by the library's own functions and the calendar's dawn and nightfall, with the ones it fills in where the
  sun gives none.
- **Two times say "Only to be stricter",** beside their switch and on the page, since the library warns against them
  otherwise: Plag Hamincha by the Magen Avraham's day, which can come after sunset, and 30 minutes after midday for
  Greater Mincha, which in summer comes before the Gra's.
- **Each app has a starting list of its own,** handed to `StoredSettings`. 40seah's is what it was, dawn at 16.1° and
  midday (`STARTING_SHITOS`, held by `SettingsRepositoryTest`), and every new time is off until turned on.
- **A time is shown to the whole minute on its strict side,** by the owner's decision of 27 December 2026. What ends
  something, such as the latest Shema or sunset, goes to the minute before; what begins or permits something, such as
  nightfall, misheyakir or Rabbeinu Tam's bein hashmashos, to the minute after. A time exactly on the
  minute stays. The side is part of each time's definition in `:zmanim` (`Zman`, `LuachZman`), and `Rounding.kt` alone
  rounds.
- **The engine rounds what it tells, never what it works with.** Its facts name a deadline and the start of an onah at
  the earlier minute, and nightfall, mikvah night and the end of an onah at the later one. So one sunset can read 4:37
  as a hefsek's deadline and 4:38 as the end of an onah. Days, onahs and deadlines are worked out and compared to the
  second, as before.
- **A hefsek or mikvah is listed without a time,** on its day's card and among the deleted entries: its moment only
  stands for the day or the night, and a mikvah saved at nightfall would read a minute before it. A mikvah is named by
  its night, "Night of Thu, Dec 10".
- **Misheyakir's Hebrew name is ours,** "משיכיר", as the library's has its brackets misplaced. Rabbeinu Tam's bein
  hashmashos keeps the name ADR 0066 gave it.

## Consequences

- In 40seah sunrise, nightfall, Havdalah, mikvah night and the end of an onah read a minute later than before, unless
  they fall exactly on the minute. Dawn, midday, sunset, candle lighting, a hefsek's deadline and the start of an onah
  read as they did. `RoundingTest` and `RoundedMinutesTest` list them.
- A reminder set some time before one of these goes by the minute it names, so by less than a minute earlier or later.
- No entry counts for another day, and no day, onah or deadline moves, so `Engine.RULES_NUMBER` stays. Until both phones
  that share a calendar have this version, they can name a minute apart, which is not worth asking for an update.
- What was stored in the zmanim table is read as before.
