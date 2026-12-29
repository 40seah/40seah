# 0156. Netz and shkiah at sea level, or as seen from a town's height

- Status: Accepted
- Date: 2026-12-29
- Amends: [0031](0031-booklet-rules-fixed-in-code.md), [0135](0135-whose-shitos-he-goes-by.md)

## Context

For the zmanim app alone. Both apps count netz and shkiah at sea level (ADR 0031), and the city list has kept each town's
height for a zmanim opinion that would use it. From higher up the sun is seen earlier in the morning and later in the
evening, by 4 to 5 minutes in Yerushalayim, and the luchos printed there go by that.

Yisroel Vehazmanim, vol. 2, ch. 7, siman 1, has the shitos. Luchos count by sea level, and it is not clear that halacha
goes by it (p. 908). In a town on a mountain Rav Yechiel Michel Tukachinsky leans to what is seen there (also his Bein
Hashmashos, ch. 7, p. 60), and Rav Isser Zalman Meltzer to the level shkiah, to be strict (item 8, pp. 913-914). The
sefer concludes that it is accepted to go by the highest place in the town, and that all the luchos of Yerushalayim do so
(item 10, pp. 914-915). Tzeis, alos and chatzos go by sea level everywhere (item 12, p. 916).

The owner decided on 26 December 2026 that this is a setting, and on 29 December 2026 that the height is offered in Eretz
Yisroel only.

## Decision

- **It starts at sea level.** In Settings, Zmanim, "Netz and shkiah" has both choices, each with its times today. The
  card is there only where the height changes something: in Eretz Yisroel, in a town above the sea.
- **Only netz and shkiah move,** and what is told as shkiah itself: an alert before it, a fast that begins with it, and
  Chanukah candles by it or 20 minutes after it. `DayZmanim` has the pair as it is seen (`seenSunrise`, `seenSunset`)
  beside the level one, which every other time is still counted from: alos, the hours of the day, candle lighting and
  tzeis, and what day it is.
- **KosherKotlin works out the height,** from the same calculator with the town's elevation. It takes the land around to
  lie at the sea's level, and does not know of hills that hide the sun, which Help says.
- **The height belongs to the clock, not to the rules.** `HalachicClock` takes a `PlaceHeight`, a height with the one
  place it is of, so another place is never seen from it. `TimeRules` are also 40seah's, whose stored rules would have
  had to change.
- **The height is the nearest town's,** from the city list in the app (`PlaceIndex.heightAt`), where a place is close
  enough to be named after it. Nothing is asked of the phone or the network.
- **It is kept on the phone** with its place (`place-of-height`, `height`), so that alerts need not open the city list.
  `LuachModel.learnHeight` reads it when the Zmanim page opens, and after a move while he goes by it. Until then the new
  place is at sea level. `netz-by-height` is his choice, which a preset leaves alone.

## Consequences

- 40seah is as it was: its clock has no height.
- The city list takes about 700 KB more memory while it is open.
- A luach by the highest place of a town can still differ by some seconds.
- Left for later: heights outside Eretz Yisroel, where a high plain is not seen as a mountain is, and the sun as it is
  seen over hills.
