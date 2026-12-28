# 0135. Whose shitos he goes by: presets of KosherKotlin's own times

- Status: Accepted
- Date: 2026-12-28
- Amends: [0042](0042-the-zmanim-table.md), [0121](0121-kosherkotlin-first.md), [0132](0132-the-zmanim-app.md)

## Context

The zmanim app (ADR 0132) started everyone on one list of times and had no way to change it. The owner decided on 27
December 2026 that every zman starts as KosherKotlin sets it, that he can change any of them, and that one choice sets
them all: the Gra, Ba'al HaTanya or Ateret Torah. KosherKotlin has no presets. It says of each of its times whose shita
it is. The list of shitos both apps read had the common ones alone, 2 to 4 for a zman, where the library has up to 30.

## Decision

- **A preset is a list, not code.** `ZmanimPreset` names a shita for each zman, by its key. It says only what differs
  from the group it is `within`, or from the Gra's, which has the library's plain times where he has none: alos at 16.1°
  and tzeis at 8.5°. Ba'al HaTanya has the times the library labels with his name, with alos at 16.9° and tzeis at 6°,
  and Ateret Torah those with its name, with tzeis 40 minutes after shkiah. The library has no alos and no times of
  chametz by Ateret Torah, and he is told the shita he goes by on each row. Candle lighting is 18 minutes in all three.
  A group is a preset too, to pick on its own, and has none yet. `ZmanimPresetTest` holds the lists.
- **Misheyakir and the bein hashmashos of Rabbeinu Tam start off,** as the library marks no shita of theirs as the usual
  one. Only a zman his preset starts without can be turned off.
- **Every shita the library has can be picked.** `LuachZman.shitos` stays the common ones, which is all 40seah offers,
  and `LuachZman.library` and `TZEIS_SHITOS` have the rest beside them. They are written out by key: a stored choice needs
  a name that never changes, and which times are only to be stricter is an annotation nothing can read as the app runs.
  `LibraryShitosTest` fails when the library has one that the lists do not. The two times for places near the poles are
  left out, as they are nowhere else.
- **A shita is called what the library calls it:** its measure for alos, misheyakir, tzeis and bein hashmashos, and
  whose it is (`Authority`) for the times that go by the hours of the day. The English names are the library's
  (`LibraryZmanNamesTest`), but for "Gra". It has none in Hebrew or Yiddish, so those are ours. No two shitos of a zman
  read the same in any language.
- **Tzeis is one of the library's.** `TwilightRule.ByShita` stores it beside the minutes and degrees 40seah has, in the
  same row of the zmanim table. Nothing can be typed in, by the owner's decision.
- **Only what he chose is stored.** `ShitosKeeper` keeps the preset's key and a row for each zman he changed, on this
  phone alone. A preset he changed keeps its name and says how many he changed, and one row puts them back. Picking
  another preset replaces what he changed, so it asks first and names each.
- **Each zman's page has his shita first,** then the common ones by the clock, and every other one in a row that opens.
  Common are the usual ones and whatever a preset goes by. Each has its time today, and those the library gives only to
  be stricter say so.
- **Chanukah candles.** He picks tzeis, where the app starts, 20 minutes after shkiah, or shkiah
  (`ChanukahLighting`, ADR 0127), and the evening's time is on the day's list. On Erev Shabbos it is before the
  Shabbos candles and on Motzei Shabbos never before Shabbos ends.
- **Help tells and does not rule.** It has a page on how zmanim are rounded (ADR 0126) and one on when Chanukah candles
  are lit, each with its sources in Yisroel Vehazmanim. The setting each explains links to it.
- **The first run asks for a preset last,** with the Gra marked, and it can be skipped.

## Consequences

- Nothing changes in 40seah: its list of shitos, its nightfall and its texts are as they were. "Help" and "Sources" moved
  to `:shell`, where both apps read them.
- A new preset is one entry in `ZmanimPreset.ALL` and its name in three languages. A new version of KosherKotlin that
  adds a shita fails a test until it is listed.
- A correction to a preset reaches everyone who goes by it, but for a zman he changed himself.
- Netz and shkiah by the height of his town, and the Chassidish presets, come later.
