# 0030. Two bedikos a day at most

- Status: Accepted; the setting is gone and the number is always two since [0031](0031-booklet-rules-fixed-in-code.md);
  amended by [0088](0088-the-bedikos-she-keeps-are-her-ravs-instruction.md), where she keeps fewer as her rav tells her
- Date: 2026-12-13

## Context

The Custom setting `bedikosPerDay` allowed 0 to 4. With three or four a day, every bedikah but the last had a clock
time of its own, and two of them could be set to the same time. Reminders are keyed by kind and time, so the two
collapsed into one notification, and its Done button checked off only one of them.

The Shulchan Aruch (Yoreh De'ah 196:4) sets the bedikos at twice a day, in the morning and before sunset. The
poskim lower that when there is a need (for example the first and seventh day only, or once a day); they never raise
it. An extra bedikah a rav asks for is for that case, not a number a day. The owner confirmed on 13 December 2026
that no custom needs more than two.

## Decision

- **`bedikosPerDay` is 0 to 2** (`SeparationRules.BEDIKOS_PER_DAY`). The Chassidish and Standard Ashkenazi default
  stays 2.
- **One clock time.** The notification settings keep one time, the first bedikah's (`NotificationPrefs.bedikahTime`,
  stored as `bedikah-time`), labelled with that bedikah's name (Morning with two a day). With two a day the second goes before sunset by the bedikah lead, as before. The old
  list of times (`bedikah-times`) is no longer read; a phone that had one gets the default 9:00 again.
- ADR 0026's slot keys `"3"` and `"4"` are no longer written.

## Consequences

Two bedikah clock times can no longer match. A Custom setting of 3 or 4 saved by a development build
is refused when read, like any value out of range; no released build ever wrote one.
