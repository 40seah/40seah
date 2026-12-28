# 0122. The Chabad preset has the Baal HaTanya's times

- Status: Accepted, amended by [0144](0144-one-set-of-groups-and-one-baal-hatanya-for-both-apps.md)
- Date: 2026-12-27
- Amends: [0031](0031-booklet-rules-fixed-in-code.md) (Shabbos may end after nightfall),
  [0042](0042-the-zmanim-table.md) (Custom's times start from its base's),
  [0083](0083-every-preset-in-one-table.md) (these times are in code), [0085](0085-the-chabad-preset.md) (Chabad's
  times) and [0086](0086-the-stricter-side-until-her-rav-answers.md) (Chabad's dawn)

## Context

Every preset counted by the same times: nightfall and the end of Shabbos 72 minutes after sunset, and dawn at 19.8°.
Chabad does not keep these. The owner asked on 27 December 2026 that its preset follow the Baal HaTanya's times in
KosherKotlin, and chose among them the same day.

## Decision

- **Chabad's times.** Nightfall is the sun 6° below the horizon (`tzaisBaalHatanya`), dawn 16.9° (`alosBaalHatanya`),
  and Shabbos and Yom Tov end at 8.5° (`tzaisGeonim8Point5Degrees`), as Chabad's calendars have it. Sunrise, sunset and
  candle lighting stay as for every preset.
- **The end of Shabbos comes with the preset** (`TimeRules.havdalah`), never before nightfall, and has no setting of its
  own yet. It and nightfall are in `Presets`, not read from the table, until they become settings of a preset.
  "Shabbos" on Today, the calendar's square, the Zmanim page and the silence of reminders go by it. Mikvah night and the
  seven days go by nightfall, on Motzei Shabbos too. The note before Shabbos or Yom Tov names their end for a mikvah
  night right after them, since she cannot go sooner.
- **Custom's times start from its base's,** and only what differs is stored (`ZmanimTable.rows`). Choosing Custom no
  longer brings the times of the preset last in use, and the app asks before replacing times only when she set some
  herself.
- **Where the sun never reaches the degrees,** or there is no sunset, nightfall and the end of Shabbos are the clock's
  own fallback, and the Zmanim page shows no time for them.
  Where it never reaches 16.9°, dawn is the earlier of 16.1° and 72 minutes before sunrise, as at 16.1°.

## Consequences

- `Engine.RULES_NUMBER` goes up. Calendars under Chabad, or a Custom based on it, are worked out again: in Brooklyn
  mikvah night begins about 40 minutes sooner and Shabbos ends 20 to 30 minutes sooner. No other preset's times change.
- The app saves a mikvah within half an hour of nightfall, so under Chabad nearly always before 72 minutes. After a
  change to a minhag of 72 minutes those already entered no longer count, and she may show as Apart, until she changes
  back or corrects their times. A past period saved for the night may likewise fall in bein hashmashos there.
