# 0147. Each minhag follows its own sefer, and a rav is asked only where it sends her to one

- Status: Accepted, amended by [0150](0150-the-rulings-that-needed-a-calculation-of-their-own.md),
  [0152](0152-the-app-sets-every-vest-kavua-by-itself.md),
  [0154](0154-an-onah-a-trip-made-shorter-goes-by-her-minhags-sefer.md),
  [0162](0162-the-app-answers-for-each-minhag-and-leaves-no-rule-to-her-rav.md) and
  [0163](0163-an-onah-after-a-trip-is-a-setting.md),
  amended by [0164](0164-days-with-no-bedikah-and-one-after-sunset-by-each-sefer.md)
- Date: 2026-12-28
- Amends: [0028](0028-chassidish-preset.md) (its question on equal intervals in mixed onahs is gone),
  [0044](0044-shulchan-aruch-and-sephardi-presets.md) (the Sephardi values and dawn),
  [0082](0082-the-open-cycle-follows-where-she-is-now.md) and
  [0084](0084-a-vest-onah-after-travel-east-asks-a-rav.md) (where the two notes after a flight are shown, and the
  check of a hefsek after candle lighting, which is gone),
  [0086](0086-the-stricter-side-until-her-rav-answers.md) (which questions keep a stricter side),
  [0087](0087-her-ravs-answers-are-saved-beside-the-preset.md) (what is asked, and what Custom may change) and
  [0143](0143-minhagim-in-groups-and-a-general-ashkenazi-one.md) (`THREE_PERIODS_IN_FULL` is not General Ashkenazi's
  alone)

## Context

Only for 40seah. ADR 0086 took the stricter side of nineteen questions until her rav answers, for almost every minhag,
also where its own sefer rules. Lines on Today and the calendar said "ask your rav" under every minhag alike. On 28
December 2026 the owner had each question looked up in the sefarim of each minhag, on the page images, and decided:
always follow the sefer, also where it is the more lenient side. Each ruling, with its page, is in its cell of
`docs/presets/presets.md`.

## Decision

- **A minhag asks a rav only where its sefer sends her to one, or has no ruling.** A cell says so with "left to her
  rav". `RavQuestion` is a question whose answer she can save. `RavLine` is new: what only a line says, as the answer
  depends on what happened to her, such as a hefsek after sunset. Both are read as `HalachicSettings.openForRav`.
  `PresetTableTest` holds what each minhag leaves open.
- **Where the ruling itself is to ask,** the engine sends her to a rav without either: by an option that says so
  (`ASK_RAV` in five rules, and `EARLIER_DAY` for a sighting in Rabbeinu Tam's bein hashmashos, BB 14:3 n. ז), when a
  day the count hangs on has no bedikah and she cannot be asked about it, for a mikvah before its time, and after a
  miscarriage.
- **An onah that a flight makes begin sooner** still has its line in every minhag but R. Mordechai Eliyahu's, though
  some of their sefarim rule on it (NG Niddah 85:7; SSH 184:2:7): what they rule needs a calculation the app lacks.
- **The values that change:**

  | Rule | Minhag | Now |
  |---|---|---|
  | `vestos.weekday-vest` | Chassidish, the three Sephardi | A vest kavua at three periods, once she accepts it; an interval from the fourth |
  | `vestos.weekday-vest` | Chabad | Kept lechumra at three periods; an interval from the fourth |
  | `vestos.findings-set-a-vest` | Chassidish | Blood on a bedikah three times sets a vest kavua in full |
  | `separation.bedikah-from` | Chassidish, Chabad, the three Sephardi | A bedikah counts from dawn (General Ashkenazi's did already) |
  | `vestos.onah-before-beinonis` | Chassidish | The onah before day 30 is not kept |
  | `separation.moved-onto-yom-tov` | Chassidish, General Sephardi, R. Ovadia Yosef | A moved mikvah night stays on Yom Tov night |
  | `vestos.kavua-past-a-short-month` | Chassidish | Three 30ths past a month without one set a vest kavua in full |
  | `vestos.kavua-past-a-short-month` | Chabad | They set none: `MONTHS_IN_A_ROW`, a new option |
  | `vestos.kavua-within-24-months` | Chabad, General Sephardi | None is set in the 24 months after a birth |
  | `time.dawn` | The three Sephardi | A tenth of the day before sunrise: `SEASONAL_MINUTES_72`, a new option, KosherKotlin's `alos72Zmanis` |

  R. Mordechai Eliyahu takes two of these from General Sephardi, a moved mikvah night and the 24 months, where his other
  rulings leave them with nothing to change.
- **A bedikah from dawn goes by the later dawn** where the sefer names no measure, for Chassidish and General Ashkenazi:
  16.1°, or 72 minutes, while mikvah night still ends at 19.8°. Yisroel Vehazmanim 1:6, p. ב, leaves the measure
  undecided and is stringent both ways: what has to end by dawn goes by the earlier one, and what has to be done by day
  by the later one. So for General Ashkenazi a bedikah counts later than it did, in New York by some twenty minutes in
  winter and thirty-five in summer.
  `HalachicClock.dawnForTheDay` gives it.
- **The app reminds of the morning bedikah from sunrise,** and gives one checked off no earlier time, for every minhag:
  from dawn it counts, but best is after sunrise (BB 16:1 n. ב, p. קצו; SSH 196:4:1; NG Niddah 57:1). For the Sephardi
  minhagim that is the app's own choice, as it was: she may check from dawn lechatchilah (TH 2, 13:5 note).
- **A weekday vest gives way to the interval at its fourth period,** also where three kept it only lechumra: the sefarim
  that ADR 0086 read as keeping both say so (BB 30:2; TK 24:78). A weekday vest kept lechumra from sightings in the 24
  months after a birth does not, as the interval is kept only lechumra too: both are kept.
- **The lines say the ruling.** A hefsek after sunset counts only for the next day, and a sighting in bein hashmashos
  counts as a night sighting. Each such flag has a twin ending in `_ASK_RAV` for the minhagim that leave it open. Where
  Today has two to choose from, a hefsek that did not count at all comes first, then a line that asks, then one that
  only tells. Vestos paused says for what (`StatusLine.PredictionsPaused.by`): a pregnancy, a birth or a miscarriage,
  and only the last still says to ask.
- **Patterns of a vest kavua are hers to accept.** The page says to ask a rav first only for Chabad, whose sefarim do so
  for a pattern that moves by steps or comes every second month (KDT 8:16).
- **His answers stay in force** over the new rulings (ADR 0087). Where he said to ask him each time, the question is
  still raised, and a rule that this record gave a minhag another value for keeps its stricter side meanwhile, by
  `Rule.whileAsked`, also where her minhag never left it open. A value that is stricter still stays, her own on Custom
  too. So does the Sephardi dawn, for the end of mikvah night too: by 19.8° a bedikah would count sooner. The other
  rules keep the value they have, as before.
- **Custom** follows its base in every rule she did not set herself, and shows the rules that are no longer left to her
  rav, so that she can change them.
- **Gone:** the question of day 31 as her only day of onah beinonis, which no minhag reaches, and three notices that no
  screen showed: two about a vest kavua, and one for a hefsek between candle lighting and sunset, which counts.

`PresetTableTest`, `SettingsTest`, `KavuaTest`, `RavAnswersTest`, `TodayViewTest` and the golden fixtures 31 to 36, 40
and 107 to 118 hold these.

## Consequences

- Some past days, onahs and mikvah nights come out differently, so `Engine.RULES_NUMBER` goes up to 11: the card after
  the update shows which entries now count for another day, and a couple who share have to update both phones.
- Until now a weekday vest was kept by itself, lechumra. For Chassidish and the Sephardi it now waits for her to accept
  it, as every such pattern does (ADR 0017), and Today points to it.
- No minhag has been reviewed by a rav, and the app goes on saying so.
- The zmanim app stays as it was: the new dawn is only for what 40seah counts, and the zmanim shown are the same.
- Later: the rulings that need a new calculation, such as a miscarriage after day 40, then an onah in which she flies.
