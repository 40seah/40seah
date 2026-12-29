# testing: fixtures every module's tests share

These rules add to the root AGENTS.md, which applies here too. Read each file below before you change a file here.

- @../docs/rules/shared-modules.md
- @../docs/rules/tests.md

Nothing here ships. A fixture that two modules' tests need is added here once, with its line in docs/HELPERS.md; one that
draws screens goes in `screenkit`, and one that needs a type of 40seah's in `testkit`. Never depend on `engine` or
`data`: every change to them would then run the tests of the shared modules and of the zmanim app again (ADR 0159).
