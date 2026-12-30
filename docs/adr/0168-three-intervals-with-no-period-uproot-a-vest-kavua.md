# 0168. Three intervals with no period uproot a vest kavua of an interval

- Status: Accepted; amended by [0170](0170-a-vest-kavua-missed-in-a-pregnancy-counts-by-each-sefer.md) and
  [0172](0172-for-r-ovadia-yosef-each-of-the-three-intervals-with-no-period-is-kept.md)
- Date: 2026-12-29
- Amends: [0011](0011-halachic-engine-and-defaults.md), [0028](0028-chassidish-preset.md) and
  [0031](0031-booklet-rules-fixed-in-code.md) (what the three misses that uproot a vest kavua are), and
  [0086](0086-the-stricter-side-until-her-rav-answers.md) (which of them need a bedikah)

## Context

Only for 40seah. A vest kavua is uprooted when its onah passes three times in a row with no period. One of a fixed
interval is counted from a period, so a woman who saw nothing for months had only one onah pass, and her next period
brought its day back, in every minhag. The Shulchan Aruch rules otherwise in 189:15 ("והוא הדין להפסיקה מלראות שלש
עונות"). It was found when its text for the Mekoros pages was written. By the owner's rule each minhag follows its own
sefer, also where that is the more lenient side (ADR 0147).

## Decision

- **Three intervals with no period uproot it.** A new rule, `vestos.kavua-with-no-period`, is
  `UPROOTED_AFTER_THREE_INTERVALS` in every preset. The sefer of each root preset, and of R. Mordechai Willig and R.
  Mordechai Eliyahu, is in its cell of `docs/presets/presets.md`, with the page. The other option,
  `KEPT_FROM_THE_NEXT_PERIOD`, is the Maharshal's, and what the app did.
- **The third ends on day 58 for an interval of 20.** Both days of each interval are counted, as Bneh Beisecha 8:12
  writes out. A period on that day itself, also by day for a vest of the night, comes before they passed. For Chabad,
  whose intervals are in onahs from the hefsek, three times as many onahs are counted, which is inferred.
- **She then keeps what one with no vest kavua keeps:** the date, the long interval and onah beinonis. A period on that
  interval again brings it back, as after three misses (`vestos.kavua-after-changes`). So it is for R. Mordechai Willig
  too, whose `GONE` is of periods that came off it: Am Mordechai p. קכו brings the Ramban that it comes back.
- **The second and the third day are never kept.** The Taz has her keep them; the Shach and the later poskim do not.
- **Only the first onah needs a bedikah,** by `vestos.kavua-uprooting`. Taharah Kehalachah 24:63 asks for a bedikah in
  every uprooting, and the Ramban writes "ובדקה ולא ראתה" of the first day. On the other two she keeps nothing, so
  nothing asks her to check. That is inferred.
- **A pregnancy uproots nothing.** Bneh Beisecha 22:8, note 18, writes that a vest of an interval, unlike one of a date,
  is not uprooted in the first three months. For the other minhagim that is inferred. The app cannot know when a
  pregnancy began, so one entered at any time before the next period counts from the last one.
- **Any period that came is one,** also one she set not to count for a vest kavua, or one beside a vest of findings: the
  sefarim speak of a woman who saw nothing. Such a pass is one miss, as before. One that a rav said does not count for
  vestos at all, such as from a medical cause, is none.
- **Time in which a vest waits is no miss.** For R. Mordechai Eliyahu one from before a pregnancy waits until 24 months
  after the birth. From a period within them no onah of it was expected, so none passed, neither one nor three. Nor is
  the first period after them a change, or a step of one that steps. One that does come on the interval is on it: "תראה
  פעם אחת בחייה באותה הפלגה" (Darchei Taharah p. עב). That is inferred.
- **Steps are left as they were.** The sefarim speak of a fixed interval; one that moves by steps goes on as before.

What is inferred here no sefer says. It is the app's own reading, which the owner accepts by merging this record.

`KavuaFinder` works it out, with `SetKavua.endOf` and `VestRecord.nothingSeenAfter`. `KavuaTest` and the golden fixtures
158 and 159 test it.

## Consequences

- Some days come out differently, more leniently on the vest's day and more strictly on day 30, also from entries
  already saved. So `Engine.RULES_NUMBER` goes up to 17, a couple who share have to update both phones, and the
  release's notes have to say so.
- `Kavua.uprootedFrom` of a fixed interval in effect is now a time ahead, when three intervals will have passed if no
  period comes, and no longer null. It is still null by the other option, for a vest that steps, in a pregnancy, and
  where the onah that passed needed a bedikah and had none.
