# 0017. More onah settings, suggested veses kavua, and sightings that do not count

- Status: Accepted; the defaults are Chassidish since [0028](0028-chassidish-preset.md); most of its settings, the onah
  edges and the suggest-patterns switch among them, are fixed in code since [0031](0031-booklet-rules-fixed-in-code.md);
  amended by [0086](0086-open-rav-questions-take-the-stricter-side.md), which keeps a vest kavua kept only lechumra
  with no acceptance
- Date: 2026-12-13

## Context

The rabbinic review research ("Onah separation times: sources and minhagim") lists about twenty places where
poskim and minhagim differ on onahs and vestos; the engine had about eight settings. A comparison with Luach
found four features worth having: suggested patterns for veses kavua that the user accepts or ignores, a
per-kavua switch for onah beinonis, marking a sighting as not counting for vestos, and moving mikvah night off
Yom Kippur and Tisha B'Av. Luach was read only as a reference; none of its code is used.

## Decision

- Each difference is a setting with a default that matches Standard Ashkenazi as the spec has it. No default
  behaviour changes in this release; `SettingsTest.theStandardDefaultsAreUnchangedByThisRelease` checks it.
- New settings:
  - Times: when the day onah starts (sunrise or dawn) and ends (start of night or nightfall), when the night onah
    ends (sunrise or dawn), and the Aviasaf's twelve-hour onah.
  - Separation: mikvah night on Yom Kippur or Tisha B'Av is flagged (default) or moved to the next night.
  - Vestos: day 30 kept, onah beinonis on the same date, the span of day 31, long cycles, haflagah counted in
    days or in onahs from the hefsek, the span of yom hachodesh and whether it is carried during a flow, or zarua
    for every veses or a kavua only, or zarua before onah beinonis, or zarua waived on mikvah night, how a veses
    kavua is set (simple ones by themselves, or every one confirmed), suggesting patterns, the first sighting in
    the same onah, dilug across a month boundary, days skipped after a sighting, a bedikah to end an onah,
    pregnancy from when it is entered or from three months, after birth, and no kavua within 24 months of a birth.
  - The missing 30th of a month can also go to the 29th, or to both days.
- Veses kavua: the engine looks for haflagah, yom hachodesh, day of the week, sirug and dilug (of intervals and of
  days of the month) and suggests what it finds. Suggestions are never kept on their own. Under the default
  "simple ones by themselves", a simple haflagah or yom hachodesh is kept as before unless the user ignores it;
  with "confirm every one" nothing is kept until she accepts it. Each decision is stored as a shared setting row
  `kavua.<pattern key>` so it backs up and syncs, and carries its own onah beinonis switch.
- A sighting can be marked as not counting for vestos, or not toward a veses kavua, on the rav's word. It is
  stored in the entry's payload.
- All rules are declared once, in `SettingsCodec.rules`, which gives each its key, card, editor and order. The
  UI reads that list; rule text is found by name (`rule_<key>`, `option_<value>`).

## Consequences

The rav reviewing the presets has one place to see every rule. Questions where the research or Luach disagree with
the spec default (or zarua on day 31, the 30th in a 29-day month, the Taz on haflagah, a 24-hour onah beinonis,
a bedikah to end onah separation, automatic simple kavua, mikvah night on a fast day) are listed in the spec for
the rabbis. Changing any of them later is a value change plus fixtures. This supersedes the "phase 2" note in
ADR 0011 for dilug and haflagah in onahs.
