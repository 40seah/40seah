# 0157. A compass for davening

- Status: Accepted, amended by [0165](0165-the-compass-says-when-it-may-be-off.md)
- Date: 2026-12-29
- Amends: [0139](0139-the-zmanim-apps-today.md)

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
  Yerushalayim. Elsewhere, and where Yerushalayim is almost straight north (within 22.5 degrees, as from Johannesburg),
  Yerushalayim starts large. It is mizrach also where Yerushalayim is almost straight south, as from Kyiv. The 22.5
  degrees are the app's own; no sefer is cited for them. The large mark goes by the place he is in until the user picks
  one for everywhere (`compass-large`), and again when he picks "By your place".
- **Yerushalayim starts by the map,** and can go by the shortest way (`compass-line`). Which mark starts large is always
  by the map, so a change of the line does not turn the marks around.
- **In Eretz Yisroel there is one mark,** Yerushalayim, and nothing to choose. **In Yerushalayim and right beside it
  there is none:** a phone's place is known to about two kilometers, so an arrow to the Makom Hamikdash could be wrong.
  The page says so. That is within 7 kilometers of the middle of the city
  (31.782, 35.222). Ma'ale Adummim and Mevasseret Tzion are outside it as the city list has them, though their near sides
  are within it for one who goes by his phone's place. A direction is to the Dome of the Rock (31.778, 35.2354), where
  the Even HaShesiyah is held to be; no sefer is cited for the point.
- **KosherKotlin works out both lines** (`getRhumbLineBearing`, `getGeodesicInitialBearing`), and `Place.facing` is the
  one place that asks it. Nearly opposite Yerushalayim the shortest way has no answer, and the app says so.
- **The phone's compass is an extra.** `PhoneCompass` gives which way the phone points, by true north. It is read only
  while the page is open and in front, needs no permission, and nothing of it is kept. It is the way the top of the
  screen points, and once the phone is held up, the way its back does, since the top is then at the sky. Without one,
  the dial stands with north at its top and the directions are still told in degrees.
- **It is a page, opened from an icon in Today's pull-down** and nowhere else: the owner wanted no tile on Today and no
  row in Settings (29 December 2026). What it goes by is chosen on the page itself.
- **Help has every shita with its source.**

## Consequences

- A phone's compass can be off near metal or a magnet. The page says so when the phone does, and Help says it always.
- The iPhone app has no compass until its shell gives a `PhoneCompass`.
