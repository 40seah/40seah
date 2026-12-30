# 0143. The minhagim are in groups, and a new phone starts on General Ashkenazi

- Status: Accepted, amended by [0144](0144-one-set-of-groups-and-one-baal-hatanya-for-both-apps.md),
  amended by [0145](0145-a-preset-by-rav-willig-under-general-ashkenazi.md),
  [0147](0147-each-minhag-follows-its-own-sefer.md),
  [0150](0150-the-rulings-that-needed-a-calculation-of-their-own.md),
  [0161](0161-the-minhagim-open-by-group-and-a-switch-says-what-it-changes.md) and
  [0162](0162-the-app-answers-for-each-minhag-and-leaves-no-rule-to-her-rav.md),
  amended by [0164](0164-days-with-no-bedikah-and-one-after-sunset-by-each-sefer.md)
- Date: 2026-12-28
- Amends: [0012](0012-storage-and-change-log.md) (a row older than any change),
  [0016](0016-backup-export-and-app-lock.md) (what a restore onto a phone with no entries does),
  [0028](0028-chassidish-preset.md) (what a new phone starts on),
  [0044](0044-shulchan-aruch-and-sephardi-presets.md) (Shulchan Aruch is listed as General Sephardi),
  [0048](0048-two-presets-offered-for-now.md) (no preset is hidden) and
  [0100](0100-setup-asks-the-minhag-and-shows-how-far-along-it-is.md) (what setup marks, and its minhag step has no
  picture, so both groups show)

## Context

The Minhag card listed Chassidish, Chabad, one Sephardi preset and Custom, with nothing for the many Ashkenazim who are
neither. The Shulchan Aruch preset and R. Mordechai Eliyahu's were built and hidden. The owner decided on 28 December
2026 to have a general Ashkenazi and a general Sephardi preset, each with its shitos under it, in a form the zmanim app
can use too; that the general Ashkenazi one follows R. Shmuel HaLevi Wosner; and that it is what a new phone starts on,
while no phone in use changes with the update.

## Decision

- **General Ashkenazi** (`PresetId.GENERAL_ASHKENAZI`, `general-ashkenazi`) is a root preset by Shiurei Shevet Halevi,
  read on the page images. Its cells are in the table of rulings, each with its place there. Where he does not rule, it
  has Chassidish's stricter side. A bedikah counts from dawn as he rules, and dawn stays at 19.8°, though that is the
  lenient side for it. The old key `standard-ashkenazi` still means Chassidish (ADR 0028), so it is not used.
- **What he rules is its value, and she can change it** (the owner, 28 December 2026). Where no option had his ruling
  it is a new one, which Custom offers with any base and no other preset takes:

  | Setting | New option | What it does |
  |---|---|---|
  | `vestos.beside-kavua` | `STRAY_AND_BEINONIS_KEPT` | Onah beinonis is kept after a flow off a vest kavua, or once one due before day 30 passed |
  | `vestos.bedikah-blood` | `WITH_THE_FLOW_AFTER` | Blood on a bedikah sets vestos only when a flow follows |
  | `vestos.in-pregnancy` | `AFTER_90_DAYS` | Vestos stop after ninety days, the one count in days where the app counts Hebrew months |
  | `vestos.weekday-vest` | `THREE_PERIODS_IN_FULL` | Three set it in full, and a fourth makes it a fixed interval |
  | `vestos.beinonis-bedikah-days` | `DAY_30_AND_ASK_ON_31` | Day 31's bedikah is asked for but does not hold her |
  | `separation.missed-bedikah-day` | `ADD_A_DAY_IF_CHECKED_BETWEEN` | A missed day 7 adds a day only with a bedikah on a day between |
  | `separation.day-31-on-mikvah-night` | `KEPT_AFTER_NIGHT_ONSET` | Day 31's night is set aside for mikvah night after a day onset |

  In the months after a birth, when a vest is kept only lechumra, the fixed interval does not put the weekday vest away:
  both are kept, the stricter side.

  The months after a birth stay 24 with a leap month counted, as his summary has them (189:33:5): he brings the
  dispute over a 25th and does not decide it.
- **An onah set aside for mikvah night is not kept that night.** The app showed her as separated by it even after the
  mikvah, though the setting says it is set aside. `MikvahNightOnahs.withoutSetAside` now leaves it out, under any
  preset: the night of day 31, an Or Zarua onah, and for R. Ovadia Yosef any onah but a vest kavua's. It is the night
  she immersed, or until then the one planned. One that is for her rav still separates her, and so does an Or Zarua onah
  set aside only after a bedikah when she immerses on a night not planned, as the note that says so was for the planned
  one.
- **Groups.** `MinhagGroup` is in `:zmanim`, its name in `:zmanim-ui` and the list under headings, `GroupedChoices`, in
  `:design`, so both apps have one of each. A preset names its group, and the general one is its first. A group is only
  where a preset is listed: what a child takes its values from is still its `root`, so Chassidish and Chabad go on
  naming every rule themselves, and no change to General Ashkenazi reaches them.
- **Every preset is listed.** Shulchan Aruch, with the same key and values, is General Sephardi on screen, and R. Ovadia
  Yosef and R. Mordechai Eliyahu are under it. The flag that hid a preset is gone.
- **A new phone's preset is stored.** Settings with no preset, or a Custom with no base, go on meaning Chassidish
  (`PresetId.UNSTORED`), as every phone, backup and export from before means by them. So a new phone stores
  `PresetId.NEW_PHONE` as its first run begins, as a shared row older than any change (`Hlc.ZERO`): her own pick, or
  one that comes with a file, replaces it, and picking the one already marked, or going on in setup with Continue, is a
  pick too; Skip is not. A phone that was set up, or has entries, is never given it.
- **A file restored onto a phone with no entries** (`RecordsFile.apply`) is her calendar moving there, so it takes the
  place of what the phone had, her pick in setup too: the calendar goes on being counted by the minhag it had.
- **On a phone with entries** the newer change still wins. A file with no preset comes from a phone that counted as
  Chassidish: where she picked none, it takes the new phone's preset away. The other way, a file from a new phone where
  she picked none does not change a phone with no preset, which stays Chassidish.
- **The page names the minhag** after a restore that changed it, or whose file was counted by another.

`SettingsTest`, `GeneralAshkenaziPresetTest`, `ReplayTest`, `SetupQuestionsTest`, `LockAndExportTest` and golden fixtures 70
to 96 hold these.

## Consequences

- No other preset's values changed. `Engine.RULES_NUMBER` goes up to 9 for the onah set aside for mikvah night: under
  a Custom with one, or either preset under General Sephardi, that night is no longer shown as separated. An onah
  waived only after a bedikah is still kept on a night that was not planned.
- An older version of the app that is sent a calendar under General Ashkenazi asks to be updated, as for any preset it
  does not know.
- The short sources under Help are written for Chassidish's rulings. Under General Ashkenazi, as under every other
  preset, only one with a text for that preset's own option is shown, now what is forbidden during the onah.
- The zmanim app's presets take the groups when this reaches its branch.
