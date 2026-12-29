# 0144. One set of groups and one Baal HaTanya for both apps

- Status: Accepted, amended by
  [0161](0161-the-minhagim-open-by-group-and-a-switch-says-what-it-changes.md)
- Date: 2026-12-28
- Amends: [0122](0122-the-chabad-presets-own-times.md) (where Chabad's times are written),
  [0126](0126-every-zman-and-its-strict-minute.md) (which times 40seah offers),
  [0135](0135-whose-shitos-he-goes-by.md) (what a group of presets is) and
  [0143](0143-minhagim-in-groups-and-a-general-ashkenazi-one.md) (the zmanim app has the groups)

## Context

The zmanim app was built on a branch of its own while 40seah got its groups of minhagim (ADR 0143). Joined, the two had
the same things twice: a list of choices under headings, two meanings of a group, and the Baal HaTanya's times written
as numbers in 40seah and as shitos in the zmanim app. The owner asked on 28 December 2026 that what the two repeat be
shared, that both apps have the same groups with their shitos under them, and that 40seah may still differ where it has
to. The shared list of luach times had also given 40seah's Zmanim settings twelve times that have nothing to do with
the mikvah, and the owner does not want them there.

## Decision

- **A group is where a preset is listed, in both apps.** `ZmanimPreset.group` is a `MinhagGroup`, and `PresetChoices`
  draws `GroupedChoices` as 40seah's Minhag card does. The group that was itself a preset (`within`) is gone: none was
  ever made, and what a preset does not name is the Gra's. Every preset has a group, by the owner's decision: the Gra,
  whom the others start from, and Ba'al HaTanya are under Ashkenazi, and Ateret Torah under Sephardi.
- **The Baal HaTanya's times are written once,** in `ZmanimPreset.BAAL_HATANYA`: alos at 16.9°, tzeis at 6° and the end
  of Shabbos at 8.5°. 40seah's Chabad preset (`Presets`) and its dawn (`Dawn.DEGREES_16_9`) read them there. 40seah has
  a nightfall as degrees or minutes, which is what she can type and what is stored, so it takes the measure of the
  shita.
- **40seah counts by its own presets.** The zmanim app's presets say when a zman is, and 40seah's what is kept. General
  Ashkenazi and the presets under General Sephardi keep their own nightfall, dawn and candle lighting, and are not in
  the zmanim app, which has no source for their other zmanim.
- **40seah's Zmanim page offers dawn, by two shitos, and midday, as it did** (`OFFERED_SHITOS`). Its settings, their
  search and the card of a time read that one list. The other luach times are the zmanim app's.
- **A step of a first run that can be skipped says what Skip does** (`QuestionPage`'s `onSkip`), since in 40seah only
  Continue makes the minhag that is marked her pick (ADR 0143).

## Consequences

- No value changed in either app. `Engine.RULES_NUMBER` stays, and `SettingsTest`, `ZmanimPresetTest` and the golden
  fixtures hold the same times as before.
- A correction to the Baal HaTanya's times reaches both apps, and is a rule change of 40seah's too.
- A new preset of the zmanim app names its group. One more group is one more `MinhagGroup` and its name in three
  languages.
