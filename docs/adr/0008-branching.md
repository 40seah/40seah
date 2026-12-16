# 0008. Branching: work on develop, never on main

- Status: Accepted, amended by [0054](0054-releases-squashed-from-develop.md)
- Date: 2026-12-11

## Context

The repository owner wants main to receive only reviewed, ready releases.

## Decision

All work branches off `develop`, and pull requests target `develop`. Nobody pushes or merges directly to `main`; it is updated only when a release is ready. Dependabot pull requests target `develop`.

## Consequences

`develop` is the integration branch and the base for CI on pull requests.
