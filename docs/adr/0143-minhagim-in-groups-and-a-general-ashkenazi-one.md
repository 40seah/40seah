# 0143. The minhagim are in groups, and a new phone starts on General Ashkenazi

- Status: Accepted
- Date: 2026-12-28
- Amends: [0028](0028-chassidish-preset.md) (what a new phone starts on),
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
  has Chassidish's stricter side. Where he rules in a way no option has, the cell says so, and a missed bedikah is
  left to her rav for it. A bedikah counts from dawn as he rules, and dawn stays at 19.8°, though that is the lenient
  side for it. The old key `standard-ashkenazi` still means Chassidish (ADR 0028), so it is not used.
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
- **A restored file** (`RecordsFile.apply`). One with no preset comes from a phone that counted as Chassidish: replayed
  onto a phone where she picked none, it takes the new phone's preset away, so her calendar is counted as it was. The
  other way, a file from a new phone where she picked none does not change a phone with entries and no preset, which
  stays Chassidish. When a restore does change the minhag, the page says which one it is now.

`SettingsTest`, `GeneralAshkenaziPresetTest`, `ReplayTest`, `SetupQuestionsTest`, `LockAndExportTest` and golden fixtures 70
to 73 hold these.

## Consequences

- No preset's values changed, so `Engine.RULES_NUMBER` does not go up for this.
- An older version of the app that is sent a calendar under General Ashkenazi asks to be updated, as for any preset it
  does not know.
- The short sources under Help are written for Chassidish's rulings. Under General Ashkenazi, as under every other
  preset, only one with a text for that preset's own option is shown, now what is forbidden during the onah.
- The zmanim app's presets take the groups when this reaches its branch.
