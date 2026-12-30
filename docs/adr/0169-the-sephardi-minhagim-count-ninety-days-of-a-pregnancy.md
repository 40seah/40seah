# 0169. The Sephardi minhagim count ninety days of a pregnancy

- Status: Accepted
- Date: 2026-12-30
- Amends: [0034](0034-outside-review-engine-fixes.md) (the three months of a pregnancy are Hebrew months) and
  [0044](0044-shulchan-aruch-and-sephardi-presets.md) (the values of the Sephardi presets)

## Context

Only for 40seah. Vestos stop in a pregnancy after three full months from the last mikvah night. The app counts them as
three Hebrew months, except for General Ashkenazi, which has the ninety days of Shiurei Shevet Halevi
([0143](0143-minhagim-in-groups-and-a-general-ashkenazi-one.md)). When the texts for the Mekoros pages were written,
the sefarim of the Sephardi minhagim were found to say ninety days too:

- on Shulchan Aruch, Yoreh Deah 189:33, Derech Bas Ami p. נב ("דהיינו תשעים יום");
- R. Ovadia Yosef, Taharas Habayis Hakatzar 2:10, p. לא ("(תשעים יום)");
- R. Mordechai Eliyahu, Darchei Taharah p. פד ("(כל זאת עד 90 יום מליל טבילתה – עבורה)").

## Decision

- **Ninety days for the three Sephardi presets.** The owner decided on 30 December 2026. `vestos.in-pregnancy` is
  `AFTER_90_DAYS` for `shulchan-aruch`, `ovadia-yosef` and `mordechai-eliyahu`. They are counted from the last mikvah
  night, as before.
- **The others stay as they are.** Bneh Beisecha, for Chassidish, writes of months. For Chabad, Taharah Kehalachah
  brings both ways and does not decide.

`SephardiPresetsTest` and the golden fixture 160 test it.

## Consequences

- Vestos most often go on a day or two longer, and never stop sooner: three Hebrew months are at most ninety days.
- It changes days from entries already saved, so it is part of `Engine.RULES_NUMBER` 17, with
  [0168](0168-three-intervals-with-no-period-uproot-a-vest-kavua.md).
