# 0041. Presets are layers, and Chassidish follows Bneh Beisecha

- Status: Accepted; amends [0027](0027-booklet-bedikah-and-shailah-rules.md),
  [0028](0028-chassidish-preset.md) and [0031](0031-booklet-rules-fixed-in-code.md); amended by
  [0043](0043-moved-mikvah-night-on-shabbos-or-yom-tov.md), [0044](0044-shulchan-aruch-and-sephardi-presets.md),
  [0048](0048-two-presets-offered-for-now.md), [0075](0075-halachic-numbers-are-named-outside-the-calculator.md),
  [0082](0082-the-open-cycle-follows-where-she-is-now.md), [0083](0083-every-preset-in-one-table.md),
  [0085](0085-the-chabad-preset.md) and [0086](0086-open-rav-questions-take-the-stricter-side.md)
- Date: 2026-12-14

## Context

[0028](0028-chassidish-preset.md) based the Chassidish preset on Rabbi E. Blasz, *The Code of Jewish Family Purity*,
and [0031](0031-booklet-rules-fixed-in-code.md) fixed in code every rule the booklet settles. The owner then had the
printed sefarim read in Otzar HaChochma, from the page images: R. Asher Anshil Scher, בנה ביתך (Bneh Beisecha), and
the sefarim of Satmar, Belz, Skver, Chabad, R. Ovadia Yosef and R. Mordechai Eliyahu. On 14 December 2026 the owner
decided that Chassidish follows Bneh Beisecha, and that the app leaves no question open: every rule where someone
holds otherwise has a default in the preset and its alternatives in Custom.

## Decision

- **The sources live in one place.** [docs/presets/chassidish.md](../presets/chassidish.md) lists every rule of the
  preset with its key, the value chosen, who holds it and who holds otherwise. This record, 0028, 0031 and
  `Presets.chassidish` point to it. Every rule there where someone holds otherwise is in `SettingsCodec.rules`;
  `PresetsDocTest` checks both ways. Later its rows become explanations she can open in the app.
- **A preset is a whole `HalachicSettings` value.** A root preset names every rule; a child preset is its parent's
  `copy()` with a few overrides. The rule classes have no defaults, so a new rule does not compile until every root
  preset gives it a value. Chassidish is the one root now. Shulchan Aruch (day 30, one onah, no Or Zarua) comes later
  as the root of Chabad and the Sephardi presets, and Satmar, Belz and Skver branch from Chassidish. Each is added when
  its rav confirms its values, as a `PresetId`, a `copy()` and its fixtures; the Minhag card and Custom's "Start from"
  list pick it up (0031).
- **Rules that become settings.** Every rule in the list is a setting, with the options the list names. A key used
  before 0031 is not reused when its values change meaning, so a value a development build stored is ignored as
  unknown, never misread. The tally records Agurah's and Megged's "if she saw that day" and Chayei Halevi's "unless
  she had done a hefsek" among those who carry yom hachodesh, so they are not separate options; Skver's Or Zarua for
  a vest haguf waits until the app models one.
- **What changes in the Chassidish preset** (each with its source in the list):
  1. Onah beinonis is the night and the day of days 30 and 31, whatever the onset, as onah beinonis itself (BB 9:7).
     This departs from the booklet, p. 79.
  2. The day of day 29 is not kept: onah beinonis has no Or Zarua onah of its own (R. Y. C. M. Friedman in BB 9:8;
     Divrei Yatziv YD 72), the owner's ruling of 14 December. Until now it was kept after a night onset.
  3. A bedikah is needed on day 30 and on day 31, once, in the day onah, before sunset, and she stays separated until
     it is done (BB 11:1, 11:12; SA 189:4; SAH 189 s.k. 1). An Or Zarua onah needs none. Until now day 31 needed none
     (0027).
  4. A sighting between sunset and nightfall is a night onset only (BB 9:2). Until now it set vestos from both onahs.
     The flag for a bein hashmashos sighting stays.
  5. Mikvah night on the vest's own onah or on the night of day 30 moves to the next night without one, and Today says
     it moved because of the onah and that a rav can be asked, leaving room for the Knesses Yechezkel (BB 18:5, read
     as the detail of 11:13). On an Or Zarua onah or the night of day 31 it stays, with the ask-your-rav note (18:6).
     Until now every onah on mikvah night only showed the note.
  6. Help gains a card on what an onah forbids, opened from an onah's day card: relations, one bed and light talk;
     for hugging and kissing "המחמיר תבא עליו ברכה"; the same in the Or Zarua onah (BB 11:1). It replaces 0031's
     "relations and affection". It is never shown in a notification.
- **Credit.** The Sources cards cite the sefarim by siman and seif, as the missing 30th's card does, and the app names
  no reviewer. No sefer's title appears on a locked phone, in a notification or in a file name. This closes 0028's
  question.

## Consequences

- After a night onset the calendar keeps the day of day 31 and no longer the day of day 29; after a day onset the
  nights of days 30 and 31 read onah beinonis instead of Or Zarua. Days 30 and 31 each ask for a bedikah.
- Mikvah night can move for an onah, beside a fast and, by setting, a rest day.
- 0031's "fixed in code" list keeps only what nobody disputes: no vest from a stain or a shailah. 0028's question on
  Or Zarua before day 31 is moot.
- A Custom saved by a development build reads the new rules from its base.
- Golden fixtures taken from the booklet's examples show Bneh Beisecha's onahs where the two differ, and say so.
