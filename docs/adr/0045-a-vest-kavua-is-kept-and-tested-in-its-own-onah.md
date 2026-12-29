# 0045. A vest kavua is kept and tested in its own onah, and gives way to its periods' own vestos when it ends

- Status: Accepted, amended by [0150](0150-the-rulings-that-needed-a-calculation-of-their-own.md)
- Date: 2026-12-15

## Context

Every period of a vest kavua must fall in its onah (Code of Jewish Family Purity, p. 80), and the engine already
looked for patterns that way. But a vest kavua of an interval was projected from the onah of the latest period, and
tested by days alone:

- After a period in the kavua's other onah, the next expected onah was shown in that other onah, and the kavua's own
  onah was left permitted.
- A period in the onah just before the kavua's, on the same day, counted as a miss. A period whole days early did
  not (p. 82), nor did a period in the earlier onah for a vest kavua of a date.

Under R. Mordechai Eliyahu (`AfterBirth.KAVUA_WITHIN_24_MONTHS`, ADR 0044), a vest kavua of a date from before a
pregnancy still showed once her periods resumed within the 24 months after the birth, and one set within them still
showed after they ended. Where it no longer showed, the period on it kept nothing, because a period on a kavua sets
only the kavua (pp. 72, 74 and 81).

## Decision

- A vest kavua of an interval is projected in its own onah, and a period is tested against that onah: on it is a
  hit, before it is not a miss (as a period before its day, p. 82), and after it is a miss. The owner reported this
  as a bug on 15 December 2026.
- A vest kavua shows only where it is in effect: not while it waits for the 24 months after a birth to end (DT
  p. 94), and not after them when set within them.
- A period counts as on a kavua only where the kavua is in effect; a period on a date while that kavua waits is
  not on it.
- Where a kavua a period came on is no longer in effect, that period's own yom hachodesh and haflagah are kept, as
  its onah beinonis already was once a kavua is set aside (p. 74). This is the cautious reading; no source says the
  period keeps nothing. The same holds for a period off a kavua under `BesideKavua.KAVUA_ONLY` (THK 16:11): it
  keeps nothing of its own only where the kavua is in effect.
- A period's own haflagah is left out only where a kavua keeps the same interval on the same onah. A period in the
  kavua's other onah, under `BesideKavua.STRAY_KEPT`, keeps its own haflagah in its own onah.

## Consequences

- `TimelineCalculator` compares onah slots, not days, for interval kavuahs, and checks a kavua and a period's own
  vestos against the onah they fall on, not the onah of the period.
- Tests in `KavuaTest` and `SephardiPresetsTest` cover the onah of an interval kavua, the early period, the 24 months
  after a birth and a period off a kavua set aside. No setting or preset value changes.
