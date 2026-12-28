# 0127. What today is, and the days of the far north

- Status: Accepted,
  amended by [0132](0132-the-zmanim-app.md)
- Date: 2026-12-27
- Amends: [0121](0121-kosherkotlin-first.md), [0126](0126-every-zman-and-its-strict-minute.md)

## Context

The zmanim app says what today is: a fast, a night of the Omer or of Chanukah, the time of Kiddush Levana, Shabbos
Mevorchim with its molad, Vesein Tal Umatar and Daf Yomi. It is also used where the sun does not set, does not rise or
does not go down far enough for nightfall, and there the owner decided on 27 December 2026 to follow the majority of
poskim. 40seah's clock fills in times of its own on such days (ADR 0010).

## Decision

- **KosherKotlin says what a day is.** `CalendarDay` reads the fast, the Omer, Chanukah, Shabbos Mevorchim, Vesein Tal
  Umatar and the names of the day's dapim from it, and `KosherJavaOracleTest` compares each with KosherJava. Only the
  weeks and days of the Omer are worked out here, as the library has only its number.
- **The molad is the coming month's** (`comingMolad`). On Shabbos Mevorchim the library's own is still the month that is
  ending, and what is announced is the next.
- **The library has no time for when a fast begins and ends or when Chanukah candles are lit,** so `Observances.kt`
  says which of its times each goes by. A fast is from dawn (Orach Chaim 564:1) to nightfall (562:1), and Tisha B'Av
  from sunset (553:2). The Omer is counted from nightfall (489:2) and all night (489:1), to dawn. Where the sun stays
  above the chosen dawn it is the clock's own: 16.1° or the minutes before sunrise, whichever is earlier, and by the
  minutes alone where the sun does not reach that either.
- **Chanukah candles are lit at nightfall,** by the owner's decision of 27 December 2026, or 20 minutes after sunset
  or at sunset for who chooses so (`ChanukahLighting`; Yisroel Vehazmanim vol. 1, siman 55, pp. 642-649 and 659). On
  Friday they are lit at candle lighting, before the Shabbos candles (Orach Chaim 679:1), and after Shabbos never
  before it ends.
- **Kiddush Levana has one time for the month,** by the two shitos chosen (ADR 0126). Far west of Yerushalayim three
  days after the molad can fall on the month's first night, a civil day before its first. Only a time that falls by day
  moves: a beginning to nightfall, and an end back to dawn, or to the nightfall before it where dawn comes first, by the
  days below. Day begins at dawn by the shita he goes by, or at 16.1° where that is in minutes and the sun does not
  rise, and an end by day goes back to the same. KosherKotlin moves it by one civil date's dawn and nightfall, which
  misses a nightfall after 12 AM. Where the sun does not rise and nightfall is in minutes, it is night for this once the
  sun is 16.1° down, as at the first dawn, by the owner's decision of 27 December 2026. That only tells whether a time
  moves, and is never itself the beginning.
- **One function says what the sun does on a day,** `HalachicClock.sunDay`, by the day at the place:

  | `SunKind` | The day goes by |
  |---|---|
  | `ORDINARY` | Its own times |
  | `NEVER_DARK`: it sets, but does not reach a nightfall or havdalah in degrees | Its sunset, and the library's solar midnight for the one it does not reach (Yisroel Vehazmanim vol. 1, siman 21, pp. 314-317) |
  | `NEVER_SETS` | The Ben Ish Chai's sunset, when the sun is due west (Rav Pealim vol. 2, Sod Yesharim 4), and solar midnight for nightfall (Teshuvos Vehanhagos 1:315 and 5:84): the stricter of both at each end |
  | `NEVER_RISES`, with some light | Nightfall by degrees; no sunset and no candle lighting (Yisroel Vehazmanim vol. 1, p. 315) |
  | `ALWAYS_DARK`: past nightfall all day | No time, not dawn either, as no accepted opinion was found |

- **A nightfall in minutes stands wherever the sun sets.** Without a sunset to count from it is solar midnight when
  the sun never sets, and has no time when it never rises, nor has the end of Shabbos, which is never before
  nightfall. It cannot say whether such a day is dark, so the library does: when the sun does not reach even 16.1°.
- **No time is made up.** Without a sunrise there is no dawn by minutes, so a fast where the sun never sets has an end
  and no beginning. On a night so short that dawn by minutes comes before nightfall, the Omer has a beginning and no
  end. Kiddush Levana that falls by day has no beginning where there is no nightfall.

## Consequences

- Nothing in 40seah changes: its days still go by `HalachicClock.boundaries`. Its own far north is for later.
- The list of a day has Kiddush Levana by these same rules (`luachBySun`). 40seah does not show it (ADR 0144).
- The facts have no screen yet. The cards that show them, and which one leads, come with the zmanim app's Today page.
