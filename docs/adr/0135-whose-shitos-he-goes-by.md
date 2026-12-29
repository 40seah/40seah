# 0135. Whose shitos he goes by: presets of KosherKotlin's own times

- Status: Accepted, amended by [0144](0144-one-set-of-groups-and-one-baal-hatanya-for-both-apps.md),
  [0151](0151-helps-pages-are-named-faq-and-mekoros.md),
  [0156](0156-netz-and-shkiah-as-seen-from-a-height.md)
- Date: 2026-12-28
- Amends: [0042](0042-the-zmanim-table.md), [0121](0121-kosherkotlin-first.md),
  [0126](0126-every-zman-and-its-strict-minute.md), [0132](0132-the-zmanim-app.md)

## Context

The zmanim app (ADR 0132) started everyone on one list of times and had no way to change it. The owner decided on 27
December 2026 that every zman starts as KosherKotlin sets it, that he can change any of them, and that one choice sets
them all: the Gra, Ba'al HaTanya or Ateret Torah. KosherKotlin has no presets. It says of each of its times whose shita
it is. The list of shitos both apps read had the common ones alone, 2 to 4 for a zman, where the library has up to 30.

## Decision

- **A preset is a list, not code.** `ZmanimPreset` names a shita for each zman, by its key. It says only what differs
  from the group it is `within`, or from the Gra's, which has the library's plain times where he has none: alos at 16.1°
  and tzeis at 8.5°. Ba'al HaTanya has the times the library labels with his name, with alos at 16.9° and tzeis at 6°,
  and Ateret Torah those with its name, tzeis too. The library has no alos and no times of chametz by Ateret Torah, and
  he is told the shita he goes by on each row. Candle lighting is 18 minutes in all three.
  A group is a preset too, to pick on its own. None is there yet: the owner asked for groups now, so that a tradition's
  presets can be added later, and `ZmanimPresetTest` holds one made up beside the lists.
- **Ateret Torah's tzeis is 40 minutes after shkiah, and 25 in Israel,** as the library's notes say he holds and the
  owner decided. The library starts at 40 everywhere, so `KosherZmanim` gives it the 25 for a place in Israel. It moves
  each of his times that go by the hours of the day: without it his sof zman Krias Shema there was almost 4 minutes
  too late. As the minutes change with the place, his tzeis is called by his name and not by its measure.
- **Shabbos and Yom Tov end at 8.5°, or at tzeis if it is later,** in every preset and by every tzeis he picks
  (`ZmanimPreset.END_OF_SHABBOS`). It is the end the Baal HaTanya's own calendar gives them (ADR 0122). The library says
  that Ateret Torah's minutes are for working out the other zmanim and that his calendars print no tzeis, and it
  warns against ending Shabbos by the earliest of the others. The page of tzeis says when they end. On a weekday they
  are his preset's tzeis, as the owner chose.
- **Misheyakir and the bein hashmashos of Rabbeinu Tam start off,** as the library marks no shita of theirs as the usual
  one. Only a zman his preset starts without can be turned off.
- **Every shita the library has can be picked,** of every zman there is a choice in. Chatzos is not one: the owner's
  list of what he can set leaves it out, and with it the library's two other ways of finding it. `LuachZman.shitos`
  stays the common ones, which is all 40seah offers, and `LuachZman.library` and `TZEIS_SHITOS` have the rest beside
  them. They are written out by key: a stored choice needs a name that never changes, and what the library warns of is
  in its notes, which nothing can read as the app runs. `LibraryShitosTest` fails when the library has one that the
  lists do not, and `KosherJavaOracleTest` compares each with KosherJava, but for the six it does not have. The two
  times for places near the poles are left out, as they are nowhere else.
- **A shita is called what the library calls it:** its measure for alos, misheyakir, tzeis (but Ateret Torah's) and bein
  hashmashos, and whose it is (`Authority`) for the times that go by the hours of the day. The English names are the
  library's (`LibraryZmanNamesTest`), but for "Gra". It has none in Hebrew or Yiddish, so those are ours. No two shitos
  of a zman read the same in any language.
- **Tzeis is one of the library's.** `TwilightRule.ByShita` stores it beside the minutes and degrees 40seah has, in the
  same row of the zmanim table. Nothing can be typed in, by the owner's decision.
- **Only what he chose is stored.** `ShitosKeeper` keeps the preset's key and a row for each zman he changed, on this
  phone alone. A preset he changed keeps its name and says how many he changed, and marks each. One row puts them back.
  Picking another preset replaces what he changed, and putting them back does too, so both ask first and name each.
- **Each zman's page has his shita first,** then the common ones by the clock, and every other one in a row that opens.
  Common are the usual ones and whatever a preset goes by. Each has its time today or why it has none, and what the
  library warns of (`ShitaWarning`): that it is only to be stricter, that it is not to be relied on without asking a
  rav, that it is only for great need, or that it is for around New York. The day's list has the warning too. Where it
  does not get dark, the day's list has midnight for his tzeis and says so; here his shita has no time, as the sun gives
  it none.
- **Chanukah candles.** He picks tzeis, where the app starts, 20 minutes after shkiah, or shkiah
  (`ChanukahLighting`, ADR 0127), and the evening's time is on the day's list. On Erev Shabbos it is before the
  Shabbos candles and on Motzei Shabbos never before Shabbos ends.
- **Help tells and does not rule.** It has a page on how zmanim are rounded (ADR 0126) and one on when Chanukah candles
  are lit, each with its sources in Yisroel Vehazmanim. The setting each explains links to it. On rounding: vol. 2, ch.
  7, siman 2, pp. 919-920; vol. 1, siman 7, ch. 3, p. 64, and siman 34, ch. 2, p. 468. On Chanukah: vol. 1, siman 55,
  ch. 1, pp. 642-649, and ch. 7, p. 659, for Erev Shabbos, and siman 25, ch. 3, p. 381, for the Levush. A test holds the
  help's two lists to the side each zman is rounded to.
- **The first run asks for a preset last,** with the Gra marked, and it can be skipped.

## Consequences

- Nothing changes in 40seah: its list of shitos, its nightfall and its texts are as they were. "Help", "Sources"
  and "Replace" moved to `:shell`, where both apps read them.
- A new preset is one entry in `ZmanimPreset.ALL`, its `Authority` where there is none yet, and its name in three
  languages. A new version of KosherKotlin that adds a shita fails a test until it is listed.
- A correction to a preset reaches everyone who goes by it, but for a zman he changed himself.
- Netz and shkiah by the height of his town, and the Chassidish presets, come later.
