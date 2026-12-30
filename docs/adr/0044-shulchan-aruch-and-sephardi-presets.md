# 0044. The Shulchan Aruch root and the two Sephardi presets

- Status: Accepted; amends [0041](0041-presets-as-layers-bneh-beisecha.md); amended by
  [0048](0048-two-presets-offered-for-now.md), [0083](0083-every-preset-in-one-table.md),
  [0085](0085-the-chabad-preset.md), [0143](0143-minhagim-in-groups-and-a-general-ashkenazi-one.md),
  [0147](0147-each-minhag-follows-its-own-sefer.md),
  [0150](0150-the-rulings-that-needed-a-calculation-of-their-own.md),
  [0158](0158-mekoros-has-a-page-for-each-halacha-and-minhag.md),
  [0162](0162-the-app-answers-for-each-minhag-and-leaves-no-rule-to-her-rav.md) and
  [0169](0169-the-sephardi-minhagim-count-ninety-days-of-a-pregnancy.md)
- Date: 2026-12-15

## Context

[0041](0041-presets-as-layers-bneh-beisecha.md) made presets layers: a root names every rule, and a child is its
root's `copy()` with a few overrides. Chassidish was the one root, and a Shulchan Aruch root for the Sephardi presets
was to come later. The owner had the sefarim of the Mechaber, R. Ovadia Yosef and R. Mordechai Eliyahu read from the
page images in Otzar HaChochma, one row per rule, and decided the open questions in December 2026.

## Decision

- **Three presets.** Each names every rule with its sources in its own list, in the format of
  [chassidish.md](../presets/chassidish.md):
  - **Shulchan Aruch** ([shulchan-aruch.md](../presets/shulchan-aruch.md)), a second root: the Mechaber, Shulchan
    Aruch Yoreh Deah, with the Beis Yosef where the Shulchan Aruch is silent and he is not. Where neither speaks to a
    rule, the value is a choice, marked **(choice)** with its reason.
  - **Sephardi (R. Ovadia Yosef)** ([ovadia-yosef.md](../presets/ovadia-yosef.md)), a child of the root: his Taharas
    Habayis, with Taharas Habayis Hakatzar, which he reviewed and approved, and Yalkut Yosef, Yalkut Taharah.
  - **Sephardi (R. Mordechai Eliyahu)** ([mordechai-eliyahu.md](../presets/mordechai-eliyahu.md)), a child of the
    root: his Darchei Taharah, third edition, 5746, printed in his lifetime. The posthumous Darchei Taharah Hashalem
    (5771) is given beside it, and followed only where the owner decided so.

  The children are `shulchanAruch.copy()` with only the overrides their lists mark **override**; no root value is
  repeated. The Minhag card and Custom's "Start from" list them, as 0031 describes. Their names are never shown on a
  locked phone, in a notification or in a file name.
- **New settings.** Each is a rule in `SettingsCodec.rules` with an enum that has no default:
  - `separation.hefsek-earliest-day`, under a new Hefsek topic: `DAY_5` (the app until now) or `DAY_4`.
  - `separation.tisha-bav-put-off`: on the night of a Tisha B'Av put off from Shabbos to Sunday, mikvah night
    `MOVES` (the app until now) or stays with a note to `ASK_RAV`.
  - `vestos.yom-hachodesh-after-new-flow`: the date of an earlier flow is `KEPT_ONCE` (the app until now), or only the
    `LATEST_ONLY` date is kept.
  - `vestos.beside-kavua`: a flow off a vest kavua keeps its own date and haflagah, without onah beinonis
    (`STRAY_KEPT`), or only the kavua is kept until it is uprooted (`KAVUA_ONLY`). A test shows that the engine did
    `STRAY_KEPT` until now, whatever 0031's list says, and Chassidish keeps it.
  - `vestos.bedikah-blood`, for a shailah about a bedikah answered niddah: `NO_VEST` (the app until now);
    `AS_A_SIGHTING`, the bedikah is the onset and a flow that follows belongs to the same period; `AFTER_THREE`, no
    vest at first, and after three periods each with such a bedikah one or two onahs before the flow, the onah before
    each vest is kept, until three periods in a row come without one; `KEEP_THAT_ONAH`, as `AFTER_THREE`, and the
    bedikah's onah kept once for its date and haflagah while the flow sets its own vestos (THK 2:8, "וטוב להחמיר").
    The end of `AFTER_THREE` is inferred: three set it, so three without end it (SA 189:2). A shailah about a stain
    still sets no vest.
  - `vestos.beinonis-in-early-pregnancy`: when no period comes after she is pregnant, `DAY_30` only (the app until
    now) or `DAYS_60_AND_90` too, until three months. It needs a pregnancy entry before the next period.
- **New options on settings that exist.**
  - `separation.mikvah-night-after-rest-day`: `PREPARE_THAT_NIGHT`, which changes only the preparation reminder.
  - `separation.vest-onah-on-mikvah-night`: `KAVUA_APART_OTHERS_STAY` (on a vest kavua she immerses and they stay
    apart; on any other vest and on day 30 mikvah night stays) and `ASK_RAV` (it stays, with a note to ask a rav).
  - `vestos.beinonis-bedikah`: `ONCE_NEAR_END` and `START_AND_END` (two bedikos, from the start of the onah kept).
    For the onah kept, `ONCE_NEAR_END` asks for one bedikah, as `ONCE_IN_DAY_ONAH` does; the two differ in when it is
    done, which only a reminder could show.
  - `vestos.long-cycles`: `AFTER_THREE_PAST_30` (three periods in a row from day 31 on; it ends as
    `AFTER_THREE_LONG` does, which his books do not state) and `THREE_AWAY_HAFLAGAH_ONLY` (as `TWO_DAYS_AWAY`, and yom
    hachodesh is not kept either, only the haflagah).
  - `vestos.kavua-after-birth`: `WHILE_NURSING` (exempt until a new "Stopped nursing" entry, offered after a birth
    under this option while its 24 months last; until it is entered she counts as nursing for 24 months) and
    `KAVUA_WITHIN_24_MONTHS` (a vest kavua set in the 24 months ends with them, and one from before the pregnancy
    waits until then).
  - `vestos.during-the-onah`: `RELATIONS_ONLY`, with a help card of its own that forbids relations only.
  - `time.onah-edges`: `SUNRISE_TO_NIGHTFALL`, the day onah from sunrise to nightfall (RME DTH 6:1), for Custom only.
- **Where the engine does it.** Each choice sits in the code that did the fixed behaviour before: the hefsek's
  earliest day, mikvah night's move, the projection of each source's vestos, the long-cycle tracker, the pause after a
  birth, and the onah's bedikah. Mikvah night on a vest's onah under `ASK_RAV`, and on a Tisha B'Av put off under
  `ASK_RAV`, raise a flag that Today shows as "ask your rav". An onah kept before a vest because of blood on bedikos is
  a reason of its own, with its line in the day card's "Why".
- **The owner's decisions of December 2026**, as the lists mark them:
  1. R. Ovadia Yosef: on day 30, mikvah night stays, as on any vest that is not kavua (THK 2:20), though Yalkut
     Taharah reports he forbade it ("צ"ע").
  2. R. Ovadia Yosef: only the latest interval and the latest date are kept, once, read off his definition (YT 189:2;
     THK 16:12).
  3. R. Ovadia Yosef: no vest kavua while she nurses in practice; once she stops, ordinary vestos (TH 1, 2:8; YT
     189:5). The case of a woman who does not nurse is inferred.
  4. R. Ovadia Yosef: a sighting on the 30th before a 29-day month keeps the 1st, as R. Mordechai Eliyahu rules (DTH
     7:11); his own sefarim do not address it.
  5. R. Mordechai Eliyahu: the onah runs sunrise to sunset, as Darchei Taharah 5746 has it, not Hashalem's sunrise to
     nightfall.
  6. R. Mordechai Eliyahu: haflagah counts both days, onset to onset, as Hashalem corrects 5746's examples.
  7. R. Mordechai Eliyahu: a sighting between sunset and nightfall is a night onset, and the twelve hours are not
     followed; not found in his sefarim, so the root's values.
  8. The hefsek for R. Ovadia Yosef counts four days from the onset, and the root does the same (below).
- **The hefsek counts from the onset.** The Shulchan Aruch and R. Ovadia Yosef count the days before the hefsek from
  relations, and without relations require no wait (TH 2, 13:11 note, "להקל בלא שימשה"). The app does not record
  relations, so `DAY_4` counts from the onset, the strictest case. A per-period answer ("there were no relations")
  may come later.
- **Toras Hamishpachah.** The "Toras Hamishpachah" that R. Ovadia Yosef quotes for a 24-hour onah beinonis (TH 1, 2:6,
  gilyon 43) is R. Moshe Sternbuch's, not R. Mordechai Eliyahu's.

## Consequences

- No Chassidish value changes: each new rule's Chassidish value is what the app did before it, and
  `SettingsTest.theChassidishDefaultsAreUnchangedByThisRelease` only gains the new keys.
- `PresetsDocTest` checks all four lists against `SettingsCodec.rules` both ways, checks that each value names in code
  the option the preset has, and that a child's row says **override** exactly where it differs from the root.
- The new presets keep the app's nightfall (72 minutes) and candle lighting (18 minutes); their lists do not name
  other times.
- The Sources cards under Help give their rulings only for Chassidish and Custom from it. Under another preset a card
  shows only where its rule's value has its own text (the onah card under `RELATIONS_ONLY` or `AFFECTION_PERMITTED`);
  the rest are hidden until their rulings are written.
- Under `START_AND_END`, Today shows two bedikos to check off after the onah, and the onah ends once both are
  recorded from its start. No reminder yet asks for the one at its start.
- Not built: an Or Zarua option for a woman who sees sometimes by day and sometimes by night (DT pp. נח to ס, to be
  re-read first), the per-period answer for the hefsek, and help text for an Ashkenazi woman under R. Mordechai
  Eliyahu or an Ashkenazi wife of a Sephardi.
