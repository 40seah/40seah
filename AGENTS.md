# Instructions for coding agents

Read [CONTRIBUTING.md](CONTRIBUTING.md) first; everything there applies to you. The points agents most often miss:

## Keep it DRY

- Before writing a dialog, formatter, settings accessor, conversion or test fixture, search the codebase for an
  existing helper and use it. Start with the table in CONTRIBUTING.md, "Shared helpers before boilerplate".
- If you are about to write the same few lines a second time, extract a helper and use it in both places in the
  same change. Never paste a block and edit it.
- When a new rule, setting or type would need edits to several parallel lists or `when` blocks, put the data on
  one definition instead.
- When you add a helper others should use, add it to the table in CONTRIBUTING.md.
- Do not add layers, parameters or abstractions for callers that do not exist.

## Workflow

- Branch from `develop` and open pull requests against `develop`. Never push or merge to `main`.
- Run `./gradlew quick` before pushing, and push finished work in one push: every push starts a CI run.
- All on-screen text goes in the resource files, in English, Hebrew and Yiddish.
- Never call the seven days "clean". Nothing visible on a locked phone may say what the app is for.
- Record decisions that affect architecture, privacy or halachic rules in `docs/adr/`.
