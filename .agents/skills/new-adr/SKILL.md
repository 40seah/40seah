---
name: new-adr
description: "Write a new decision record in docs/adr/, for either app. Use whenever a change affects the architecture, privacy, storage, sync, the design system or a halachic rule, or amends or supersedes an earlier ADR. Give it a short title for the decision."
---

# A new decision record

Follow `docs/adr/AGENTS.md`. Steps:

1. Find the next number: the highest `docs/adr/NNNN-*.md`, plus one. Name the file
   `NNNN-<title in lowercase words joined by hyphens>.md`.
2. Read every ADR this one changes. Read two recent ADRs to match their length and voice.
3. Write it in this shape:

   ```markdown
   # NNNN. <Title as a plain sentence>

   - Status: Accepted
   - Date: <today, YYYY-MM-DD>

   ## Context

   <Which app it is for, when it is not for both. What was true before, and what made a decision necessary. Who asked,
   if the owner did.>

   ## Decision

   - **<Short name>.** <What is decided, naming the classes, settings keys and tests that carry it.>

   ## Consequences

   <What changes for users, stored data and contributors. What is left for later.>
   ```

   Add `- Amends: [NNNN](NNNN-....md)` under the date when it changes an earlier record.

4. For each ADR this one amends or supersedes, add to its `Status` line ", amended by [NNNN](NNNN-....md)" or
   "superseded by". Change nothing else in it.
5. A halachic decision cites its sources by sefer and siman, seif or page, and says who decided and when.
6. If a rule in CONTRIBUTING.md, docs/HELPERS.md, an AGENTS.md or a file in `docs/rules/` no longer holds, change it
   in the same change. A new rule goes in one place only: the module's AGENTS.md, the app's file in `docs/rules/`
   (`40seah.md` or `zmanim-app.md`), or for both apps a shared one.
