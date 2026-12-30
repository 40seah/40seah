# 0011. The halachic engine: one pure function, every rule a setting, working defaults

- Status: Accepted (parts extended by ADR 0017; the preset is Chassidish since [0028](0028-chassidish-preset.md)); most
  rules are fixed in code since [0031](0031-booklet-rules-fixed-in-code.md); the button no longer opens a pending
  shailah since [0034](0034-outside-review-engine-fixes.md); the open cycle follows where she is now since
  [0082](0082-the-open-cycle-follows-where-she-is-now.md); amended by
  [0129](0129-a-question-before-a-hefsek-is-kept-and-a-bedikah-not-clean-moves-it.md),
  [0150](0150-the-rulings-that-needed-a-calculation-of-their-own.md) and
  [0168](0168-three-intervals-with-no-period-uproot-a-vest-kavua.md)
- Date: 2026-12-12

## Context

M2 builds the engine that turns entries into niddah days, the seven days, mikvah night and onahs. The spec leaves many rules open where poskim differ, and the MVP needs a default for each. Users also need a way to record a shailah, such as a questionable bedikah, and its answer.

## Decision

- `Engine.computeTimeline(entries, settings, place, from, to)` is a pure function. It returns status periods that tile time (permitted, niddah, seven days, before mikvah), onahs, cycles and flags. `Engine.status` derives the Today screen and the button's next entry from it. `Engine.previewShailah` shows what an answer would change before it is saved. The whole history is walked on every call, and only the output is limited to the range. A 5-year history takes about 25 ms on a laptop JVM.
- Every rule is a field of `HalachicSettings`, and `SettingsCodec` stores each one as its own key. Standard Ashkenazi is a fixed preset. Custom starts as a copy of it with every value editable.
- Onahs are named by Hebrew day and onah (`OnahSlot`), so the day arithmetic is exact. Projected onahs take their times from the place the user is now; entries use their own place.
- Several vestos on one onah merge into one onah with a list of reasons. Each reason names its entries, so the day card can explain it.
- The engine flags cases instead of deciding them: bein hashmashos sightings, a late or early hefsek, an early mikvah, mikvah night on Yom Tov, Yom Kippur or Tisha B'Av, an onah on mikvah night, missing entries, pregnancy, birth and miscarriage, and pending shailahs.
- A shailah is an entry whose answer is saved on the same row: pending, continue, or niddah. While it is pending, the count goes on, the button opens the shailah, and the calendar can mark the time until mikvah night as pending. A "niddah" answer counts as a sighting at the shailah's time.
- Working defaults, each a setting:
  - Onah beinonis is the sighting's onah on day 30 (the sighting day is day 1), plus day 31. Day 31 gets no or zarua of its own.
  - Haflagah is counted in days from period start to period start, in the same onah. A shorter interval does not uproot a longer one, which stays until a period passes it.
  - Yom hachodesh is kept for each sighting, even if another period comes first. After a sighting on the 30th, when next month has no 30th, it moves to the 1st of the following month.
  - Or zarua is kept for every veses.
  - A simple veses kavua needs three matches in the same onah: three equal intervals, or three months in a row on one date. It is uprooted after three misses. While one is in effect, onah beinonis is not kept.
  - A bein hashmashos sighting keeps vestos from both onahs it could belong to. It counts the hefsek days from the later day.
  - The hefsek is on day 5 at the earliest. The deadline is sunset, or candle lighting on the eve of Shabbos or Yom Tov. After a sighting in the seven days, a new hefsek is allowed the same day, and that sighting starts vestos.
  - A shailah answered "niddah" starts no vestos.
  - A sighting 14 or more days after a period began, with no hefsek or mikvah between, starts a new period and is flagged. This lets past periods be entered as sightings alone.
  - After pregnancy, birth or miscarriage, vestos pause until the first period after a birth or miscarriage, then restart from that period alone.

## Consequences

Changing a default is a value edit plus updated fixtures, never a code change. Golden fixtures in `engine/src/jvmTest/resources/fixtures` are the acceptance tests; real histories checked by a rav replace the synthetic ones. Dilug and other complex patterns, nursing, stain rules, and haflagah counted in onahs are left for phase 2.
