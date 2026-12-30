# 0169. The Sephardi minhagim count ninety days of a pregnancy

- Status: Accepted; amended by [0170](0170-a-vest-kavua-missed-in-a-pregnancy-counts-by-each-sefer.md)
- Date: 2026-12-30
- Amends: [0034](0034-outside-review-engine-fixes.md) (the three months of a pregnancy are Hebrew months),
  [0044](0044-shulchan-aruch-and-sephardi-presets.md) (the values of the Sephardi presets),
  [0105](0105-kosherjava-3-1-is-the-zmanim-reference.md) (how those months are counted from a 30th) and
  [0143](0143-minhagim-in-groups-and-a-general-ashkenazi-one.md) (no other preset takes `AFTER_90_DAYS`)

## Context

Only for 40seah. Vestos stop in a pregnancy after three full months from the last mikvah night. The app counted them
as three Hebrew months, except for General Ashkenazi, and R. Mordechai Willig after it, which have the ninety days of
Shiurei Shevet Halevi. When the texts for the Mekoros pages were written,
the sefarim of the Sephardi minhagim were found to say ninety days too:

- on Shulchan Aruch, Yoreh Deah 189:33, Derech Bas Ami p. נב ("דהיינו תשעים יום");
- R. Ovadia Yosef, Taharas Habayis Hakatzar 2:10, p. לא ("(תשעים יום)");
- R. Mordechai Eliyahu, Darchei Taharah p. פד ("(כל זאת עד 90 יום מליל טבילתה – עבורה)").

## Decision

- **Ninety days for the three Sephardi presets.** The owner decided on 30 December 2026. `vestos.in-pregnancy` is
  `AFTER_90_DAYS` for `shulchan-aruch`, `ovadia-yosef` and `mordechai-eliyahu`. They are counted from the last mikvah
  night, as before. R. Mordechai Eliyahu writes so of a woman with no vest kavua. That it is so with one too, and for
  the other two presets, is inferred.
- **The others stay as they are.** Bneh Beisecha, for Chassidish, writes of months. For Chabad, Taharah Kehalachah
  brings both ways and does not decide. General Ashkenazi and R. Mordechai Willig have ninety days already.

`SephardiPresetsTest` tests it.

## Consequences

- Vestos go on for up to three days longer, most often one or two, and never stop sooner: three Hebrew months are at
  most ninety days.
- A period in those added days now comes before vestos stop, so what it sets ends with them, as for any period before
  they stop. One seen once they have stopped is kept for its date and day 30, and for its interval from a period before
  it in the pregnancy. So in that case fewer days are kept than before.
- It changes days from entries already saved, so it is part of `Engine.RULES_NUMBER` 17, with
  [0168](0168-three-intervals-with-no-period-uproot-a-vest-kavua.md), and the release's notes have to say so.
