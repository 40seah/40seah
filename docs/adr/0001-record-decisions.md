# 0001. Record architecture decisions

- Status: Accepted
- Date: 2026-12-11

## Context

Decisions for 40seah were made in planning documents outside the repository. Contributors need to see what was decided and why, next to the code.

## Decision

Keep short decision records in `docs/adr/`, numbered in order. A changed decision gets a new record that supersedes the old one; old records are not rewritten. The requirements spec stays the source of truth for product behavior.

## Consequences

Each pull request that changes an architectural, privacy or rules decision adds a record.
