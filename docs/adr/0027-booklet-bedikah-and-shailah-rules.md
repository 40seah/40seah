# 0027. Bedikah, shailah and mikvah night rules from the Code of Jewish Family Purity

- Status: Accepted; the settings it adds are fixed in code by [0031](0031-booklet-rules-fixed-in-code.md);
  amended by [0041](0041-presets-as-layers-bneh-beisecha.md), [0066](0066-common-parlance-for-halachic-terms.md),
  [0120](0120-a-mikvah-may-be-entered-before-its-night.md), [0128](0128-the-app-asks-when-it-was.md)
- Date: 2026-12-13

## Context

The owner compared the app with Rabbi Blasz, *The Code of Jewish Family Purity* (14th edition), and on
13 December 2026 asked for six changes to follow it. Each one is a rule in Custom, with the booklet's behaviour as
its default.

## Decision

- **A shailah asked while permitted keeps her separated until the rav answers** (`separatedWhileShailahPending`, on;
  p. 24). This supersedes the neutral pending shailah of [0026](0026-bedikah-check-offs-and-mikvah-night-moves.md).
  Today's ring is the quiet gray of a pending shailah, with the word "Separated" and the line "Shailah pending"; the
  notification before Shabbos counts the time as separated; the calendar hatches from the question up to now. Off,
  the app makes no ruling meanwhile, as 0026 decided.
- **Which onahs ask for a bedikah after them** (pp. 68 to 69): onah beinonis on day 30 and a vest kavua ask for
  `bedikahOnOnah`; day 31 asks for none unless `bedikahOnDay31` is on (the Shach's date onah keeps its own); an
  irregular vest (haflagah, yom hachodesh) asks for `bedikahOnIrregular`, a reminder only by default. A reminder-only
  bedikah is awaited for a day after the onah, since with nothing felt the vest lapses. `BedikahOnOnah` gains `NONE`,
  and its order, from the least to the most, decides an onah with several reasons.
- **A mikvah night after Shabbos or Yom Tov** is prepared for on the eve, in daylight (p. 41), like one on Shabbos or
  Yom Tov: `MikvahPreparation.after` marks it, and Today, the day card and the notification before candle lighting
  say so. Moving it to the next night, as some communities do (p. 42), is `mikvahNightAfterRestDay = NEXT_NIGHT`; it
  moves only onto a night that is not Shabbos, Yom Tov or a fast.
- **Day 1 or day 7 of the seven days with no bedikah** is a question for a rav (pp. 32 to 33): the day after it,
  Today says "No bedikah recorded on day N of 7 · ask a rav" (`warnMissingBedikah`, on; never with no bedikos a day).
  A bedikah counts for the Hebrew day it was done on, and a shailah still pending about one counts as asked. Preparing
  for mikvah night comes before it on Today.
- **A tick after sunset** saves as she ticked it, with a quiet hint beside its time, "after sunset" (at the place
  where it was saved), so she can open it and fix the time if the bedikah was earlier (decided by the owner on
  13 December 2026, over asking each time or saying nothing).

## Consequences

- These change Standard Ashkenazi defaults: no bedikah after day 31, a reminder after an irregular vest, separated
  while a shailah waits, and the warning. `SettingsTest.theStandardDefaultsAreUnchangedByThisRelease` holds them.
- A bedikah saved once the Hebrew day has turned (at sunset or nightfall, by the time settings) counts for the next
  day, so the warning can name a day whose tick shows done; the "after sunset" hint on that tick says why.
