# 0161. The minhagim open by group, and a switch says what it changes

- Status: Accepted
- Date: 2026-12-29
- Amends: [0042](0042-the-zmanim-table.md) (when her own times are asked about),
  [0048](0048-two-presets-offered-for-now.md) (how Custom's base is picked),
  [0100](0100-setup-asks-the-minhag-and-shows-how-far-along-it-is.md) (what setup's question about the minhag shows),
  [0108](0108-settings-are-found-by-typing-a-name.md) (what the search finds),
  [0143](0143-minhagim-in-groups-and-a-general-ashkenazi-one.md) (which groups there are, and that they are headings),
  [0144](0144-one-set-of-groups-and-one-baal-hatanya-for-both-apps.md) (Baal HaTanya's group) and
  [0158](0158-mekoros-has-a-page-for-each-halacha-and-minhag.md) (which pages have a question mark)

## Context

The Minhag page of 40seah listed every minhag under two headings, and Custom's page listed them all again over its
rules. More minhagim are to come under each group, so both lists would only grow. One tap changed her minhag with no
word of what else it changes: from General Ashkenazi to R. Ovadia Yosef more than twenty rules differ. The owner asked for a
page that works as most apps' settings do, and approved the design on 29 December 2026.

## Decision

- **Chassidish is a group.** `MinhagGroup` has three: Ashkenazi, Chassidish and Sephardi. The Chassidish preset, with
  the same key and values, is General Chassidish on screen and stands there with Chabad. The zmanim app takes the same
  groups, so its Baal HaTanya preset stands under Chassidish. It keeps its headings, as each of its groups has one
  preset.
- **A group opens.** The Minhag page has a row for each group, and the one she is in shows her minhag. A group's page
  (`Card.Minhagim`) lists its minhagim and stays open after a pick, with the mark moved. Custom stands in a card of its
  own. A group's page and "Based on" have the question mark that opens Mekoros, as the Minhag page has. Setup shows the
  same groups; a pick there goes back to the question (`SetupStep.MINHAG_GROUP`).
- **"Based on" is one row** at the top of Custom's page, in place of "Start from" and the list under it. It opens the
  same groups. Another base still asks first only where she changed something, as all of it is lost.
- **A switch says what it changes.** Before a pick in Settings that changes any rule or time, a pop-up says how many.
  "See which" opens them as a page, each with its value now and after, and a button that switches; Back from it changes
  nothing. The end of Shabbos and Yom Tov is one of them where the minhag sets it apart from nightfall. A rule that
  another decides in both minhagim is left out, and where that is so in one, the page says so. The notes
  on a trip (ADR 0154) are no rule and are not counted. From a Custom of her own the pop-up also names the times she
  set, which do not come back (ADR 0042), and says that the rules she changed are kept there. A time changed under a
  named minhag starts Custom again (ADR 0042), so its pop-up says when such rules are lost. A pick that changes nothing
  does not ask, nor does setup, nor a phone that shows another's calendar, where no pick is possible. It takes the place
  of "Replace your times?".
- **What is said is what is saved.** `SettingsModel.afterChoosing` gives her settings as they would be, her rav's
  answers in them, and `choosePreset` saves that same answer. `MinhagChange` compares the two.
- **The search finds a minhag** by its name, each of them listed from `PresetId`, and opens its group. It never
  switches.

`SettingsTest`, `MinhagChangeTest`, `SettingsModelJvmTest`, `SetupQuestionsTest` and `SettingsSearchTest` hold these.

## Consequences

Nothing stored changes: nobody's minhag, nor any rule's value. A new preset is listed by itself, on its group's page, in
the search and as a base for Custom. What a switch would move on her own calendar is not shown; that is left for later.
