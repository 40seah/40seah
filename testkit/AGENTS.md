# testkit: fixtures every module's tests share

These rules add to the root AGENTS.md, which applies here too. Read the file below before you change a file here.

- @../docs/rules/tests.md

Nothing here ships. A fixture that two tests need is added here once, with its line in docs/HELPERS.md; one that draws
screens goes in `screenkit` instead. `docs/rules/shared-modules.md` does not hold for it: it depends on `data`
and has fixtures of 40seah's, such as `History` and `sampleCycle`.
