# 0006. Offline place lookup by default

- Status: Accepted; the list ships in the app since [0033](0033-city-list-ships-in-the-app.md)
- Date: 2026-12-11

## Context

Entries need a place to work out sunset and the Hebrew date. Online geocoders send the user's location to a third party.

## Decision

Search places in an offline city list downloaded once at setup from this project's GitHub Releases, pinned and verified by SHA-256. Time zones come from an offline lookup by coordinates. Google or Apple lookup is opt-in.

## Consequences

The app works fully offline after setup. The city list build script lives in the repository.
