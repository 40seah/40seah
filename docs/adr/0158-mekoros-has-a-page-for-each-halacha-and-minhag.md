# 0158. Mekoros has a page for each halacha and each minhag

- Status: Accepted
- Date: 2026-12-29
- Amends: [0014](0014-screens-theme-and-languages.md), [0096](0096-help-shows-how-to-use-the-app.md),
  [0118](0118-a-card-holds-what-it-shows.md), [0151](0151-helps-pages-are-named-faq-and-mekoros.md)

## Context

This is for 40seah alone. Mekoros listed twelve rulings, each on a page with one source. It did not say which minhag
rules so, a list in the code (`Source`) said which rule a text belongs to, and a rule's own page showed the source of only
one of its values. The owner approved a new design on 29 December 2026, as one part of a redesign of the settings.

## Decision

- **Two ways in.** Mekoros lists the minhagim, in their groups, and the halachos, in their topics. A minhag's page says
  whom it follows, then every halacha with what it does. A halacha's page says what it means, then each ruling with the
  minhagim that hold it, then the other opinions. Both lead to the same page of a halacha (`Card.Halacha`).
- **Who holds what comes from the presets.** `psakim` reads it from `Presets`, so no list of it is kept and a new rule or
  preset is there by itself. A minhag that takes a ruling from its general one says so (`PresetTable.ruledBy`), and opens
  that one's source.
- **Hers is marked.** The ruling in force for her has "(yours)" after its name, also one no minhag holds, which her rav
  answered or she set under Custom.
- **A text is one entry.** The texts are in a file of their own, `mekoros.xml`, and are found by name:
  `mekoros_<rule>_what`, `mekoros_<rule>_<preset>`, `mekoros_<rule>_other` and `mekoros_minhag_<preset>`. A page leaves out
  a text that is not written and says nothing of it. `MekorosTextTest` checks that each name belongs to a rule and a preset.
- **English and Hebrew only.** The owner decided that Mekoros has no Yiddish. A phone in Yiddish shows the Hebrew, which
  the build copies (`aliasLanguageResources`), and `StringsTest` checks that no Yiddish file has one of these texts.
- **A question mark leads there.** The top of the Minhag page and of Custom opens Mekoros, and the top of a rule's page
  opens its halacha (`Card.mekoros`), in place of the source that stood under the options.

## Consequences

Nothing stored changes, nor any ruling. The twelve texts there were are kept word for word, each under the minhag that
rules so, or under the other opinions where none here does. A new preset needs its `mekoros_minhag_<preset>`.
