# Minhagim

Which minhagim the apps offer, what a minhag is made of, and why. In code a minhag is a preset. What each one holds,
with its sefer and page, is in one table, [presets.md](../presets/presets.md), and not here. Most of this page is about
40seah. The last section has what the Zmanim app shares.

## Which there are

| Group | Minhag on screen | Key | Takes what it does not name from |
|---|---|---|---|
| Ashkenazi | General Ashkenazi | `general-ashkenazi` | |
| | R. Mordechai Willig | `mordechai-willig` | General Ashkenazi |
| Chassidish | General Chassidish | `chassidish` | |
| | Chabad | `chabad` | |
| Sephardi | General Sephardi | `shulchan-aruch` | |
| | R. Ovadia Yosef | `ovadia-yosef` | General Sephardi |
| | R. Mordechai Eliyahu | `mordechai-eliyahu` | General Sephardi |

- **A group only says where a minhag is listed.** What a minhag takes its values from is its root, the last column.
  Chabad stands under Chassidish but names every rule itself, as it differs on too many. So a change to General
  Chassidish never reaches it, while a change to General Sephardi reaches the two under it where they have no ruling of
  their own.
- **A stored key never changes,** also where the name on screen did, since phones and backups hold it. The older key
  `standard-ashkenazi` means Chassidish, and is not to be used for anything else.
- **Under a general minhag, one that follows one rav bears his name,** and not that of a yeshiva or a community, whose
  poskim do not all rule as he does. A general minhag bears its group's name, though it too goes mainly by one sefer.

## Whose ruling a minhag follows

- **Each minhag follows its own sefer, also where that is the more lenient side.** The app is not to add a stricter side
  of its own over a ruling. It once did so in many rules for almost every minhag, and that is not to come back. Where it
  still does, the cell says so.
- **Where its sefer is silent or sends her to a rav, the app still answers.** It goes by the next sefer of that minhag,
  or by the root, or else by a choice, mostly the stricter side. The sefarim of each preset are at its top in the table,
  and a cell says where its value is a choice or is inferred.
- **No preset leaves a rule to her rav.** "Ask your rav" for every open point sent women to ask what their own sefer
  answers. In a rare case she asks by herself, and the app does not step in. The options that say to ask a rav stay for
  Custom, and no preset has one.
- **General Sephardi is not simply the lenient side or the stricter one.** It follows the Shulchan Aruch, and where he
  does not rule, the sefarim that its cell names. So each of the two minhagim under it can be more lenient than it or
  stricter, by a cell of its own.

## How a preset is made

- **All rulings are in one table, and the app reads every setting's value from it.** So a changed ruling is one line to
  review, beside its source, and code and document cannot disagree. Rows named "Fixed in code" are there for their
  sources only. The app does not read them, so both have to change.
- **A root answers every rule, and a minhag under it only where it differs or has a source of its own.** With no cell it
  takes its root's value. A gap in a root is refused by the tests and by the app itself, so no rule can get a value
  nobody chose.
- **A rule on which anyone holds otherwise is a setting,** also where all the presets agree, so that Custom can have the
  other opinion. Some are still fixed in code until they become settings, and their rows in the table say so.
- **Some values do nothing in their preset, as another rule decides there.** The table calls them moot. They are there
  for Custom to start from, and the app says "Decided by another rule" instead of showing them as the minhag's ruling.
- **A minhag has its times too.** Chabad has the Baal HaTanya's nightfall and dawn, and its Shabbos ends later than its
  nightfall; mikvah night and the seven clean days go by the nightfall, on Motzei Shabbos too. The others have one
  nightfall, and the Sephardi minhagim their own dawn. Nightfall and the end of Shabbos are in `Presets`, not read from
  the table, until they become settings of a preset. For the zmanim that are only shown, see [zmanim.md](zmanim.md).

## The minhag of a new phone

- **A new phone starts on General Ashkenazi,** and she can change it in setup or later.
- **A phone or a file with no minhag stored means Chassidish** (`PresetId.UNSTORED`), and so does a Custom with no base.
  Before General Ashkenazi was added the app started on Chassidish and stored nothing. To read these as the new default
  would change the count of women who never picked.
- **So the starting minhag is stored, but as older than any pick.** Any pick replaces it, also one that comes with a
  backup. Continue in setup makes the marked minhag her pick, and Skip does not. Only a phone at its first run is given
  it, never one that has entries: that would change what she counts by.
- **A backup restored on a phone that never had an entry brings its minhag along,** also over one she just picked in
  setup. On a phone with entries the newer pick wins. What else a restore replaces is on
  [storage-and-privacy.md](storage-and-privacy.md).

## Custom: what she changes herself

- **A named minhag cannot be changed, only Custom can.** So a name means the same on every phone. A named minhag ignores
  any rule or time of her own that is still stored.
- **Custom is based on a named minhag, and stores only what she changed.** Everything else follows its base, so a
  correction to that minhag reaches her too.
- **It starts from the minhag in use,** so that opening Custom to see the rules changes none of them. If she changed
  rules there before, it comes back with those rules and its own base.
- **Her own rules wait for her while she is on a named minhag. Her own times do not.** Nightfall and candle lighting are
  replaced by those of the minhag she picks, and the app says which are lost.
- **A time changed under a named minhag makes it Custom,** based on that minhag, with only that time changed. This
  starts Custom again, so rules from an earlier Custom are lost. The app asks first and says so. Another base, or a
  reset, starts Custom again too.

## Her rav's answers

- **An answer her rav gave stays in force over any minhag.** Earlier versions left some questions to him and saved what
  he said. A rule that the app now answers by itself does not undo that.
- **It is stored apart from the minhag and from Custom,** as a shared row, so it backs up and syncs. Once it is taken
  back, the minhag's own value holds again.
- **No new answers are asked for.** The page "Questions for your rav" is there only while an answer is, and closes with
  the last one. One taken back cannot be chosen again. A rav who rules otherwise than her minhag is set in Custom.
- **Only what he wants to be asked each time is still raised,** and can be answered. Until then some of these rules keep
  the stricter side, or what the app did then (`Rule.whileAsked`), and the others are as in her minhag.
- **Never rename or drop a `RavQuestion`.** Its name is the key her answer is stored under.

## The Minhag page

- **It lists the groups, and each opens its minhagim.** One list of them all, shown again in Custom, would only grow.
  The group she is in shows her minhag. Setup and "Based on" in Custom use the same groups. The search opens a minhag's
  group, and never switches.
- **The rules are listed on Custom's page only.** Under a named minhag there is nothing to change, and the full list was
  too much there. What a minhag holds, and why, is in Mekoros, which the question mark at the top opens; its nightfall,
  candle lighting and end of Shabbos are not there.
- **Before a switch the app says how many rules and times change,** and "See which" shows each, now and after. One tap
  can change many. What it shows is what it saves: both come from `SettingsModel.afterChoosing`. A switch that changes
  nothing does not ask, and neither does setup.
- **It does not say what moves on her own calendar.** That can be past days too, since a switch works everything out
  again. On the night day 7 ends a mikvah counts only from nightfall, and the app saves one soon after it. So after a
  switch from Chabad to a minhag with a later nightfall, most such mikvaos no longer count, until she corrects their
  time or switches back. One of a later night still counts.

## What the Zmanim app shares

- **Both apps have the same groups, but not the same presets.** A preset of the Zmanim app says when each zman is, and a
  minhag of 40seah says what she keeps. The other minhagim of 40seah are not in the Zmanim app, as there is no source
  for the rest of their zmanim.
- **The Baal HaTanya's times are written once,** in `ZmanimPreset.BAAL_HATANYA`, and Chabad in 40seah reads them there.
  A correction there is also a change of rule in 40seah.

## Where it is in the code

| What | Code | Tests |
|---|---|---|
| The minhagim, their groups and roots | `PresetId`, `MinhagGroup` | `SettingsTest` |
| A mikvah after a switch | `SeparationWalk` | `SnapshotTest` |
| The table, and the values from it | `PresetTable`, `Presets` | `PresetTableTest`, `PresetDocsTest` |
| The rules, and what Custom stores | `SettingsCodec`, `ZmanimTable` | `SettingsTest`, `SettingsRepositoryTest` |
| A new phone, a restore | `SettingsRepository`, `RecordsFile` | `ReplayTest`, `SetupQuestionsTest`, `LockAndExportTest` |
| Her rav's answers | `RavQuestion`, `SettingsCodec` | `RavAnswersTest`, `RavQuestionsPageTest` |
| A pick, and what it changes | `SettingsModel`, `MinhagChange` | `MinhagChangeTest`, `SettingsModelJvmTest` |
| The pages, and the search | `MinhagPage`, `CustomPage` | `SettingsModelJvmTest`, `SettingsSearchTest` |
| The Zmanim app's presets | `ZmanimPreset` | `ZmanimPresetTest` |
