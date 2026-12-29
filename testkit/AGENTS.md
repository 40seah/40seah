# testkit: 40seah's own fixtures

These rules add to the root AGENTS.md, which applies here too. Read each file below before you change a file here.

- @../docs/rules/40seah.md
- @../docs/rules/tests.md

Nothing here ships. It adds to `testing`, in the same package, the fixtures that need 40seah's types, such as `History`,
`sampleCycle` and `freshStore`, for the tests of `engine`, `data`, `ui` and `androidApp` alone. A fixture that needs none
goes in `testing`, so give a file here a name that `testing` does not have.
