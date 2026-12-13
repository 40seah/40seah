# 0024. One list of shared helpers, and test fixtures written once

- Status: Accepted
- Date: 2026-12-13

## Context

The project's hard rule is no boilerplate, always DRY. Shared helpers were listed in a table in CONTRIBUTING.md,
but nothing checked that table, so it drifted: it named functions that had been renamed, and it left out helpers.
New code kept hand-building pieces that already existed. The owner asked for an inventory of every shared helper,
documented in the repository, and made required reading before any code is written.

Taking that inventory turned up test fixtures written more than once:

- a Brooklyn place, in three modules' tests, at two slightly different coordinates;
- Jerusalem, in two modules;
- a hand-moved test clock, in two modules.

## Decision

- **docs/HELPERS.md** lists every shared helper, grouped by what it is for. Each heading names a file:
  - A full heading lists every declaration of its file that is not private. Every file in `ui/.../parts`,
    `ui/.../theme` and `ui/.../text` has one.
  - A _(selected)_ heading lists the shared helpers of a larger file.
- AGENTS.md and CONTRIBUTING.md make reading it required before writing code. The CONTRIBUTING table it replaces
  is gone, so there is one list.
- **HelpersDocTest** fails in these cases:
  - a heading names a file that is gone;
  - a fully listed file gains a declaration the list does not name;
  - a selected heading names something its file no longer has;
  - a shared folder gains a file with no heading.
- **Shared test fixtures** (`TestPlaces`, `TestClock`) live once, in `test-fixtures/kotlin`. Each module's
  `commonTest` compiles that folder in, with no module or publishing of its own, so nothing in it can ship.
- **DesignRulesTest** no longer has a list of screens still to move: every screen is on the shared pieces. The day
  square's tinted bands are a drawing, like the round button's ring, and are exempt by name.

## Consequences

A pull request that adds, renames or removes a shared helper updates docs/HELPERS.md, or the tests fail. The data
module's tests now use the same Brooklyn as the rest, about 3 km from the one they used before. Their tests still
pass unchanged.
