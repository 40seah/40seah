# 0084. A vest onah after travel east asks a rav

- Status: Superseded by [0163](0163-an-onah-after-a-trip-is-a-setting.md), amended by
  [0147](0147-each-minhag-follows-its-own-sefer.md) and
  [0154](0154-an-onah-a-trip-made-shorter-goes-by-her-minhags-sefer.md)
- Date: 2026-12-20
- Amends: [0082](0082-the-open-cycle-follows-where-she-is-now.md)

## Context

Projected onahs take their times from where she is now ([0011](0011-halachic-engine-and-defaults.md)). After travel east
an onah there begins sooner than it would have where her period was. Bneh Beisecha (Otzar 611015), siman 9, the
paragraph after note יא (printed pp. צו to צז [116 to 117]), leaves that case to a rav: Mishpatecha L'Yaakov is in
doubt, Migdalos Merkachim keeps both places' onah, and Shevet HaLevi (4:98:3) keeps the night after until a full onah's
hours pass. Chut Shani and Shiurei Shevet HaLevi fix an onah by sunrise and sunset where she is. The owner decided on 20
December 2026 that times are always where she is, with "ask your rav" only after travel east across a time zone, and
[0082](0082-the-open-cycle-follows-where-she-is-now.md) did that for the seven clean days and mikvah night.

## Decision

- **The mark.** `VesesOnah.startsSoonerHere` is set on an onah after her latest period when that period was recorded
  on another clock (another UTC offset) and the onah begins sooner where she is now than it would there; it is skipped
  where either time is a fallback. The latest period stands for where she was, as every projected onah counts from the
  periods before it; onahs before it are history and are not marked. The check is the one 0082's caution uses
  (`soonerOnAnotherClock`). The onah's times stay where she is now; none of the strict views is built in.
- **What she sees.** Under the day's onahs, the day card shows a note: an onah begins sooner here than where her last
  period was; ask your rav. A move inside one time zone, or between two zones on one clock, shows none, by the owner's
  choice; nor does travel west, except across the date line (0082).
- **Readings.** Taking the latest period as where she was, and showing the note on the day card only, are this change's
  readings of the owner's decision. `TravelTest` holds the cases; the golden fixtures hold one place per history.

## Consequences

Onah times do not change. One note string in English, Hebrew and Yiddish. Only the day card shows the note; Today's onah
lines do not, for now. The fixed-in-code "Times after travel" row of the preset table now covers the onah mark too.
