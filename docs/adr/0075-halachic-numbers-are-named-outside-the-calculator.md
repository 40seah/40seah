# 0075. Halachic numbers are named outside the calculator

- Status: Accepted; amended by [0076](0076-the-next-30th-is-searched-until-found.md),
  [0078](0078-the-days-of-onah-beinonis-are-fixed-rules.md),
  [0081](0081-the-number-guard-covers-the-engines-timeline-and-facts.md),
  [0082](0082-the-open-cycle-follows-where-she-is-now.md) and
  [0086](0086-open-rav-questions-take-the-stricter-side.md), which makes the weekday threshold `vestos.weekday-vest`
- Date: 2026-12-20
- Amends: [0031](0031-booklet-rules-fixed-in-code.md), [0041](0041-presets-as-layers-bneh-beisecha.md)

## Context

[0031](0031-booklet-rules-fixed-in-code.md) fixed in code the rules nobody disputes, each a constant with its source
in `TimelineCalculator`'s companion, and [0041](0041-presets-as-layers-bneh-beisecha.md) made a setting of every rule
someone holds otherwise. An audit then found the calculator still wrote many halachic numbers as bare literals or its
own constants: the seven clean days, the three months of a pregnancy, the three times of a vest kavua and more. On 20
December 2026 the owner ruled that calculation code holds no hard-coded value and that every value comes from a
named variable, and that these variables stay off the settings screen so as not to clutter it: they are there in case
a future preset needs another value.

## Decision

- **A number only some options use lives on those options.** It is a property of each option's enum entry, as
  `HefsekEarliestDay.day` already was: `PregnancyStops.months` (3 for `AT_THREE_MONTHS`), `AfterBirth.months` (24),
  `LongCycles.cycles` (3) and `LongCycles.daysAway` (2), `HaflagahKept.shorter` (3), `BedikahBlood.leadPeriods` (3) and
  `BedikahBlood.leadOnahs` (2), and `BeinonisBedikah.count`. Each is required on every entry, null where the option has
  no such number, so a new option does not compile until it names its own, and the calculator branches on the number,
  not on the option's name. The option's key, its text and its number change together: another number is another option,
  with its own key and text, as 0041 requires of a key that changes meaning. The Aviasaf's twelve hours are
  `OnahTimes.TWELVE_HOURS`, beside the `twelveHours` setting that names them, since its option is the shared `Kept`.
- **Every other number is in `FixedRules`.** `FixedRules` (engine `rules/FixedRules.kt`) holds the numbers every option
  counts by: the clean days, the missing-entries days (the app's own, not a halachic value), the times that set a vest
  kavua, the misses that uproot one, and a sirug's step. Its one instance, `FixedRules.SHARED`, is given by every root
  preset as the required `HalachicSettings.fixed`; child presets and Custom carry it through `copy()`. It is not in
  `SettingsCodec.rules`, is never stored and has no card on the Custom page.
- **A preset that differs.** None does today. A future preset that does gives its own `FixedRules` in its `copy()`, and
  the calculator does not change. Whatever else names the number (the term "seven clean days", the text of a vest kavua,
  `KavuaKind.SIRUG`'s "every second month", Today's ring of seven in `TodayView.kt`) changes with it, and the value gets
  its row in every file under `docs/presets/` and, if someone may choose it, a setting, as 0041 says.
- **The calculator reads, never writes.** `TimelineCalculator` takes these numbers from the settings. One bedikah is
  `ONE_BEDIKAH`, also `BeinonisBedikah.count` for its options of one; a week is kotlinx-datetime's `DateTimeUnit.WEEK`.
  The days of onah beinonis stay `Reason.OnahBeinonis.DAY_30` and `DAY_31`, beside the reason they name. Its companion
  keeps what is no halachic value: a month of 29 days, an onah's two ends, the two terms that show a step, and the
  bounds of its loops (`MAX_MOVE_DAYS`, `PROJECTION_MARGIN_DAYS`, `MAX_REPEATS`, `REPEAT_AHEAD_DAYS`), set past any case
  they are meant to reach, so they decide a result only beyond it. `MONTHS_SEARCHED`, the months `nextMonthDate` looks
  through for a 30th, is named there too, but it does decide results: after 30 Tishrei in a year whose Cheshvan, Kislev
  and Teves all have 29 days, the next 30th is four months on and is not found. This change keeps that result; fixing it
  is a rule change of its own.
- **Sources.** The constants keep the sources they had. These are new or changed and wait for the rav's review: the
  clean days (Vayikra 15:28; YD 196), the long cycles' count (Igros Moshe YD 3:46 with YT 189:1 and DT p. סז) and their
  days from day 30 (DT p. סז), the Aviasaf's twelve hours (Shach 184:7), and one bedikah after an onah (SA 184:9; RME
  asks for one at its start and one at its end, DT p. ס, which may be a difference for any onah). A sirug's step of two
  months has no source quoted yet. The old `KAVUA_TIMES` was three numbers in one: the times that set a vest kavua (SA
  189:2; BB 8:1, 8:7), the misses that uproot it (SA 189:2; Code of Jewish Family Purity, p. 69), and the periods of
  blood on a bedikah (THK 2:8); each is now its own. The periods without that end the onahs before a vest are counted as
  misses, as the code already did, from THK 16:8 with SA 189:2. The rav should also see that the times that set a kavua
  count intervals for a haflagah, its dilug and a weekday (four periods) but periods for a date, its dilug and a sirug
  (three), while docs/presets/chassidish.md records Bneh Beisecha setting a dilug by three as a stringency and by four
  fully (29:1) and a weekday by three (30:1 to 2).
- **Pinned and tested.** `FixedRulesTest` lists every number above and checks that every preset and a stored Custom hold
  `FixedRules.SHARED`. It runs histories under a changed clean days, missing-entries days, kavua times, uprooting misses
  and sirug step, to show the calculator follows each.

## Consequences

Nothing the engine computes changes, and no stored data or text changes. The rows in `docs/presets/` for the numbers
in `FixedRules` are not written yet: each needs its quotes read from the sefarim's page images, and none is disputed
among the presets today. A contributor who needs a new halachic number puts it on its option, or in `FixedRules` with
its source, never in the calculator.
