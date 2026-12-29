# 0157. A compass for davening

- Status: Accepted
- Date: 2026-12-29

## Context

For the zmanim app alone. One who davens faces Yerushalayim (Shulchan Aruch, Orach Chaim 94:1), and far away the poskim
do not agree which way that is. From Brooklyn there are three answers:

- **Mizrach, 90 degrees:** Aruch HaShulchan 94:7, and for America Rav Henkin (Gevuros Eliyahu, siman 43).
- **By the map, 96 degrees,** one direction the whole way: the Levush, brought in Mishnah Berurah 94:11, and Rav Shlomo
  Miller (in Gevuras Moshe on Bava Basra, p. 81).
- **The shortest way over the globe, 54 degrees:** Emunas Chachamim ch. 24, Mor Uktziah 150, Shulchan Aruch HaRav 94:2,
  and Rav Chaim Kanievsky (in Meir Oz, vol. 4, pp. 210 and 219).

Gevuras Moshe, pp. 68-70 and 81-84, brings all three. The owner decided on 27 December 2026 that the app starts with
what most people do and lets the user choose another.

## Decision

- **Two marks abroad, one of them large.** West of Eretz Yisroel mizrach starts large, with a smaller mark for
  Yerushalayim. Elsewhere, and where Yerushalayim is almost straight north, Yerushalayim starts large. The user can
  change the large mark (`compass-large`).
- **Yerushalayim starts by the map,** and can go by the shortest way (`compass-line`). Which mark starts large is always
  by the map, so a change of the line does not turn the marks around.
- **In Eretz Yisroel there is one mark,** Yerushalayim, and nothing to choose. **In Yerushalayim there is none:** a phone's
  place is known to about two kilometers, so an arrow to the Makom Hamikdash could be wrong. The page says so.
- **KosherKotlin works out both lines** (`getRhumbLineBearing`, `getGeodesicInitialBearing`), and `Place.facing` is the
  one place that asks it. Nearly opposite Yerushalayim, where it has no answer, neither has the app.
- **The phone's compass is an extra.** `PhoneCompass` gives which way the phone points, by true north. It is read only
  while the page is open and in front, needs no permission, and nothing of it is kept. Without one, the dial stands with
  north at its top and the directions are still told in degrees.
- **It is a page,** opened from its tile on Today or from Settings. The tile tells the direction in words and degrees,
  with no arrow, since one that stands still would point the wrong way. No tile is there at first.
- **Help has every shita with its source.**

## Consequences

- A phone's compass can be off near metal or a magnet. The page says so when the phone does, and Help says it always.
- The iPhone app has no compass until its shell gives a `PhoneCompass`.
