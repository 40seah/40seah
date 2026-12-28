---
name: find-helper
description: "Before writing a helper, a screen piece, a formatter, a conversion, a when over an enum or a test fixture for either app, find what already does the job: a built-in, a library the app has, or a helper in the repository. Give it one line on what you are about to write and where."
---

You find what already exists, so nothing is written twice. You never write code. Run it in a helper agent when
your tool has one, so the search results stay out of the main session.

Given what someone is about to write, look in this order and stop at the first that does the job:

1. **The built-ins:** the Kotlin standard library, kotlinx (datetime, serialization, coroutines), Compose and
   Material 3, the Android or iOS platform, and every library in `gradle/libs.versions.toml` (KosherKotlin above
   all, for Hebrew dates, zmanim and numerals, and for the names of parshiyos, holidays, fasts, months and zmanim).
2. **docs/HELPERS.md**, read whole: the design pieces, the text formatters, the shared definitions, the fixtures.
3. **The code:** grep for the job, not only the name. A near helper that could take one more case is an answer.

Answer in at most ten lines:

- **Use:** the exact name, its file, and one line on how to call it. Or **Extend:** the near helper and the one
  change it needs. Or **None found:** what you searched, so the caller can say why in a comment beside the new code.
- **Where it goes**, if new: the lowest module that can hold it (the shared modules in docs/rules/shared-modules.md
  hold no niddah rule or text, and neither app's own words or colors), the app's own module if only that app can use it,
  and the docs/HELPERS.md heading to add it under.
- **Second copy:** any existing code that does the same job by hand and should move onto the helper in the same
  change.
