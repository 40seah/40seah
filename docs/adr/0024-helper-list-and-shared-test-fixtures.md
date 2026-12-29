# 0024. One list of shared helpers, and test fixtures written once

- Status: Accepted,
  amended by [0159](0159-the-checks-run-before-a-push-and-shared-fixtures-stand-alone.md)
- Date: 2026-12-13

## Context

The project's hard rule is no boilerplate, always DRY. Shared helpers were listed in a table in CONTRIBUTING.md,
but nothing checked that table, so it drifted: it named functions that had been renamed, and it left out helpers.
New code kept hand-building pieces that already existed. The owner asked for an inventory of every shared helper,
documented in the repository, and made required reading before any code is written.

Taking that inventory turned up test fixtures written more than once:

- a Brooklyn place, in three modules' tests, at two slightly different coordinates;
- Jerusalem, in two modules;
- a hand-moved test clock, in two modules;
- an empty in-memory store, built two ways in two modules.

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
- **Shared test fixtures** live once, in a `:testkit` module: `TestPlaces`, `TestClock`, `freshStore` and
  `emptyDriver`. The root build file adds it to every multiplatform module's `commonTest` and to nothing else, so
  it never ships.
  - It targets only what runs tests: the JVM and iOS. No module has Android host tests.
  - Only a module can be shared between modules' tests and also have per-platform code, which the empty driver
    needs.
- **DesignRulesTest** no longer has a list of screens still to move: every screen is on the shared pieces.

## Consequences

A pull request that adds, renames or removes a shared helper updates docs/HELPERS.md, or the tests fail. The data
module's tests now use the same Brooklyn as the rest, about 3 km from the one they used before. Their tests still
pass unchanged.

The testkit depends on data, so the engine's tests now build against data: a change to data reruns the engine's
tests. The location module's tests get the testkit too, under the same blanket rule, though they use none of it yet.
One rule for every module is simpler than a list of who needs what, so the rule stays blanket.
