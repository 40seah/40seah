# 0146. Each minhag follows its own sefer, and a rav is asked only where it sends her to one

- Status: Accepted
- Date: 2026-12-28
- Amends: [0044](0044-shulchan-aruch-and-sephardi-presets.md) (the Sephardi values and dawn),
  [0082](0082-the-open-cycle-follows-where-she-is-now.md) and
  [0084](0084-a-vest-onah-after-travel-east-asks-a-rav.md) (where the two notes after a flight are shown),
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
  depends on what happened to her, such as a hefsek after sunset. Both are read as `HalachicSettings.openForRav`, and
  the engine asks nothing else. `PresetTableTest` holds what each minhag leaves open.
- **The values that change:**

  | Rule | Minhag | Now |
  |---|---|---|
  | `vestos.weekday-vest` | Chassidish, the three Sephardi | A vest kavua at three periods, once she accepts it; an interval from the fourth |
  | `vestos.weekday-vest` | Chabad | Kept lechumra at three periods; an interval from the fourth |
  | `vestos.findings-set-a-vest` | Chassidish | Blood on a bedikah three times sets a vest kavua in full |
  | `separation.bedikah-from` | Chassidish, Chabad, the three Sephardi | A bedikah counts from dawn |
  | `vestos.onah-before-beinonis` | Chassidish | The onah before day 30 is not kept |
  | `separation.moved-onto-yom-tov` | Chassidish, General Sephardi, R. Ovadia Yosef | A moved mikvah night stays on Yom Tov night |
  | `vestos.kavua-past-a-short-month` | Chassidish | Three 30ths past a month without one set a vest kavua in full |
  | `vestos.kavua-past-a-short-month` | Chabad | They set none: `MONTHS_IN_A_ROW`, a new option |
  | `vestos.kavua-within-24-months` | Chabad, General Sephardi | None is set in the 24 months after a birth |
  | `time.dawn` | The three Sephardi | A tenth of the day before sunrise: `SEASONAL_MINUTES_72`, a new option, KosherKotlin's `alos72Zmanis` |

- **A weekday vest gives way to the interval at its fourth period,** also where three kept it only lechumra: the sefarim
  that ADR 0086 read as keeping both say so (BB 30:2; TK 24:78).
- **The lines say the ruling.** A hefsek after sunset does not count for that day, and a sighting in bein hashmashos
  counts as the night. Each such flag has a twin ending in `_ASK_RAV` for the minhagim that leave it open, and a line
  that asks comes before one that only tells. Vestos paused says for what (`StatusLine.PredictionsPaused.by`): a
  pregnancy, a birth or a miscarriage, and only the last still says to ask.
- **Patterns of a vest kavua are hers to accept.** The page says to ask a rav first only for Chabad, whose sefarim do so
  for a pattern that moves by steps or comes every second month (KDT 8:16).
- **His answers stay in force** over the new rulings (ADR 0087). Where he said to ask him each time, the stricter side
  goes on being kept meanwhile, by `Rule.whileAsked`, also where her minhag now has another value.
- **Custom** follows its base in every rule she did not set herself, and shows the rules that are no longer left to her
  rav, so that she can change them.
- **Gone:** the question of day 31 as her only day of onah beinonis, which no minhag reaches, and two notices about a
  vest kavua that no screen showed.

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
