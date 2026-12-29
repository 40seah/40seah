# 0151. Help's pages are named FAQ and Mekoros

- Status: Accepted, amended by [0158](0158-mekoros-has-a-page-for-each-halacha-and-minhag.md)
- Date: 2026-12-29
- Amends: [0096](0096-help-shows-how-to-use-the-app.md), [0135](0135-whose-shitos-he-goes-by.md)

## Context

This is for 40seah alone. Help in Settings had a page named "How to" (ADR 0096) and one named "Sources". The owner
decided on 29 December 2026 to name them "FAQ" and "Mekoros".

## Decision

- **The names.** `settings_how_to` is "FAQ", שאלות נפוצות and פראגעס און ענטפערס. `settings_sources` is "Mekoros", and
  stays מקורות in Hebrew and Yiddish.
- **The zmanim app keeps "Sources"** as the heading at the end of its help. The two apps no longer share the word, so
  it left `:shell`: each app has its own, `settings_sources` in `:ui` and `help_sources` in `:luach-ui`.
- **The old names still find the pages.** They are among the search's other words (`search_how_to`, `search_sources`),
  which `SettingsSearchTest` holds.
- **The code keeps its names:** `CardKind.HOW_TO` and `SOURCES`, `HowTo`, `Source` and the `how_to_` keys.

## Consequences

Only the names change, not what the pages hold. Records and release notes from before use the old ones.
