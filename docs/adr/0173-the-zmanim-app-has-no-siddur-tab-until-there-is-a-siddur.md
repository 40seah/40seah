# 0173. The zmanim app has no Siddur tab until there is a siddur

- Status: Accepted
- Date: 2026-12-30
- Amends: [0132](0132-the-zmanim-app.md) (the Siddur tab that says "Coming soon")

## Context

For the zmanim app alone. One of its five tabs, Siddur, opened a page that said only "Coming soon". The first release
would have shown everyone a tab with nothing in it.

## Decision

- **The tab is gone, with its page and texts.** `LuachTab` has four: Today, Zmanim, Luach and Settings. The owner decided
  on this on 30 December 2026.

## Consequences

- Each of the four tabs has more room. Nothing was stored about the fifth, so no phone has anything to forget.
- When there is a siddur, its tab comes back with it.
