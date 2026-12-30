# 0031. Rules the booklet settles are fixed in code

- Status: Accepted; amended by [0041](0041-presets-as-layers-bneh-beisecha.md), with the sources in
  [docs/presets/chassidish.md](../presets/chassidish.md), and by [0048](0048-two-presets-offered-for-now.md), which
  lists the rules only on Custom's page, and by [0075](0075-halachic-numbers-are-named-outside-the-calculator.md),
  which names their numbers outside the calculator, and by
  [0086](0086-the-stricter-side-until-her-rav-answers.md), which makes a missing bedikah on day 1 or 7 and uprooting
  a vest kavua settings, and by [0088](0088-the-bedikos-she-keeps-are-her-ravs-instruction.md), which lets her keep
  fewer bedikos, as her rav tells her, by [0122](0122-the-chabad-presets-own-times.md), where Shabbos may end
  after nightfall, and by [0145](0145-a-preset-by-rav-willig-under-general-ashkenazi.md), which makes
  an early period, one return and a reminder bedikah settings, and by
  [0152](0152-the-app-sets-every-vest-kavua-by-itself.md), where every vest kavua is set by itself
  and Custom can leave it out, and by
  [0156](0156-netz-and-shkiah-as-seen-from-a-height.md), where the zmanim app reads the heights the city list kept,
  by [0158](0158-mekoros-has-a-page-for-each-halacha-and-minhag.md), where Mekoros has a page for each halacha, and by
  [0168](0168-three-intervals-with-no-period-uproot-a-vest-kavua.md), by which three intervals with no period uproot a
  vest kavua of an interval
- Date: 2026-12-14

## Context

After [0028](0028-chassidish-preset.md) the Custom card had 63 rules. Most were there so that a future preset
(Sephardi, Litvish, Chabad) could set them differently; nobody uses the app yet, and none of those presets is
planned for the MVP. The owner reviewed every rule against Rabbi E. Blasz, *The Code of Jewish Family Purity*
(14th edition), on 13 and 14 December 2026 and chose to keep a rule as a setting only where the booklet leaves it to
custom or to the phone, and to fix the rest at the booklet's value. A preset that needs one of them later brings the
setting back with it.

## Decision

- **Five rules stay settings:** nightfall, candle-lighting minutes, the mikvah night after a rest day, yom hachodesh
  after a missing 30th, and how a vest kavua is activated.
- **Yom Tov goes by the place:** one day where the time zone is Israel's, two elsewhere, with no setting to force
  either.
- **Two bedikos a day, always:** morning and before sunset (YD 196:4; p. 31), named Morning and Afternoon. The number
  is no setting: the bedikos are a record in their slots and change nothing, except that a day 1 or day 7 with none
  is always warned of (pp. 32 to 33). This replaces [0030](0030-two-bedikos-a-day-at-most.md)'s 0 to 2.
- **Nightfall and havdalah are one setting.** Nightfall ends bein hashmashos, sets mikvah night and ends Shabbos and
  Yom Tov (72 minutes by default, as the project already decided for both). The Zmanim tab names the nightfall row
  Havdalah on the day a Shabbos or Yom Tov ends.
- **Patterns are always suggested.** The switch to stop suggesting vest kavua patterns is gone: turning it off could
  hide a kavua she must keep, and ignoring a pattern already silences it for good.
- **Fixed in code, with the page beside each constant** (`TimelineCalculator`'s companion, `HalachicClock`).
  [0041](0041-presets-as-layers-bneh-beisecha.md) makes each onah and vestos rule below a setting again:
  - Onahs run sunrise to sunset and sunset to sunrise, at sea level (pp. 25 and 63). The night begins at sunset.
  - Five days before the hefsek (p. 25), and after a niddah answer to a shailah; the hefsek the same day after a restart
    in the seven days (pp. 33 to 34). The hefsek is due by sunset, or candle lighting before Shabbos or Yom Tov (pp. 26
    to 27).
  - A mikvah night on Yom Kippur or Tisha B'Av moves to the next night (p. 49).
  - A pending shailah keeps her separated until it is answered (p. 24). A shailah answered niddah sets no vestos: a
    shailah is a stain, not the start of a flow (Bneh Beisecha, p. 91, par. 7; the owner's ruling of 14 December); a
    missing bedikah on day 1 or 7 is always warned of; the missing-entries reminder comes after 14 days.
  - Onah beinonis on days 30 and 31, each in the sighting's onah, however long the cycles (pp. 65, 66 and 79). Haflagah
    in days, onset to onset (p. 66), kept until a longer interval passes (pp. 71 and 82). Yom hachodesh in the onah,
    carried a month when it falls during a later flow (pp. 85 and 91). Or zarua before every vest, day 31 included, also
    on mikvah night (pp. 63 and 68).
  - A vest kavua: three times (p. 67), the same onah, the first sighting in that onah too (p. 80), uprooted by three
    misses (p. 69), an early period is not a miss, back after one return, a dilug date carries across months; no other
    vest and no onah beinonis beside it.
  - A sighting at bein hashmashos sets vestos from both onahs, the cautious reading of a time the booklet says to note
    and ask about (p. 84); a sighting in the seven days sets vestos; none are skipped after a sighting.
  - A bedikah is required after an onah beinonis on day 30 and after a vest kavua, a reminder after the others, and none
    after day 31 (pp. 63 and 68).
  - Vestos stop in pregnancy from three months, and for 24 months after a birth (p. 75); a sighting then counts as an
    irregular period only, never toward a vest kavua.
  - The onah restricts relations and affection (p. 63). The engine never modelled what an onah restricts, so the setting
    for it had no effect and is simply gone.
- **Two defaults change:** the first sighting of a vest kavua of an interval must be in the same onah as the three
  that follow (p. 80), which was off; and after a sighting on the 30th before a 29-day month, yom hachodesh keeps
  that month's 29th, the 1st after it and the 30th of the next month that has one, even after another period in
  between (`MissingMonthDay.BOTH_AND_NEXT_30TH`), which kept the 1st only. The booklet is silent on the 30th; this
  follows Bneh Beisecha (p. 91 and note 3) as the cautious reading, and stays a setting because the poskim differ
  (Maharai Steif does not require the later 30th).
- **Help, Sources.** Settings gains a Help section whose Sources card lists rulings where the poskim differ, each
  opening a card with the ruling and its source (`Source` in `ui/settings/Sources.kt`). A rule with a source links
  to it from its own card. The missing 30th is the first.
- **Minhag and Custom are separate pages.** The Minhag card lists every preset and shows the values of a named one,
  which cannot be changed. Custom opens its own page: a "Start from" choice of the named presets (`PresetId.bases`),
  then every rule under its topic's heading. Choosing a base sets every rule to that preset's values and is stored as
  `custom-base`; choosing the base already chosen does nothing, so a tap cannot wipe her changes. A "Reset to" row at
  the foot of the page sets every rule back to the base's values, after a confirmation. A base this version does not
  know reads as the default, since every rule value is stored too. Both lists come from `PresetId` and
  `SettingsCodec.rules`, so a new preset or rule appears on them with no screen change; it needs only its strings
  (`preset_<key>`, `rule_<key>`). The topic drill-in pages are gone, since five rules fit on one page.
- **Pattern keys lose their unit.** A haflagah is always in days, so `haflagah:28:0:day:days:1` is now
  `haflagah:28:0:day:1`. A kavua decision saved by a development build under the old key is no longer matched; no
  released build ever wrote one.

## Consequences

Stored values for removed rules are ignored when read, like any unknown key, so no migration is needed. The engine,
Custom page and strings are smaller, and `TimelineCalculator` no longer branches on rules no preset sets. A future
preset that disagrees with the booklet on any fixed rule must first make it a setting again, with its source. Zmanim are
at sea level, so elevation is gone from `Place`, the entries table (schema 2, migration `1.sqm`), the sync record, saved
places and the engine. Only the city list keeps each town's elevation, at the owner's request, for zmanim opinions that
will use it; the reader skips it until then. `elevation_m` was an optional record field, so the sync format stays at
version 1 and older backups still read.
