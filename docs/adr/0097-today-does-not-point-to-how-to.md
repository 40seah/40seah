# 0097. Today does not point to How to

- Status: Accepted
- Date: 2026-12-24
- Amends: [0096](0096-help-shows-how-to-use-the-app.md)

## Context

ADR 0096 put a line on Today that linked to Help, How to, until it was first opened. The owner decided on 24 December
2026, after seeing it, to take it off, and to settle later how users are led to How to.

## Decision

- **No line on Today.** The one hint `StatusLines` shows is the one about underlined words, from the start, as before
  ADR 0096. The line, its flag (`Flag.HOW_TO_OPENED`) and its text are removed.
- **How to is found under Help.** The rest of ADR 0096 stands.

## Consequences

A new user finds How to only by opening Settings. How to lead her there is still open. The line was in no release.
