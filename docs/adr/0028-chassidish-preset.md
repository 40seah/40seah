# 0028. Chassidish replaces Standard Ashkenazi as the preset

- Status: Accepted; the settings it adds are fixed in code by [0031](0031-booklet-rules-fixed-in-code.md);
  amended by [0143](0143-minhagim-in-groups-and-a-general-ashkenazi-one.md) and
  [0041](0041-presets-as-layers-bneh-beisecha.md), with the sources in
  [docs/presets/chassidish.md](../presets/chassidish.md), by
  [0145](0145-a-preset-by-rav-willig-under-general-ashkenazi.md), which makes whether a vest kavua comes back a setting,
  and by [0147](0147-each-minhag-follows-its-own-sefer.md), which drops the question in behaviour 5,
  and by [0168](0168-three-intervals-with-no-period-uproot-a-vest-kavua.md), by which three intervals with no period
  uproot one of an interval, and by
  [0170](0170-a-vest-kavua-missed-in-a-pregnancy-counts-by-each-sefer.md), by which a date missed in a pregnancy
  counts only where the minhag's sefer says so
- Date: 2026-12-13

## Context

The app had one named preset, Standard Ashkenazi, whose values were working values from the spec. The owner chose a
chassidic baseline instead, following Rabbi Elijohu Blasz, *The Code of Jewish Family Purity* (revised 14th edition,
5760, chapters 2, 3, 5 and 9 and the appendices), and on 13 December 2026 asked for it to replace Standard
Ashkenazi as the built-in default. [0027](0027-booklet-bedikah-and-shailah-rules.md) had already moved six bedikah,
shailah and mikvah night rules to the booklet. The engine had a setting for nearly every rule in it; six values
differed, and seven behaviours were missing or differed.

## Decision

- **Two presets: Chassidish and Custom.** `PresetId.CHASSIDISH` ("chassidish") replaces `STANDARD_ASHKENAZI`, and
  Custom starts as a copy of it. `PresetId.of` reads the old key "standard-ashkenazi" as Chassidish, so a phone,
  backup or export that holds it loads with no migration. The earlier values stay in git history and in the onah
  research, so a non-chassidic preset can come back later as a preset of its own.
- **Six values change** (booklet pages): or zarua before day 31 on (p. 79; the booklet gives day 31 as the view of
  "some" and "many" authorities); yom hachodesh that fell during a later flow is carried a month (pp. 85 and 91); the
  onah restricts affection as well as relations (p. 63); vestos stop in pregnancy from three months (p. 75); after a
  birth there are none for 24 months (p. 75); and no vest kavua is set within 24 months of a birth (p. 75).
- **Seven behaviours**, four of them new settings:
  1. A sighting while vestos are stopped (pregnancy from three months, the 24 months after a birth) counts "only as
     an irregular period" (p. 75): niddah as usual, its own onah beinonis, haflagah and yom hachodesh, never toward
     a vest kavua. `sightingWhileStopped`, default `IRREGULAR_VESTOS`; `NO_VESTOS` is the old behaviour.
  2. A date that falls while vestos are stopped is not a miss of a vest kavua, and a kavua of a date is kept again
     from the end of the 24 months, before any period; one of an interval once a period comes (pp. 75 to 76,
     SA 189:34). A fix, with no setting.
  3. A period before a fixed interval's day never reached it, so it is not a miss (p. 82), and a date of a kavua
     that falls while she is still niddah from an earlier onset is not a miss when yom hachodesh is carried (p. 91).
     `kavuaEarlyPeriodIsMiss`, default off.
  4. A kavua set aside by its misses comes back after one period on it, unless another kavua was set after it;
     until it is set aside, it stays in effect beside the new one (pp. 74 to 75 and 81; Appendix B, examples 2 and
     3). `kavuaReturnsAfterOne`, default on. Only a fixed interval
     or day of the month comes back this way.
  5. Equal intervals in mixed onahs set no kavua but carry some of its stringencies: the engine raises
     `FlagKind.KAVUA_MIXED_ONAHS`, a question for a rav (pp. 67 to 68 and 80). No vest is kept for it. Flags are not
     shown on screen yet, of any kind.
  6. A period on a vest kavua, or the one that sets it, sets only the kavua, and ends the yom hachodesh and haflagah
     still due from earlier periods (pp. 72, 74 and 81; Appendix B, examples 1 and 3). `otherVestosWithKavua`,
     default off; on is the old behaviour.
  7. A miss counts once the kavua's onah passes with no period, not when the next period is entered. With one miss
     to go, the timeline sets the kavua aside after its next onah unless a period is entered, and onah beinonis is
     kept again from then, for the current period too (p. 74; Appendix B, example 2, where 27 Av is kept as day
     30). A kavua of a date counts each of its dates the same way, so with no period entered it is set aside after
     its third date passes. `Kavua.uprootedFrom` says when, so the Vest kavua card shows it uprooted only once that
     time has passed. A fix, with no setting.
- **Where the source is credited.** This record is the one home for the source, with the page for each value;
  `Presets.chassidish` points here. Nothing in the app names the booklet or a reviewer until the wording is agreed. The
  booklet's title says what the app is for, so it is never shown on a locked phone, in a notification or in a file name.
- **Test cases** are the booklet's own worked examples as golden fixtures 09 to 19 (Appendix A, examples 1 to 5;
  Appendix B, examples 1 to 3; the sample chart, with the hefsek after and before the monthly date), with unit tests for
  the rules it states without a history.

## Consequences

- The default statements of [0011](0011-halachic-engine-and-defaults.md),
  [0015](0015-calendar-settings-first-run-and-reminders.md), [0017](0017-onah-settings-and-kavua-suggestions.md)
  and [0026](0026-bedikah-check-offs-and-mikvah-night-moves.md) that name Standard Ashkenazi now mean Chassidish.
  [0027](0027-booklet-bedikah-and-shailah-rules.md)'s six settings keep their booklet defaults.
- `SettingsTest.theChassidishDefaultsAreUnchangedByThisRelease` lists every value of the preset, so no default
  moves without the test, and the pull request, saying so.
- Rules 3, 6 and 7 change the vestos of a history that already has a vest kavua.
- A sighting while vestos are stopped brings onah beinonis, as the cautious reading. Dates in the first three months of
  a pregnancy count as misses of a kavua of a date, as before: only dates once vestos stop are skipped.
- Followers of Shulchan Aruch Harav are sent to a rav for the interval count (p. 65); they need a preset of their
  own later.
