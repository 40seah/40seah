# 0118. A card holds what it shows

- Status: Accepted, amended by [0158](0158-mekoros-has-a-page-for-each-halacha-and-minhag.md)
- Date: 2026-12-27
- Amends: [0114](0114-the-model-is-one-part-for-each-job.md), [0115](0115-an-apps-frame-in-a-module-of-its-own.md)

## Context

An open setting card was a `CardKind` with a key, a source and a help page beside it, each empty but for the one kind that
used it. So a rule's card with no rule could be written, and nine places read what was empty and drew nothing for it. The
review of 26 December 2026 listed this, and the owner asked for it on 27 December 2026.

## Decision

- **`Card` is a sealed type.** A card that shows one of many things is a type of its own that holds it: `Card.Rule`,
  `Card.SearchedRule` (the Minhag card for a rule searched for under a named preset), `Card.Zman`, `Card.Ruling` and
  `Card.Topic`. Every other card is there once, so it is an entry of `CardKind`, which is a `Card` itself:
  `model.pages.open(CardKind.WHERE)`.
- **Every card has its title.** It is on the type, so no screen looks it up by kind. `SettingCard` lists every card, and a
  new one that it does not draw does not compile. `SettingsSearchTest` opens every card that can be found and checks that
  the page names it.
- **A key is always there, but not checked.** `Card.Rule` and `Card.Zman` take the key as text, from the lists of rules and
  times. A key that is in neither fails, where it drew an empty page before.
- **In `:shell` one interface is left.** `SettingTarget` has a title, an icon and the card it is under. `SettingKind` is
  gone: an app's card is its own kind.

## Consequences

- Nothing changes for users, and nothing in what is stored. In debug mode's log, a card that was opened is named with
  what it shows, such as `Rule(key=...)`.
- A branch from before this change has to open `CardKind.WHERE` where it opened `Card(CardKind.WHERE)`.
