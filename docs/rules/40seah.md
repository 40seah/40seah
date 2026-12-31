# 40seah's own rules

The reasons are in docs/decisions/. See PRIVACY.md too. `SettingsTest`,
`PresetTableTest`, `SingleSourceTest`, `ContrastTest` and `StringsTest` check part of this.

40seah is the calendar for the laws of family purity. Its user is "she" in code comments, documents and texts. "He" is
her husband, whose phone may show her calendar and changes nothing in it.

## The engine is the only source

- `engine` works out everything about niddah, her count and her vestos: which day or onah a moment belongs to, a day's
  number in a count, a deadline, when she is separated, which cycle's seven days hold a date, what comes next.
- Today, the calendar, day cards, the entry screen, reminders and notifications read only `Engine.snapshot`
  and format its facts. When the snapshot lacks a fact, it is added there.
- Outside the engine, never opt in to `EngineOnly` (the timeline, the status, the rule functions), compare a civil date
  with a halachic one, or combine periods, onahs or cycles to decide something.

## Halachic rules

To change one, use the `rule-change` skill.

- Never change a rule's value, a default or what the engine computes without a source (sefer, siman, seif or page)
  and test cases in the same change. If you have no source, stop and ask. Never pick a value yourself.
- Each minhag follows its own sefer, also where that is the more lenient side. Add no stricter side of the app's own, and
  leave no rule of a preset to her rav: the options that ask him are for Custom alone.
- A rule where anyone holds otherwise is a setting, valued in every root preset, with its sources, in the one table of
  rulings, `docs/presets/presets.md`. The other files there are written from it. Only what nobody disputes is
  fixed in code, or what the owner fixed until it becomes a setting, marked so in its row.
- Never change a Chassidish value silently. If you must, say so at the top of the pull request with the source,
  and update `SettingsTest.theChassidishDefaultsAreUnchangedByThisRelease` in the same change; it fails if you do not.
- Every rule change needs review by the project's rav. The owner asks him privately: say it to the owner, never in the
  repository or a pull request (`docs/rules/privacy.md`).

## Words

- English spells וסת "vest" (plural "vestos") and "vest kavua". Never "veses" or "veset" in new text. Resource keys and
  code names keep their current spelling.
- Each halachic term has one word, by the owner's decision: "seven clean days", שבעה נקיים; "Apart" or "Permitted",
  אסורה or מותרת; "postponed" for a mikvah night or a Tishah B'Av put off.
- Hebrew writes נדה so, the one word that does not follow the modern spelling.
- Rule and preset text follows the pattern `RuleText.kt` reads: `rule_<key>`, `option_<value>`,
  `group_<group>`, `preset_<key>`, with dots and dashes in the key as underscores. A rule or option too long for
  one line of the Custom list has a short text beside it too, `rule_<key>_short` or `option_<value>_short`. It may
  say less than the full text, never something else, and no two options of a rule may read the same. It may repeat
  another key's text. The rule for dawn has the zman's own name, `zman_dawn`.
- An FAQ page tells how to use the app. It never states a ruling or a minhag's value: Terms and Mekoros do.
- `search_<card>` holds other words one may type to find a setting card. No screen shows them, but the rules
  for words hold for them too, except that `search_shabbos` has "Shabbat", which people type.

## Discretion

- Nothing that can show on a locked phone says what the app is for: notification titles and bodies, their public
  versions, file names, the app's label. No sefer's title appears there either.
- Notifications are private, with a public version that says only "Reminder", "Shabbos" or "Yom Tov". A phone that shows
  another's calendar keeps Shabbos and Yom Tov by her city, not its own.

## Sharing, the camera and reports

- The relay gets a shared calendar only sealed, and only once she agreed. It keeps the sealed files, the
  public keys of pairing and when each box was first written, and in memory its counts; no log and no name.
  No key and no box's name goes into a log, a report, a backup or the address of a request.
- The camera only reads the code on his phone, is asked for as she scans it, and keeps no picture.
- A full report on a phone that shows another's calendar has nothing of it.

## Its screens

- Its own colors, the fills, the ring and the calendar's tints, are `StatusColors`, read as
  `LocalPalette.current.status`. A new one goes there, where `ContrastTest` reads it.
- Its model is `AppModel`, which joins a part for each job, such as `EntryModel` and `PagesModel`. Only a part may write.
  A caller names the part (`model.entry.press`): the model has no member that only passes a call on. A part is handed the
  parts it needs, never the whole model.
- `Card` lists its settings pages. A card that shows one of many things is a type of its own that holds it, as
  `Card.Rule` does, so a card with nothing to show cannot be written.
- A history in a test is made with `:testkit`'s `History` and `sampleCycle`, never by hand.
