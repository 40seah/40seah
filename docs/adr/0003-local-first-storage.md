# 0003. Local-first storage that keeps only user entries

- Status: Accepted; amended by [0124](0124-an-update-says-which-entries-count-for-another-day.md)
- Date: 2026-12-11

## Context

The data is highly private, and the app must work offline. Calculated results can always be produced again from the entries.

## Decision

Store only what the user entered, in SQLite through SQLDelight. Each entry has a UUID, type, effective_epoch, lat/lng, place_label, tz_id (an IANA time zone name, never a fixed offset), created_epoch, updated_epoch, a deleted flag and the sync columns in the spec. Everything else is calculated.

## Consequences

No server can read user data: partner sharing passes sealed changes through a relay that cannot open them (ADR 0051). A change to a rule recalculates history instead of migrating stored results.
