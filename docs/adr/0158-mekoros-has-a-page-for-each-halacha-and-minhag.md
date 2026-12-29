# 0158. Mekoros has a page for each halacha and each minhag

- Status: Accepted, amended by [0161](0161-the-minhagim-open-by-group-and-a-switch-says-what-it-changes.md)
- Date: 2026-12-29
- Amends: [0014](0014-screens-theme-and-languages.md), [0031](0031-booklet-rules-fixed-in-code.md),
  [0044](0044-shulchan-aruch-and-sephardi-presets.md), [0083](0083-every-preset-in-one-table.md),
  [0085](0085-the-chabad-preset.md), [0096](0096-help-shows-how-to-use-the-app.md),
  [0118](0118-a-card-holds-what-it-shows.md), [0151](0151-helps-pages-are-named-faq-and-mekoros.md)

## Context

This is for 40seah alone. Mekoros listed eight rulings, each on a page with the source of the value in force. It did
not say which minhag rules so, and a list in the code (`Source`) said which rule a text belongs to. The owner approved
a new design on 29 December 2026, as one part of a redesign of the settings.

## Decision

- **Two ways in.** Mekoros lists the minhagim, in their groups, and the halachos, in their topics. A minhag's page says
  whom it follows, then what it does on every rule of `SettingsCodec`; its times are not there. A halacha's page says
  what it means, then each ruling with the minhagim that hold it, then the other opinions. Both lead to the same page
  of a halacha (`Card.Halacha`).
- **Who holds what comes from the presets.** `psakim` reads it from `Presets`, so no list of it is kept and a new rule
  or preset is there by itself. A minhag that takes a ruling from its general one, with no cell in the table or one
  that opens "As the root", says so (`PresetTable.ruledBy`) and opens that one's source. Where the
  table calls a minhag's value moot, since another rule decides there, this page and the minhag's own say that instead.
- **Hers is marked.** The ruling in force for her has "(yours)" after its name, also one no minhag holds. Under it
  stands "Changed by your rav's answer" where that is so (ADR 0087), or "Custom" for one she alone has.
- **A text is one entry.** The texts are in a file of their own, `mekoros.xml`, and are found by name:
  `mekoros_<rule>_what`, `mekoros_<rule>_<preset>`, `mekoros_<rule>_other` and `mekoros_minhag_<preset>`. A page leaves
  out a text that is not written and says nothing of it. `MekorosTextTest` fails on a name that no page looks for.
- **English and Hebrew only.** The owner decided on 29 December 2026 that Mekoros has no Yiddish. A phone in Yiddish
  shows the Hebrew, which the build copies (`aliasLanguageResources`), and `StringsTest` checks that no Yiddish file
  has one of these texts.
- **A question mark leads there.** The top of the Minhag page and of Custom opens Mekoros, and the top of a rule's
  page, or of the Minhag page on a rule she searched for, opens its halacha (`Card.mekoros`), in place of the source
  that stood under the options.

## Consequences

Nothing stored changes, nor any ruling. The twelve texts there were are kept word for word, each under the minhag whose
sefer it was written from, or under the other opinions where none here rules so. What an onah forbids had its text
under every minhag of one ruling. Now a minhag has only a text of its own, so there the others have none until it is
written. A new preset needs its `mekoros_minhag_<preset>`.
